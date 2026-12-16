begin;
create schema if not exists dn_private;
revoke all on schema dn_private from public, anon, authenticated;
create table dn_private.suggestion_usage (
  owner_id uuid primary key references auth.users(id) on delete cascade,
  day date not null, used int not null check(used between 1 and 5)
);
alter table dn_private.suggestion_usage enable row level security;
revoke all on dn_private.suggestion_usage from public, anon, authenticated;
create function public.dn_reserve_suggestion() returns boolean
language plpgsql security definer set search_path='' as $$
declare uid uuid:=auth.uid(); today date:=(now() at time zone 'UTC')::date;
begin
  if uid is null then return false; end if;
  insert into dn_private.suggestion_usage as s values(uid,today,1)
  on conflict(owner_id) do update set day=today,used=case when s.day=today then s.used+1 else 1 end
  where s.day<today or (s.day=today and s.used<5);
  return found;
end;
$$;
revoke all on function public.dn_reserve_suggestion() from public,anon;
grant execute on function public.dn_reserve_suggestion() to authenticated;
commit;
