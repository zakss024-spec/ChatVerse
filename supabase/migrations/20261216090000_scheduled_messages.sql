-- Pesan terjadwal: pengguna menyimpan pesan teks dengan waktu kirim, lalu pg_cron mengirimnya tiap menit.
create extension if not exists pg_cron;

create table if not exists public.scheduled_messages (
  id uuid primary key default gen_random_uuid(),
  conversation_id uuid not null references public.conversations(id) on delete cascade,
  sender_id uuid not null default auth.uid() references auth.users(id) on delete cascade,
  content text not null check (char_length(content) between 1 and 2000),
  send_at timestamptz not null,
  status text not null default 'pending' check (status in ('pending', 'sent', 'failed')),
  created_at timestamptz not null default now()
);

create index if not exists scheduled_messages_due_idx on public.scheduled_messages (send_at) where status = 'pending';
create index if not exists scheduled_messages_sender_idx on public.scheduled_messages (sender_id, conversation_id);

alter table public.scheduled_messages enable row level security;
grant select, insert, delete on public.scheduled_messages to authenticated;

create policy "scheduled_select_own" on public.scheduled_messages
  for select to authenticated using (sender_id = (select auth.uid()));

create policy "scheduled_insert_own" on public.scheduled_messages
  for insert to authenticated with check (
    sender_id = (select auth.uid())
    and private.is_conversation_member(conversation_id)
    and send_at > now()
    and send_at < now() + interval '30 days'
  );

create policy "scheduled_delete_own_pending" on public.scheduled_messages
  for delete to authenticated using (sender_id = (select auth.uid()) and status = 'pending');

create or replace function private.dispatch_scheduled_messages()
returns integer
language plpgsql
security definer
set search_path = ''
as $$
declare
  r record;
  n integer := 0;
begin
  for r in
    select * from public.scheduled_messages
    where status = 'pending' and send_at <= now()
    order by send_at
    limit 200
    for update skip locked
  loop
    begin
      if exists (
        select 1 from public.conversation_members cm
        where cm.conversation_id = r.conversation_id and cm.user_id = r.sender_id
      ) then
        insert into public.messages (conversation_id, sender_id, message_type, content)
        values (r.conversation_id, r.sender_id, 'text', r.content);
        update public.scheduled_messages set status = 'sent' where id = r.id;
        n := n + 1;
      else
        update public.scheduled_messages set status = 'failed' where id = r.id;
      end if;
    exception when others then
      update public.scheduled_messages set status = 'failed' where id = r.id;
    end;
  end loop;
  return n;
end;
$$;

revoke all on function private.dispatch_scheduled_messages() from public, anon, authenticated;

select cron.schedule('dispatch-scheduled-messages', '* * * * *', 'select private.dispatch_scheduled_messages()');
