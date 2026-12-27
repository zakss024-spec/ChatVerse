-- Admin aplikasi: daftar admin dan pengelolaannya. Akun pertama (zakssx) didaftarkan di bawah.
create table if not exists public.app_admins (
  user_id uuid primary key references auth.users(id) on delete cascade,
  added_by uuid references auth.users(id) on delete set null,
  created_at timestamptz not null default now()
);
alter table public.app_admins enable row level security;
drop policy if exists app_admins_select_own on public.app_admins;
create policy app_admins_select_own on public.app_admins for select to authenticated using (user_id = auth.uid());

create or replace function public.is_app_admin() returns boolean
language sql security definer stable set search_path = '' as $$
  select exists (select 1 from public.app_admins where user_id = auth.uid());
$$;

create or replace function public.admin_list()
returns table(user_id uuid, username text, display_name text, created_at timestamptz)
language plpgsql security definer stable set search_path = '' as $$
begin
  if not public.is_app_admin() then raise exception 'not_admin'; end if;
  return query
    select a.user_id, p.username, p.display_name, a.created_at
    from public.app_admins a join public.profiles p on p.id = a.user_id
    order by a.created_at;
end $$;

create or replace function public.admin_add(p_username text) returns text
language plpgsql security definer set search_path = '' as $$
declare target uuid;
begin
  if not public.is_app_admin() then raise exception 'not_admin'; end if;
  select id into target from public.profiles where lower(username) = lower(trim(p_username));
  if target is null then return 'not_found'; end if;
  insert into public.app_admins(user_id, added_by) values (target, auth.uid()) on conflict do nothing;
  return 'ok';
end $$;

create or replace function public.admin_remove(p_user uuid) returns text
language plpgsql security definer set search_path = '' as $$
begin
  if not public.is_app_admin() then raise exception 'not_admin'; end if;
  if p_user = auth.uid() then return 'self'; end if;
  delete from public.app_admins where user_id = p_user;
  return 'ok';
end $$;

revoke all on function public.is_app_admin(), public.admin_list(), public.admin_add(text), public.admin_remove(uuid) from public, anon;
grant execute on function public.is_app_admin(), public.admin_list(), public.admin_add(text), public.admin_remove(uuid) to authenticated;

insert into public.app_admins(user_id)
select id from public.profiles where lower(username) = 'zakssx'
on conflict do nothing;
