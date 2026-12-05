create table public.deutschakademie_skill_attempts (
  user_id uuid not null default auth.uid() references auth.users(id) on delete cascade,
  attempt_id uuid not null,
  card_id integer not null references public.deutschakademie_cards(id) on delete cascade,
  skill text not null check (skill in ('reading','listening','writing','speaking','usage','recall','collocation')),
  success boolean not null,
  evidence text not null check (evidence in ('automatic','self','speech_match')),
  mode text not null check (mode in ('quick','deep','c1')),
  attempted_at timestamptz not null default now(),
  primary key(user_id,attempt_id)
);
alter table public.deutschakademie_skill_attempts enable row level security;
revoke all on public.deutschakademie_skill_attempts from public, anon, authenticated;
grant select,insert on public.deutschakademie_skill_attempts to authenticated;
create policy skill_read_own on public.deutschakademie_skill_attempts
  for select to authenticated using ((select auth.uid())=user_id);
create policy skill_insert_own on public.deutschakademie_skill_attempts
  for insert to authenticated with check (
    (select auth.uid())=user_id and exists (
      select 1 from public.deutschakademie_cards c
      where c.id=card_id and (c.owner_id is null or c.owner_id=(select auth.uid()))
    )
  );
create index deutschakademie_skill_card_idx on public.deutschakademie_skill_attempts(card_id);
create index deutschakademie_skill_user_card_idx on public.deutschakademie_skill_attempts(user_id,card_id,attempted_at desc);
