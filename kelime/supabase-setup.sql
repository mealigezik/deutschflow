
create schema if not exists deutschakademie_private;
revoke all on schema deutschakademie_private from public, anon, authenticated;
create table public.deutschakademie_progress (
 user_id uuid not null references auth.users(id) on delete cascade, card_id integer not null check(card_id between 1 and 519), attempts integer not null default 0, correct integer not null default 0, lapses integer not null default 0, stage integer not null default 0 check(stage between 0 and 7), due_at bigint not null, last_at bigint not null, last_rating text not null check(last_rating in ('again','hard','good','easy')), primary key(user_id,card_id)
);
create table public.deutschakademie_reviews (
 user_id uuid not null references auth.users(id) on delete cascade, review_id text not null, card_id integer not null check(card_id between 1 and 519), rating text not null check(rating in ('again','hard','good','easy')), reviewed_at timestamptz not null default now(), primary key(user_id,review_id)
);
create index deutschakademie_reviews_user_time on public.deutschakademie_reviews(user_id,reviewed_at desc);
create table public.deutschakademie_edits (
 user_id uuid not null references auth.users(id) on delete cascade, card_id integer not null check(card_id between 1 and 519), data jsonb not null check(jsonb_typeof(data)='object' and octet_length(data::text)<=100000), updated_at timestamptz not null default now(), primary key(user_id,card_id)
);
create table deutschakademie_private.transfer(email text primary key, progress jsonb not null, reviews jsonb not null, edits jsonb not null, claimed_at timestamptz);
revoke all on all tables in schema deutschakademie_private from public,anon,authenticated;
alter table public.deutschakademie_progress enable row level security;
alter table public.deutschakademie_reviews enable row level security;
alter table public.deutschakademie_edits enable row level security;
revoke all on public.deutschakademie_progress,public.deutschakademie_reviews,public.deutschakademie_edits from anon,authenticated;
grant select on public.deutschakademie_progress,public.deutschakademie_reviews to authenticated;
grant select,insert,update on public.deutschakademie_edits to authenticated;
create policy progress_owner on public.deutschakademie_progress for select to authenticated using ((select auth.uid())=user_id);
create policy reviews_owner on public.deutschakademie_reviews for select to authenticated using ((select auth.uid())=user_id);
create policy edits_owner_select on public.deutschakademie_edits for select to authenticated using ((select auth.uid())=user_id);
create policy edits_owner_insert on public.deutschakademie_edits for insert to authenticated with check ((select auth.uid())=user_id);
create policy edits_owner_update on public.deutschakademie_edits for update to authenticated using ((select auth.uid())=user_id) with check ((select auth.uid())=user_id);
create or replace function public.deutschakademie_review(p_card integer,p_rating text,p_event text) returns jsonb language plpgsql security definer set search_path='' as $$
declare uid uuid:=auth.uid(); oldrow public.deutschakademie_progress%rowtype; newrow public.deutschakademie_progress%rowtype; st integer; ms bigint:=floor(extract(epoch from clock_timestamp())*1000); dur bigint; 
begin
 if uid is null or p_card is null or p_card not between 1 and 519 or p_rating is null or p_rating not in ('again','hard','good','easy') or p_event is null or length(p_event)>100 or length(p_event)<6 then raise exception 'Invalid review'; end if;
 perform pg_advisory_xact_lock(hashtextextended(uid::text,0));
 if exists(select 1 from public.deutschakademie_reviews where user_id=uid and review_id=p_event) then
 select * into newrow from public.deutschakademie_progress where user_id=uid and card_id=p_card; return to_jsonb(newrow); end if;
 select * into oldrow from public.deutschakademie_progress where user_id=uid and card_id=p_card;
 st:=case p_rating when 'again' then greatest(0,coalesce(oldrow.stage,0)-1) when 'hard' then greatest(1,coalesce(oldrow.stage,0)) when 'good' then least(7,coalesce(oldrow.stage,0)+1) else least(7,coalesce(oldrow.stage,0)+2) end;
 dur:=case p_rating when 'again' then 600000 when 'hard' then 86400000 else (array[0,1,3,7,14,30,60,90])[st+1]::bigint*86400000 end;
 insert into public.deutschakademie_reviews(user_id,review_id,card_id,rating,reviewed_at) values(uid,p_event,p_card,p_rating,to_timestamp(ms/1000.0));
 insert into public.deutschakademie_progress(user_id,card_id,attempts,correct,lapses,stage,due_at,last_at,last_rating) values(uid,p_card,coalesce(oldrow.attempts,0)+1,coalesce(oldrow.correct,0)+(p_rating in ('good','easy'))::int,coalesce(oldrow.lapses,0)+(p_rating='again')::int,st,ms+dur,ms,p_rating)
 on conflict(user_id,card_id) do update set attempts=excluded.attempts,correct=excluded.correct,lapses=excluded.lapses,stage=excluded.stage,due_at=excluded.due_at,last_at=excluded.last_at,last_rating=excluded.last_rating returning * into newrow;
 return to_jsonb(newrow); end; $$;
revoke all on function public.deutschakademie_review(integer,text,text) from public,anon;
grant execute on function public.deutschakademie_review(integer,text,text) to authenticated;
create or replace function public.deutschakademie_claim_migration() returns boolean language plpgsql security definer set search_path='' as $$
declare uid uuid:=auth.uid(); em text; transferrow deutschakademie_private.transfer%rowtype;
begin
 if uid is null then return false; end if;
 select lower(email) into em from auth.users where id=uid and email_confirmed_at is not null;
 if em is null then return false; end if;
 select * into transferrow from deutschakademie_private.transfer where email=em and claimed_at is null for update;
 if not found then return false; end if;
 insert into public.deutschakademie_progress(user_id,card_id,attempts,correct,lapses,stage,due_at,last_at,last_rating) select uid,card_id,attempts,correct,lapses,stage,due_at,last_at,last_rating from jsonb_to_recordset(transferrow.progress) as x(card_id int,attempts int,correct int,lapses int,stage int,due_at bigint,last_at bigint,last_rating text) on conflict do nothing;
 insert into public.deutschakademie_reviews(user_id,review_id,card_id,rating,reviewed_at) select uid,event_id,card_id,rating,to_timestamp(reviewed_at/1000.0) from jsonb_to_recordset(transferrow.reviews) as x(event_id text,card_id int,rating text,reviewed_at bigint) on conflict do nothing;
 insert into public.deutschakademie_edits(user_id,card_id,data) select uid,card_id,data from jsonb_to_recordset(transferrow.edits) as x(card_id int,data jsonb) on conflict do nothing;
 update deutschakademie_private.transfer set claimed_at=now() where email=em;
 return true; end; $$;
revoke all on function public.deutschakademie_claim_migration() from public,anon;
grant execute on function public.deutschakademie_claim_migration() to authenticated;

