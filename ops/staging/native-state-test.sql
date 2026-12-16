-- Only for disposable Postgres test instance, NOT Supabase production.
\set ON_ERROR_STOP on
create role anon nologin;
create role authenticated nologin;
create schema auth;
create table auth.users(id uuid primary key);
create function auth.uid() returns uuid language sql stable as $$
  select nullif(current_setting('request.jwt.claim.sub',true),'')::uuid
$$;
grant usage on schema auth to authenticated, anon;
grant execute on function auth.uid() to authenticated, anon;
insert into auth.users values ('11111111-1111-4111-8111-111111111111'),('22222222-2222-4222-8222-222222222222');
\ir native-state-v1.sql

set role anon;
do $$ begin
  if has_table_privilege(current_user,'public.deutschnivo_native_state_v1','select') then
    raise exception 'anonymous select must be denied';
  end if;
  if has_function_privilege(current_user,'public.deutschnivo_native_state_cas(bigint,jsonb)','execute') then
    raise exception 'anonymous RPC must be denied';
  end if;
end $$;
reset role;

set role authenticated;
select set_config('request.jwt.claim.sub','11111111-1111-4111-8111-111111111111',false);
do $$ declare n int; rev bigint; begin
  select count(*),max(revision) into n,rev from public.deutschnivo_native_state_cas(0,'{"schema":1,"cards":[{"id":"local:test"}]}'::jsonb);
  if n<>1 or rev<>1 then raise exception 'first write failed'; end if;
  select count(*) into n from public.deutschnivo_native_state_cas(0,'{"schema":1}'::jsonb);
  if n<>0 then raise exception 'stale create overwrote data'; end if;
  select count(*),max(revision) into n,rev from public.deutschnivo_native_state_cas(1,'{"schema":1,"cards":[]}'::jsonb);
  if n<>1 or rev<>2 then raise exception 'revision update failed'; end if;
  select count(*) into n from public.deutschnivo_native_state_cas(1,'{"schema":1}'::jsonb);
  if n<>0 then raise exception 'stale update overwrote data'; end if;
  begin
    update public.deutschnivo_native_state_v1 set revision=999;
    raise exception 'revision guard failed';
  exception when check_violation then null; end;
end $$;
select set_config('request.jwt.claim.sub','22222222-2222-4222-8222-222222222222',false);
do $$ declare n int; begin
  select count(*) into n from public.deutschnivo_native_state_v1;
  if n<>0 then raise exception 'cross-user data exposure'; end if;
  update public.deutschnivo_native_state_v1 set revision=3 where user_id='11111111-1111-4111-8111-111111111111';
  get diagnostics n = row_count;
  if n<>0 then raise exception 'cross-user update'; end if;
  begin
    insert into public.deutschnivo_native_state_v1 values('11111111-1111-4111-8111-111111111111',1,'{"schema":1}',now());
    raise exception 'cross-user insert accepted';
  exception when insufficient_privilege then null; end;
  select count(*) into n from public.deutschnivo_native_state_cas(0,'{"schema":1}'::jsonb);
  if n<>1 then raise exception 'second user own state failed'; end if;
end $$;
reset role;
delete from auth.users where id='11111111-1111-4111-8111-111111111111';
do $$ begin
  if exists(select 1 from public.deutschnivo_native_state_v1 where user_id='11111111-1111-4111-8111-111111111111') then raise exception 'cascade failed'; end if;
  if (select count(*) from public.deutschnivo_native_state_v1)<>1 then raise exception 'unrelated account changed'; end if;
end $$;
select 'NATIVE_STATE_RLS_AND_CAS_PASS' as result;
