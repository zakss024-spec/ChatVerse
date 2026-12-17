-- Pesan hilang sendiri: tiap percakapan bisa punya timer; pesan yang lebih tua dihapus permanen oleh pg_cron.
alter table public.conversations
  add column if not exists disappear_seconds integer
  check (disappear_seconds is null or disappear_seconds between 3600 and 31536000);

create or replace function public.set_disappearing_messages(p_conversation_id uuid, p_seconds integer)
returns void
language plpgsql
security definer
set search_path = ''
as $$
begin
  if (select auth.uid()) is null then
    raise exception 'Authentication required' using errcode = '42501';
  end if;
  if not private.is_conversation_member(p_conversation_id) then
    raise exception 'Conversation access denied' using errcode = '42501';
  end if;
  if exists (select 1 from public.conversations where id = p_conversation_id and type = 'global') then
    raise exception 'Global chat cannot use disappearing messages';
  end if;
  update public.conversations
  set disappear_seconds = nullif(p_seconds, 0), updated_at = now()
  where id = p_conversation_id;
end;
$$;

revoke all on function public.set_disappearing_messages(uuid, integer) from public, anon;
grant execute on function public.set_disappearing_messages(uuid, integer) to authenticated;

create or replace function private.purge_disappearing_messages()
returns integer
language plpgsql
security definer
set search_path = ''
as $$
declare n integer;
begin
  delete from public.messages m
  using public.conversations c
  where m.conversation_id = c.id
    and c.disappear_seconds is not null
    and m.created_at < now() - make_interval(secs => c.disappear_seconds);
  get diagnostics n = row_count;
  return n;
end;
$$;

revoke all on function private.purge_disappearing_messages() from public, anon, authenticated;

select cron.schedule('purge-disappearing-messages', '*/10 * * * *', 'select private.purge_disappearing_messages()');
