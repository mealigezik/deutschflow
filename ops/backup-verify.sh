#!/usr/bin/env bash
# Local trusted workstation only. PGSERVICE via libpq service file, TLS verify-full,
# credentials via .pgpass. No private key, connection string or password arguments.
set -euo pipefail
umask 077
: "${PGSERVICE:?source service}" "${DN_RECIPIENT:?age public recipient}" "${DN_IDENTITY:?path to age identity}"
[[ $DN_RECIPIENT == age1* && -r $DN_IDENTITY && ! -e $1 ]]
dest=$1
tmp=$(mktemp -d)
cleanup(){
  if [[ -f $tmp/db/postmaster.pid ]]; then pg_ctl -D "$tmp/db" -m fast stop >/dev/null; fi
  rm -rf -- "$tmp"
}
trap cleanup EXIT
unset PGPASSWORD PGOPTIONS
export PGSSLMODE=verify-full
# Plaintext only in pipes. Abort if any table cannot be read.
pg_dump --no-password --format=custom --no-owner --no-acl 2>/dev/null | age -r "$DN_RECIPIENT" >"$tmp/db.age"
# Never pass any source connection setting to restore. Require a newly created cluster.
unset PGSERVICE PGSERVICEFILE PGHOSTADDR PGSSLMODE PGDATABASE PGUSER PGPASSFILE PGHOST PGPORT
export PGUSER=dn_verify PGDATABASE=postgres PGHOST=127.0.0.1 PGPORT=$((20000+RANDOM))
openssl rand -hex 32 >"$tmp/password"
initdb -D "$tmp/db" --username="$PGUSER" --pwfile="$tmp/password" -A scram-sha-256 -E UTF8 --no-locale >/dev/null
export PGPASSFILE="$tmp/pass"
printf '%s:%s:*:%s:%s\n' "$PGHOST" "$PGPORT" "$PGUSER" "$(cat "$tmp/password")" >"$PGPASSFILE"
pg_ctl -D "$tmp/db" -l "$tmp/pg.log" -o "-k '' -h 127.0.0.1 -p $PGPORT -c log_min_error_statement=panic -c log_min_messages=panic" -w start >/dev/null
[[ $(psql -XAtc "show data_directory") == "$tmp/db" ]]
psql -Xq -v ON_ERROR_STOP=1 -c "create role authenticated nologin; create role anon nologin; create role service_role nologin;"
age -d -i "$DN_IDENTITY" "$tmp/db.age" | pg_restore --no-owner --no-acl --exit-on-error --single-transaction -d postgres 2>/dev/null
psql -Xq -v ON_ERROR_STOP=1 <<'SQL'
do $$ begin
  if not exists(select 1 from auth.users) or exists (
    select 1 from auth.identities i left join auth.users u on u.id=i.user_id where u.id is null
  ) or exists (
    select 1 from public.deutschakademie_cards c left join auth.users u on u.id=c.owner_id
    where c.owner_id is not null and u.id is null
  ) then raise exception 'Invalid identity links'; end if;
  perform count(*) from public.deutschakademie_progress;
end $$;
SQL
( set -C; cat "$tmp/db.age" >"$dest" )
cmp "$tmp/db.age" "$dest"
echo ENCRYPTED_DATABASE_RESTORE_PASS
