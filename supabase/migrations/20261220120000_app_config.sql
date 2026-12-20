-- Pengaturan dari server: saklar fitur yang dibaca aplikasi saat dibuka. Hanya bisa diubah dari dashboard/SQL.
create table if not exists public.app_config (
  key text primary key,
  value jsonb not null,
  updated_at timestamptz not null default now()
);

alter table public.app_config enable row level security;
grant select on public.app_config to anon, authenticated;

create policy "app_config_read" on public.app_config for select to anon, authenticated using (true);

insert into public.app_config (key, value)
values ('flags', '{"calls": true, "live": true, "scheduled": true}'::jsonb)
on conflict (key) do nothing;
