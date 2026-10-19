-- DeutschFlow: bu SQL'i Supabase projenizde SQL Editor'da ÇALIŞTIRIN.
-- Her kullanıcı SADECE kendi kayıtlarını görebilir ve düzenleyebilir (RLS).
-- KESİNLİKLE service_role / secret key'i site koduna koymayın.

create table if not exists public.lesson_progress (
    user_id uuid not null references auth.users(id) on delete cascade,
    lesson_id integer not null check (lesson_id between 1 and 107),
    completed boolean not null default false,
    completed_at date,
    notes text not null default '' check (char_length(notes) <= 3000),
    updated_at timestamptz not null default now(),
    primary key (user_id, lesson_id)
);

create table if not exists public.study_settings (
    user_id uuid primary key references auth.users(id) on delete cascade,
    weekly_goal integer not null default 5 check (weekly_goal between 1 and 30),
    start_date date,
    baseline_done integer not null default 0 check (baseline_done between 0 and 107),
    updated_at timestamptz not null default now()
);

alter table public.lesson_progress enable row level security;
alter table public.study_settings enable row level security;

-- İkinci kez çalıştırıldığında çakışmaması için ilk önce mevcut politikaları kaldır.
drop policy if exists "read own progress" on public.lesson_progress;
drop policy if exists "insert own progress" on public.lesson_progress;
drop policy if exists "update own progress" on public.lesson_progress;
drop policy if exists "read own settings" on public.study_settings;
drop policy if exists "insert own settings" on public.study_settings;
drop policy if exists "update own settings" on public.study_settings;

create policy "read own progress" on public.lesson_progress
  for select to authenticated using (auth.uid() = user_id);
create policy "insert own progress" on public.lesson_progress
  for insert to authenticated with check (auth.uid() = user_id);
create policy "update own progress" on public.lesson_progress
  for update to authenticated using (auth.uid() = user_id) with check (auth.uid() = user_id);

create policy "read own settings" on public.study_settings
  for select to authenticated using (auth.uid() = user_id);
create policy "insert own settings" on public.study_settings
  for insert to authenticated with check (auth.uid() = user_id);
create policy "update own settings" on public.study_settings
  for update to authenticated using (auth.uid() = user_id) with check (auth.uid() = user_id);

revoke all on public.lesson_progress from anon;
revoke all on public.study_settings from anon;
grant select, insert, update on public.lesson_progress to authenticated;
grant select, insert, update on public.study_settings to authenticated;
