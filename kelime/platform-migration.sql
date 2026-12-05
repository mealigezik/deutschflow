-- Additive migration: the original catalog, card IDs, SRS and skill records are unchanged.
create table if not exists public.deutschflow_profiles (
 user_id uuid primary key references auth.users(id) on delete cascade,
 language text not null check (language in ('tr','zh','ru','uk','ko','fa','ar','bg','pl','en','es','fr','pt','ro','hi')),
 level text not null check (level in ('B1','B2','C1','C2')),
 goal text not null check (goal in ('university','testdaf','testdaf-paper','telc-hs','dsh','goethe-b2','goethe-c1','goethe-c2','telc-b2','telc-c1','osd-b2','osd-c1','osd-c2','dsd','fsp','general')),
 university text not null default '' check (char_length(university)<=100),
 program text not null default '' check (char_length(program)<=150),
 updated_at timestamptz not null default now()
);
alter table public.deutschflow_profiles enable row level security;
revoke all on public.deutschflow_profiles from anon,authenticated;
grant select,insert,update on public.deutschflow_profiles to authenticated;
create policy "Own profile select" on public.deutschflow_profiles for select to authenticated using ((select auth.uid())=user_id);
create policy "Own profile insert" on public.deutschflow_profiles for insert to authenticated with check ((select auth.uid())=user_id);
create policy "Own profile update" on public.deutschflow_profiles for update to authenticated using ((select auth.uid())=user_id) with check ((select auth.uid())=user_id);
create table if not exists public.deutschflow_practice_attempts (
 user_id uuid not null references auth.users(id) on delete cascade,
 attempt_id uuid not null,
 exercise_id text not null check (char_length(exercise_id) between 1 and 100),
 module text not null check (module in ('lesen','hoeren','schreiben','sprechen','grammatik')),
 goal text not null check (char_length(goal)<=35),
 level text not null check (level in ('B1','B2','C1','C2')),
 correct smallint not null check (correct>=0),
 total smallint not null check (total between 1 and 30 and correct<=total),
 evidence text not null check (evidence in ('objective','self')),
 seconds integer not null check (seconds between 0 and 7200),
 attempted_at timestamptz not null default now(),
 primary key(user_id,attempt_id)
);
alter table public.deutschflow_practice_attempts enable row level security;
revoke all on public.deutschflow_practice_attempts from anon,authenticated;
grant select,insert on public.deutschflow_practice_attempts to authenticated;
create policy "Own practice select" on public.deutschflow_practice_attempts for select to authenticated using ((select auth.uid())=user_id);
create policy "Own practice insert" on public.deutschflow_practice_attempts for insert to authenticated with check ((select auth.uid())=user_id);
create index if not exists deutschflow_practice_user_time on public.deutschflow_practice_attempts(user_id,attempted_at desc);
