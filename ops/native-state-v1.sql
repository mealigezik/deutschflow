create table public.deutschnivo_native_state_v1 (
  user_id uuid primary key references auth.users(id) on delete cascade,
  revision bigint not null check (revision >= 1),
  payload jsonb not null check (
    jsonb_typeof(payload) = 'object'
    and payload @> '{"schema":1}'::jsonb
    and octet_length(payload::text) <= 2097152
    and payload ? 'study' and jsonb_typeof(payload->'study') = 'object'
    and payload ? 'owner' and payload->>'owner' is not distinct from user_id::text
  ),
  updated_at timestamptz not null default now()
);
alter table public.deutschnivo_native_state_v1 enable row level security;
revoke all on public.deutschnivo_native_state_v1 from public, anon, authenticated;
grant select, insert, update on public.deutschnivo_native_state_v1 to authenticated;
create policy native_state_read_own on public.deutschnivo_native_state_v1
  for select to authenticated using ((select auth.uid()) = user_id);
create policy native_state_insert_own on public.deutschnivo_native_state_v1
  for insert to authenticated with check ((select auth.uid()) = user_id and revision = 1);
create policy native_state_update_own on public.deutschnivo_native_state_v1
  for update to authenticated using ((select auth.uid()) = user_id)
  with check ((select auth.uid()) = user_id);
-- Enforce monotonic CAS revisions even for direct authenticated REST updates.
create function public.deutschnivo_native_state_revision_guard()
returns trigger language plpgsql security invoker set search_path = '' as $$
begin
  if new.user_id <> old.user_id or new.revision <> old.revision + 1 then
    raise exception 'Invalid state revision' using errcode = '23514';
  end if;
  new.updated_at := pg_catalog.now();
  return new;
end;
$$;
revoke all on function public.deutschnivo_native_state_revision_guard() from public, anon, authenticated;
create trigger native_state_revision_guard before update on public.deutschnivo_native_state_v1
  for each row execute function public.deutschnivo_native_state_revision_guard();
-- Client retries only after reading current revision and resolving conflicts.
-- A stale revision yields no returned row, never an unconditional overwrite.
create function public.deutschnivo_native_state_cas(p_expected bigint, p_payload jsonb)
returns table(revision bigint, updated_at timestamptz)
language plpgsql security invoker set search_path = '' as $$
declare uid uuid := auth.uid();
begin
  if uid is null or p_expected is null or p_expected < 0 then
    raise exception 'Authentication or revision invalid' using errcode = '42501';
  end if;
  if p_expected = 0 then
    return query insert into public.deutschnivo_native_state_v1 as s(user_id,revision,payload)
      values(uid,1,p_payload) on conflict (user_id) do nothing
      returning s.revision,s.updated_at;
  else
    return query update public.deutschnivo_native_state_v1 as s
      set payload=p_payload,revision=s.revision+1
      where s.user_id=uid and s.revision=p_expected
      returning s.revision,s.updated_at;
  end if;
end;
$$;
revoke all on function public.deutschnivo_native_state_cas(bigint,jsonb) from public, anon;
grant execute on function public.deutschnivo_native_state_cas(bigint,jsonb) to authenticated;
