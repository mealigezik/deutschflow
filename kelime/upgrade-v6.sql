-- FSRS-6 with default published weights; preserve existing review history and due dates.
alter table public.deutschakademie_progress add column if not exists stability double precision, add column if not exists difficulty double precision;
alter table public.deutschakademie_cards add column if not exists owner_id uuid references auth.users(id) on delete cascade;
create sequence public.deutschakademie_private_id_seq as integer start with 1000000000;
drop index public.deutschakademie_new_card_unique;
create unique index deutschakademie_new_card_unique on public.deutschakademie_cards(normalized_word) where id>519 and owner_id is null;
create unique index deutschakademie_personal_unique on public.deutschakademie_cards(owner_id,normalized_word) where owner_id is not null;
drop policy read_dictionary on public.deutschakademie_cards;
create policy read_dictionary on public.deutschakademie_cards for select to anon,authenticated using(owner_id is null or owner_id=(select auth.uid()));
-- Global adding function must not match someone else's private card.
create or replace function public.deutschakademie_add_card(p_word text,p_meaning text,p_explanation text,p_syn text,p_coll text,p_example text,p_category text default 'ChatGPT · Yeni kelimeler') returns jsonb language plpgsql set search_path='' as $f$
declare existing int; new_id int; norm text;
begin
 if nullif(btrim(p_word),'') is null or nullif(btrim(p_meaning),'') is null or nullif(btrim(p_explanation),'') is null or nullif(btrim(p_coll),'') is null or nullif(btrim(p_example),'') is null then raise exception 'Missing required card content'; end if;
 norm:=lower(regexp_replace(regexp_replace(btrim(p_word),'^(der|die|das|ein|eine)\s+','','i'),'\s+',' ','g'));
 perform pg_advisory_xact_lock(hashtextextended(norm,42));
 select id into existing from public.deutschakademie_cards where normalized_word=norm and owner_id is null order by id limit 1;
 if existing is not null then return jsonb_build_object('id',existing,'added',false); end if;
 insert into public.deutschakademie_cards(word,meaning,explanation,syn,coll,example,category,priority) values(btrim(p_word),p_meaning,p_explanation,coalesce(p_syn,''),p_coll,p_example,coalesce(nullif(btrim(p_category),''),'ChatGPT · Yeni kelimeler'),-1) returning id into new_id;
 return jsonb_build_object('id',new_id,'added',true);
end; $f$;
revoke all on function public.deutschakademie_add_card(text,text,text,text,text,text,text) from public,anon,authenticated;

create function public.deutschakademie_add_personal(p_word text,p_meaning text,p_explanation text,p_syn text,p_coll text,p_example text) returns jsonb language plpgsql security definer set search_path='' as $f$
declare uid uuid:=auth.uid(); existing int; new_id int; norm text;
begin
 if uid is null then raise exception 'Authentication required'; end if;
 if nullif(btrim(p_word),'') is null or nullif(btrim(p_meaning),'') is null or length(p_word)>200 or length(p_meaning)>4000 or length(coalesce(p_explanation,''))>4000 or length(coalesce(p_syn,''))>4000 or length(coalesce(p_coll,''))>4000 or length(coalesce(p_example,''))>4000 then raise exception 'Invalid card'; end if;
 norm:=lower(regexp_replace(regexp_replace(btrim(p_word),'^(der|die|das|ein|eine)\s+','','i'),'\s+',' ','g'));
 perform pg_advisory_xact_lock(hashtextextended(uid::text||norm,43));
 select id into existing from public.deutschakademie_cards where normalized_word=norm and (owner_id is null or owner_id=uid) order by id limit 1;
 if existing is not null then return jsonb_build_object('id',existing,'added',false); end if;
 insert into public.deutschakademie_cards(id,owner_id,word,meaning,explanation,syn,coll,example,category,priority)
 values(nextval('public.deutschakademie_private_id_seq'),uid,btrim(p_word),btrim(p_meaning),coalesce(p_explanation,''),coalesce(p_syn,''),coalesce(p_coll,''),coalesce(p_example,''),'Kişisel kelimeler',-2)
 returning id into new_id;
 return jsonb_build_object('id',new_id,'added',true);
end; $f$;
revoke all on function public.deutschakademie_add_personal(text,text,text,text,text,text) from public,anon;
grant execute on function public.deutschakademie_add_personal(text,text,text,text,text,text) to authenticated;

-- Pure FSRS-6 calculation with 90% target. Intraday Again uses 10-minute relearning.
create function public.deutschakademie_fsrs6(p_s double precision,p_d double precision,p_elapsed double precision,p_rating integer)
returns jsonb language plpgsql immutable set search_path='' as $f$
declare w double precision[]:=array[0.212,1.2931,2.3065,8.2956,6.4133,0.8334,3.0194,0.001,1.8722,0.1666,0.796,1.4835,0.0614,0.2629,1.6483,0.6014,1.8729,0.5425,0.0912,0.0658,0.1542]; s double precision; d double precision; r double precision; inc double precision; factor double precision; interval_ms bigint;
begin
 if p_rating is null or p_rating not between 1 and 4 then raise exception 'Invalid rating'; end if;
 factor:=power(0.9,-1/w[21])-1;
 if p_s is null or p_d is null then
  s:=w[p_rating]; d:=w[5]-exp(w[6]*(p_rating-1))+1; r:=1;
 else
  p_s:=greatest(0.01,p_s); p_d:=least(10,greatest(1,p_d)); p_elapsed:=greatest(0,coalesce(p_elapsed,0));
  r:=power(1+factor*p_elapsed/p_s,-w[21]);
  d:=w[8]*(w[5]-exp(w[6]*3)+1)+(1-w[8])*(p_d-w[7]*(p_rating-3)*(10-p_d)/9);
  if p_elapsed<1 then
   inc:=exp(w[18]*(p_rating-3+w[19]))*power(p_s,-w[20]);
   s:=p_s*(case when p_rating>=2 then greatest(1,inc) else least(1,inc) end);
  elsif p_rating=1 then
   s:=least(p_s,w[12]*power(p_d,-w[13])*(power(p_s+1,w[14])-1)*exp(w[15]*(1-r)));
  else
   s:=p_s*(1+exp(w[9])*(11-p_d)*power(p_s,-w[10])*(exp(w[11]*(1-r))-1)*(case when p_rating=2 then w[16] else 1 end)*(case when p_rating=4 then w[17] else 1 end));
  end if;
 end if;
 s:=least(36500,greatest(0.01,s));d:=least(10,greatest(1,d));
 interval_ms:=case when p_rating=1 then 600000 else greatest(1,round(s))::bigint*86400000 end;
 return jsonb_build_object('stability',s,'difficulty',d,'interval_ms',interval_ms,'retrievability',r);
