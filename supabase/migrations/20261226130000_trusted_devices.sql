-- Tambah Perangkat: hanya perangkat terdaftar yang bisa masuk tanpa persetujuan.
-- Perangkat pertama otomatis terdaftar; perangkat baru perlu disetujui dari perangkat lama.
create table if not exists public.trusted_devices (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  device_id text not null,
  label text not null default '',
  created_at timestamptz not null default now(),
  last_seen_at timestamptz not null default now(),
  unique (user_id, device_id)
);

alter table public.trusted_devices enable row level security;
revoke all on public.trusted_devices from anon, authenticated;
grant select on public.trusted_devices to authenticated;
create policy "trusted_devices_read_own" on public.trusted_devices
  for select to authenticated using (user_id = auth.uid());

alter table public.login_requests add column if not exists device_id text;

-- Dipakai edge function username-auth (service role) saat login, daftar akun, dan persetujuan.
create or replace function public.trust_device(p_user uuid, p_device text, p_label text)
returns void language sql security definer set search_path = public as $$
  insert into public.trusted_devices (user_id, device_id, label)
  values (p_user, left(p_device, 64), left(coalesce(p_label, ''), 60))
  on conflict (user_id, device_id) do update
    set last_seen_at = now(), label = case when excluded.label <> '' then excluded.label else trusted_devices.label end;
$$;
revoke execute on function public.trust_device(uuid, text, text) from public, anon, authenticated;
grant execute on function public.trust_device(uuid, text, text) to service_role;

-- Dipanggil aplikasi yang sudah masuk. Mengembalikan 'trusted' | 'registered' | 'denied'.
-- 'registered' hanya terjadi kalau akun belum punya perangkat terdaftar sama sekali.
create or replace function public.register_current_device(p_device_id text, p_label text)
returns text language plpgsql security definer set search_path = public as $$
declare uid uuid := auth.uid();
begin
  if uid is null then raise exception 'not authenticated'; end if;
  if p_device_id is null or length(p_device_id) < 16 then raise exception 'invalid device'; end if;
  if exists (select 1 from public.trusted_devices where user_id = uid and device_id = left(p_device_id, 64)) then
    update public.trusted_devices set last_seen_at = now() where user_id = uid and device_id = left(p_device_id, 64);
    return 'trusted';
  end if;
  if not exists (select 1 from public.trusted_devices where user_id = uid) then
    insert into public.trusted_devices (user_id, device_id, label)
    values (uid, left(p_device_id, 64), left(coalesce(p_label, ''), 60));
    return 'registered';
  end if;
  return 'denied';
end $$;
revoke execute on function public.register_current_device(text, text) from public, anon;
grant execute on function public.register_current_device(text, text) to authenticated;

create or replace function public.revoke_device(p_id uuid)
returns void language sql security definer set search_path = public as $$
  delete from public.trusted_devices where id = p_id and user_id = auth.uid();
$$;
revoke execute on function public.revoke_device(uuid) from public, anon;
grant execute on function public.revoke_device(uuid) to authenticated;
