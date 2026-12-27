-- Link undangan untuk teman, grup, dan komunitas/channel.
create table if not exists public.invite_links (
  id uuid primary key default gen_random_uuid(),
  code text not null unique,
  kind text not null check (kind in ('friend', 'group', 'community')),
  owner_id uuid not null references auth.users(id) on delete cascade,
  conversation_id uuid references public.conversations(id) on delete cascade,
  community_id uuid references public.communities(id) on delete cascade,
  expires_at timestamptz,
  max_uses integer check (max_uses is null or max_uses > 0),
  uses integer not null default 0,
  revoked_at timestamptz,
  created_at timestamptz not null default now(),
  constraint invite_target check (
    (kind = 'friend' and conversation_id is null and community_id is null) or
    (kind = 'group' and conversation_id is not null and community_id is null) or
    (kind = 'community' and community_id is not null and conversation_id is null)
  )
);
create index if not exists invite_links_owner_idx on public.invite_links(owner_id, created_at desc);

alter table public.invite_links enable row level security;
revoke all on public.invite_links from anon, authenticated;
grant select on public.invite_links to authenticated;
create policy "invite_links_read_own" on public.invite_links for select to authenticated using (owner_id = auth.uid());

-- Membuat (atau memakai ulang) link. Friend: satu link aktif per pengguna supaya QR tetap sama.
create or replace function public.create_invite(p_kind text, p_target uuid default null, p_hours integer default 168, p_max_uses integer default null)
returns text language plpgsql security definer set search_path = '' as $$
declare
  me uuid := auth.uid();
  v_code text;
  v_expires timestamptz := case when p_hours is null or p_hours <= 0 then null else now() + make_interval(hours => least(p_hours, 24 * 365)) end;
begin
  if me is null then raise exception 'Authentication required'; end if;
  if p_kind = 'friend' then
    select code into v_code from public.invite_links
      where owner_id = me and kind = 'friend' and revoked_at is null and (expires_at is null or expires_at > now() + interval '1 day')
      order by created_at desc limit 1;
    if v_code is not null then return v_code; end if;
    v_expires := null;
  elsif p_kind = 'group' then
    if not exists (select 1 from public.conversations c where c.id = p_target and c.type = 'group') then raise exception 'Group not found'; end if;
    if not private.is_conversation_admin(p_target) then raise exception 'Only group admins can create invites'; end if;
  elsif p_kind = 'community' then
    if not private.is_community_admin(p_target) then raise exception 'Only community admins can create invites'; end if;
  else
    raise exception 'Invalid invite kind';
  end if;

  v_code := substr(replace(gen_random_uuid()::text, '-', ''), 1, 16);
  insert into public.invite_links(code, kind, owner_id, conversation_id, community_id, expires_at, max_uses)
  values (
    v_code, p_kind, me,
    case when p_kind = 'group' then p_target end,
    case when p_kind = 'community' then p_target end,
    v_expires, p_max_uses
  );
  return v_code;
end $$;
revoke execute on function public.create_invite(text, uuid, integer, integer) from public, anon;
grant execute on function public.create_invite(text, uuid, integer, integer) to authenticated;

create or replace function public.revoke_invite(p_id uuid)
returns void language sql security definer set search_path = '' as $$
  update public.invite_links set revoked_at = now() where id = p_id and owner_id = auth.uid() and revoked_at is null;
$$;
revoke execute on function public.revoke_invite(uuid) from public, anon;
grant execute on function public.revoke_invite(uuid) to authenticated;