end; $f$;
revoke all on function public.deutschakademie_fsrs6(double precision,double precision,double precision,integer) from public,anon,authenticated;

create function public.deutschakademie_review_v2(p_card integer,p_rating text,p_event text,p_client_ms bigint default null) returns jsonb language plpgsql security definer set search_path='' as $f$
declare uid uuid:=auth.uid(); oldrow public.deutschakademie_progress%rowtype; newrow public.deutschakademie_progress%rowtype; st integer; ms bigint:=floor(extract(epoch from clock_timestamp())*1000); dur bigint; result jsonb; s double precision; d double precision; elapsed double precision; g integer; previous_card integer;
begin
 if uid is null or p_card is null or not exists(select 1 from public.deutschakademie_cards where id=p_card and (owner_id is null or owner_id=uid)) or p_rating is null or p_rating not in ('again','hard','good','easy') or p_event is null or length(p_event)>100 or length(p_event)<6 then raise exception 'Invalid review'; end if;
 perform pg_advisory_xact_lock(hashtextextended(uid::text,0));
 select card_id into previous_card from public.deutschakademie_reviews where user_id=uid and review_id=p_event;
 if previous_card is not null then
  if previous_card<>p_card then raise exception 'Review ID already used'; end if;
  select * into newrow from public.deutschakademie_progress where user_id=uid and card_id=p_card;return to_jsonb(newrow);
 end if;
 select * into oldrow from public.deutschakademie_progress where user_id=uid and card_id=p_card;
 ms:=greatest(coalesce(oldrow.last_at,0),least(ms,greatest(ms-90*86400000::bigint,coalesce(p_client_ms,ms))));
 g:=case p_rating when 'again' then 1 when 'hard' then 2 when 'good' then 3 else 4 end;
 s:=oldrow.stability;d:=oldrow.difficulty;
 -- approximate initial memory state from legacy interval only until next real review.
 if s is null and oldrow.attempts>0 then s:=greatest(0.212,(oldrow.due_at-oldrow.last_at)::double precision/86400000);d:=greatest(1,least(10,6+oldrow.lapses*0.4-oldrow.stage*0.3));end if;
 elapsed:=greatest(0,(ms-coalesce(oldrow.last_at,ms))::double precision/86400000);
 result:=public.deutschakademie_fsrs6(s,d,elapsed,g);s:=(result->>'stability')::double precision;d:=(result->>'difficulty')::double precision;dur:=(result->>'interval_ms')::bigint;
 st:=case when p_rating='again' then 0 when s>=21 then 4 when s>=7 then 3 when s>=3 then 2 else 1 end;
 insert into public.deutschakademie_reviews(user_id,review_id,card_id,rating,reviewed_at) values(uid,p_event,p_card,p_rating,to_timestamp(ms/1000.0));
 insert into public.deutschakademie_progress(user_id,card_id,attempts,correct,lapses,stage,due_at,last_at,last_rating,stability,difficulty)
 values(uid,p_card,coalesce(oldrow.attempts,0)+1,coalesce(oldrow.correct,0)+(p_rating in ('good','easy'))::int,coalesce(oldrow.lapses,0)+(p_rating='again')::int,st,ms+dur,ms,p_rating,s,d)
 on conflict(user_id,card_id) do update set attempts=excluded.attempts,correct=excluded.correct,lapses=excluded.lapses,stage=excluded.stage,due_at=excluded.due_at,last_at=excluded.last_at,last_rating=excluded.last_rating,stability=excluded.stability,difficulty=excluded.difficulty returning * into newrow;
 return to_jsonb(newrow);
end; $f$;
revoke all on function public.deutschakademie_review_v2(integer,text,text,bigint) from public,anon;
grant execute on function public.deutschakademie_review_v2(integer,text,text,bigint) to authenticated;
create or replace function public.deutschakademie_review(p_card integer,p_rating text,p_event text) returns jsonb language sql security definer set search_path='' as $f$ select public.deutschakademie_review_v2(p_card,p_rating,p_event,null); $f$;
revoke all on function public.deutschakademie_review(integer,text,text) from public,anon;
grant execute on function public.deutschakademie_review(integer,text,text) to authenticated;
-- Edits may target publicly visible or own cards only.
drop policy edits_owner_insert on public.deutschakademie_edits;
drop policy edits_owner_update on public.deutschakademie_edits;
create policy edits_owner_insert on public.deutschakademie_edits for insert to authenticated with check(user_id=(select auth.uid()) and exists(select 1 from public.deutschakademie_cards c where c.id=card_id));
create policy edits_owner_update on public.deutschakademie_edits for update to authenticated using(user_id=(select auth.uid())) with check(user_id=(select auth.uid()) and exists(select 1 from public.deutschakademie_cards c where c.id=card_id));
