-- Foto sekali lihat: file chat-media yang namanya memuat "_once_". Setelah penerima membukanya,
-- storage menolak membuat URL lagi untuk akun itu (pengirim tetap bisa).
create table if not exists public.view_once_seen (
  path text not null,
  user_id uuid not null references auth.users(id) on delete cascade,
  seen_at timestamptz not null default now(),
  primary key (path, user_id)
);
alter table public.view_once_seen enable row level security;
create policy view_once_seen_read_own on public.view_once_seen for select to authenticated using (user_id = auth.uid());

create or replace function public.mark_once_seen(p_path text) returns text
language plpgsql security definer set search_path = '' as $$
declare conv uuid;
begin
  if auth.uid() is null or p_path !~ '_once_' or split_part(p_path, '/', 1) !~* '^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$' then
    raise exception 'bad_path';
  end if;
  conv := split_part(p_path, '/', 1)::uuid;
  if not private.is_conversation_member(conv) then raise exception 'not_member'; end if;
  insert into public.view_once_seen(path, user_id) values (p_path, auth.uid()) on conflict do nothing;
  return 'ok';
end $$;
revoke all on function public.mark_once_seen(text) from public, anon;
grant execute on function public.mark_once_seen(text) to authenticated;

drop policy if exists chat_media_read_members on storage.objects;
create policy chat_media_read_members on storage.objects for select to authenticated using (
  bucket_id = 'chat-media'
  and (storage.foldername(name))[1] ~* '^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$'
  and private.is_conversation_member(((storage.foldername(name))[1])::uuid)
  and (
    name !~ '_once_'
    or owner_id = (select auth.uid())::text
    or not exists (select 1 from public.view_once_seen s where s.path = name and s.user_id = (select auth.uid()))
  )
);
