-- Centang pesan: terkirim ke HP penerima (delivered_at) harus dicatat saat HP penerima benar-benar menerima,
-- bukan saat pesan dibuat. Sebelumnya trigger mengisi delivered_at = now() untuk semua anggota.
create or replace function private.create_message_receipts()
returns trigger language plpgsql security definer set search_path = '' as $$
begin
  insert into public.message_receipts (message_id, user_id, delivered_at)
  select new.id, cm.user_id, null
  from public.conversation_members cm
  where cm.conversation_id = new.conversation_id
    and cm.user_id <> new.sender_id
  on conflict (message_id, user_id) do nothing;
  return new;
end $$;

-- Dipanggil aplikasi penerima saat online: semua pesan masuk yang belum tercatat diterima.
create or replace function public.mark_my_messages_delivered() returns integer
language plpgsql security definer set search_path = '' as $$
declare n integer;
begin
  if auth.uid() is null then raise exception 'Authentication required' using errcode = '42501'; end if;
  update public.message_receipts
     set delivered_at = now()
   where user_id = auth.uid() and delivered_at is null;
  get diagnostics n = row_count;
  return n;
end $$;
revoke all on function public.mark_my_messages_delivered() from public, anon;
grant execute on function public.mark_my_messages_delivered() to authenticated;

-- Membaca pesan juga berarti pesan sudah diterima.
create or replace function public.mark_conversation_messages_read(p_conversation_id uuid)
returns integer language plpgsql security definer set search_path = '' as $$
declare v_user_id uuid := auth.uid(); v_updated integer := 0;
begin
  if v_user_id is null then raise exception 'Authentication required' using errcode = '42501'; end if;
  if not private.is_conversation_member(p_conversation_id) then raise exception 'Conversation access denied' using errcode = '42501'; end if;
  update public.message_receipts mr
     set read_at = coalesce(mr.read_at, now()), delivered_at = coalesce(mr.delivered_at, now())
    from public.messages m
   where mr.message_id = m.id and m.conversation_id = p_conversation_id
     and mr.user_id = v_user_id and m.sender_id <> v_user_id and mr.read_at is null;
  get diagnostics v_updated = row_count;
  update public.conversation_members set last_read_at = now()
   where conversation_id = p_conversation_id and user_id = v_user_id;
  return v_updated;
end $$;