-- Pratinjau tanpa login (halaman web dan layar sebelum bergabung). Tidak membuka isi apa pun selain nama.
create or replace function public.preview_invite(p_code text)
returns jsonb language plpgsql security definer set search_path = '' as $$
declare r public.invite_links; v_name text;
begin
  select * into r from public.invite_links where code = p_code;
  if not found or r.revoked_at is not null or (r.expires_at is not null and r.expires_at <= now())
     or (r.max_uses is not null and r.uses >= r.max_uses) then
    return jsonb_build_object('valid', false);
  end if;
  if r.kind = 'friend' then
    select coalesce(nullif(display_name, ''), username) into v_name from public.profiles where id = r.owner_id;
  elsif r.kind = 'group' then
    select title into v_name from public.conversations where id = r.conversation_id;
  else
    select name into v_name from public.communities where id = r.community_id;
  end if;
  return jsonb_build_object('valid', true, 'kind', r.kind, 'name', coalesce(v_name, ''));
end $$;
revoke execute on function public.preview_invite(text) from public;
grant execute on function public.preview_invite(text) to anon, authenticated;

create or replace function public.redeem_invite(p_code text)
returns jsonb language plpgsql security definer set search_path = '' as $$
declare
  me uuid := auth.uid();
  r public.invite_links;
  v_conv uuid;
  v_name text;
  v_count integer;
begin
  if me is null then raise exception 'Authentication required'; end if;
  select * into r from public.invite_links where code = p_code for update;
  if not found or r.revoked_at is not null or (r.expires_at is not null and r.expires_at <= now())
     or (r.max_uses is not null and r.uses >= r.max_uses) then
    raise exception 'Invite is no longer valid';
  end if;

  if r.kind = 'friend' then
    if r.owner_id = me then raise exception 'This is your own invite'; end if;
    v_conv := public.open_direct_conversation(r.owner_id);
    insert into public.contacts(owner_id, contact_id, contact_name)
      select me, r.owner_id, coalesce(nullif(p.display_name, ''), p.username) from public.profiles p
      where p.id = r.owner_id and not exists (select 1 from public.contacts c where c.owner_id = me and c.contact_id = r.owner_id);
    insert into public.contacts(owner_id, contact_id, contact_name)
      select r.owner_id, me, coalesce(nullif(p.display_name, ''), p.username) from public.profiles p
      where p.id = me and not exists (select 1 from public.contacts c where c.owner_id = r.owner_id and c.contact_id = me);
    select coalesce(nullif(display_name, ''), username) into v_name from public.profiles where id = r.owner_id;
    update public.invite_links set uses = uses + 1 where id = r.id;
    return jsonb_build_object('kind', 'friend', 'conversation_id', v_conv, 'user_id', r.owner_id, 'name', coalesce(v_name, ''));

  elsif r.kind = 'group' then
    if exists (select 1 from public.user_blocks b where (b.blocker_id = r.owner_id and b.blocked_user_id = me) or (b.blocker_id = me and b.blocked_user_id = r.owner_id)) then
      raise exception 'Invite is unavailable';
    end if;
    if not exists (select 1 from public.conversation_members where conversation_id = r.conversation_id and user_id = me) then
      select count(*) into v_count from public.conversation_members where conversation_id = r.conversation_id;
      if v_count >= 100 then raise exception 'Group member limit reached'; end if;
      insert into public.conversation_members(conversation_id, user_id, role) values (r.conversation_id, me, 'member')
        on conflict do nothing;
      update public.invite_links set uses = uses + 1 where id = r.id;
    end if;
    select title into v_name from public.conversations where id = r.conversation_id;
    return jsonb_build_object('kind', 'group', 'conversation_id', r.conversation_id, 'name', coalesce(v_name, ''));

  else
    insert into public.community_members(community_id, user_id, role) values (r.community_id, me, 'member')
      on conflict (community_id, user_id) do nothing;
    update public.invite_links set uses = uses + 1 where id = r.id;
    select name into v_name from public.communities where id = r.community_id;
    return jsonb_build_object('kind', 'community', 'community_id', r.community_id, 'name', coalesce(v_name, ''));
  end if;
end $$;
revoke execute on function public.redeem_invite(text) from public, anon;
grant execute on function public.redeem_invite(text) to authenticated;
