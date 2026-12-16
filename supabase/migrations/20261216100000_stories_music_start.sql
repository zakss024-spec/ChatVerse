alter table public.stories add column if not exists music_start_ms integer not null default 0 check (music_start_ms >= 0 and music_start_ms <= 3600000);
