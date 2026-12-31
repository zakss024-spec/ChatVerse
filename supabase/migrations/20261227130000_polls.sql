-- Jajak pendapat di chat. Pesan jajak adalah pesan teks biasa yang berisi penanda [[poll:<id>]] di baris terakhir.
create table if not exists public.polls (
  id uuid primary key default gen_random_uuid(),
  conversation_id uuid not null references public.conversations(id) on delete cascade,
  created_by uuid not null references auth.users(id) on delete cascade,
  question text not null check (char_length(question) between 1 and 200),
  multi boolean not null default false,
  closed_at timestamptz,
  created_at timestamptz not null default now()
);
create table if not exists public.poll_options (
  id uuid primary key default gen_random_uuid(),
  poll_id uuid not null references public.polls(id) on delete cascade,
  position int not null,
  label text not null check (char_length(label) between 1 and 100)
);
create table if not exists public.poll_votes (
  poll_id uuid not null references public.polls(id) on delete cascade,
  option_id uuid not null references public.poll_options(id) on delete cascade,
  user_id uuid not null references auth.users(id) on delete cascade,
  created_at timestamptz not null default now(),
  primary key (option_id, user_id)
);
create index if not exists poll_votes_poll_idx on public.poll_votes(poll_id);
create index if not exists poll_options_poll_idx on public.poll_options(poll_id);

alter table public.polls enable row level security;
alter table public.poll_options enable row level security;
alter table public.poll_votes enable row level security;
create policy polls_read_members on public.polls for select to authenticated using (private.is_conversation_member(conversation_id));
create policy poll_options_read_members on public.poll_options for select to authenticated
  using (exists (select 1 from public.polls p where p.id = poll_id and private.is_conversation_member(p.conversation_id)));
create policy poll_votes_read_members on public.poll_votes for select to authenticated
  using (exists (select 1 from public.polls p where p.id = poll_id and private.is_conversation_member(p.conversation_id)));

create or replace function public.create_poll(p_conversation uuid, p_question text, p_options text[], p_multi boolean default false)
returns jsonb language plpgsql security definer set search_path = '' as $$
declare me uuid := auth.uid(); pid uuid; mid uuid; opts text[]; i int;
begin
  if me is null or not private.is_conversation_member(p_conversation) then raise exception 'not_member'; end if;
  select coalesce(array_agg(trim(o)), '{}') into opts from unnest(p_options) o where char_length(trim(o)) between 1 and 100;
  if char_length(trim(coalesce(p_question,''))) not between 1 and 200 then raise exception 'bad_question'; end if;
  if coalesce(array_length(opts,1),0) not between 2 and 6 then raise exception 'bad_options'; end if;
  insert into public.polls(conversation_id, created_by, question, multi) values (p_conversation, me, trim(p_question), coalesce(p_multi,false)) returning id into pid;
  for i in 1..array_length(opts,1) loop
    insert into public.poll_options(poll_id, position, label) values (pid, i, opts[i]);
  end loop;
  insert into public.messages(conversation_id, sender_id, message_type, content)
    values (p_conversation, me, 'text', E'📊 ' || trim(p_question) || E'\n[[poll:' || pid || ']]') returning id into mid;
  return jsonb_build_object('poll_id', pid, 'message_id', mid);
end $$;

create or replace function public.vote_poll(p_poll uuid, p_option uuid, p_on boolean) returns text
language plpgsql security definer set search_path = '' as $$
declare me uuid := auth.uid(); pl public.polls;
begin
  select * into pl from public.polls where id = p_poll;
  if pl.id is null or me is null or not private.is_conversation_member(pl.conversation_id) then raise exception 'not_member'; end if;
  if pl.closed_at is not null then return 'closed'; end if;
  if not exists (select 1 from public.poll_options where id = p_option and poll_id = p_poll) then return 'bad_option'; end if;
  if p_on then
    if not pl.multi then delete from public.poll_votes where poll_id = p_poll and user_id = me; end if;
    insert into public.poll_votes(poll_id, option_id, user_id) values (p_poll, p_option, me) on conflict do nothing;
  else
    delete from public.poll_votes where option_id = p_option and user_id = me;
  end if;
  return 'ok';
end $$;

create or replace function public.close_poll(p_poll uuid) returns text
language plpgsql security definer set search_path = '' as $$
begin
  update public.polls set closed_at = now() where id = p_poll and created_by = auth.uid() and closed_at is null;
  return 'ok';
end $$;

revoke all on function public.create_poll(uuid,text,text[],boolean), public.vote_poll(uuid,uuid,boolean), public.close_poll(uuid) from public, anon;
grant execute on function public.create_poll(uuid,text,text[],boolean), public.vote_poll(uuid,uuid,boolean), public.close_poll(uuid) to authenticated;
