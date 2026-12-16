-- Disposable test database only. Never run on hosted Auth.
insert into auth.users(id) values ('11111111-1111-4111-8111-111111111111'),('22222222-2222-4222-8222-222222222222') on conflict do nothing;
set role authenticated;
do $$ begin
  perform set_config('request.jwt.claim.sub','11111111-1111-4111-8111-111111111111',true);
  for n in 1..6 loop
    if public.dn_reserve_suggestion() is distinct from (n<=5) then raise exception 'Quota mismatch'; end if;
  end loop;
  perform set_config('request.jwt.claim.sub','22222222-2222-4222-8222-222222222222',true);
  if not public.dn_reserve_suggestion() then raise exception 'Quota not isolated'; end if;
end $$;
reset role;
select 'QUOTA_PASS';
