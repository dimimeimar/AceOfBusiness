begin;

alter table public.comments enable row level security;

create or replace function public.refresh_business_followers()
returns trigger language plpgsql security definer set search_path = public as $$
declare
  target public.follows.business_id%type;
begin
  if tg_op = 'DELETE' then target := old.business_id; else target := new.business_id; end if;
  update public.businesses b
  set followers = (select count(*) from public.follows f where f.business_id = target)
  where b.id = target;
  return null;
end;
$$;

drop trigger if exists refresh_business_followers on public.follows;
create trigger refresh_business_followers
  after insert or delete on public.follows
  for each row execute function public.refresh_business_followers();

create or replace function public.refresh_business_rating()
returns trigger language plpgsql security definer set search_path = public as $$
declare
  target public.ratings.business_id%type;
begin
  if tg_op = 'DELETE' then target := old.business_id; else target := new.business_id; end if;
  update public.businesses b
  set rating_sum = (select coalesce(round(sum(r.rating)::numeric), 0) from public.ratings r where r.business_id = target),
      rating_count = (select count(*) from public.ratings r where r.business_id = target)
  where b.id = target;
  return null;
end;
$$;

drop trigger if exists refresh_business_rating on public.ratings;
create trigger refresh_business_rating
  after insert or update or delete on public.ratings
  for each row execute function public.refresh_business_rating();

create or replace function public.guard_rating()
returns trigger language plpgsql set search_path = public as $$
begin
  if new.rating is null or new.rating < 0.5 or new.rating > 5 then
    raise exception 'invalid_rating';
  end if;
  if tg_op = 'UPDATE' then
    new.user_id := old.user_id;
    new.business_id := old.business_id;
  end if;
  return new;
end;
$$;

drop trigger if exists guard_rating on public.ratings;
create trigger guard_rating
  before insert or update on public.ratings
  for each row execute function public.guard_rating();

create or replace function public.guard_business_counters()
returns trigger language plpgsql set search_path = public as $$
begin
  if auth.uid() is null or pg_trigger_depth() > 1 then
    return new;
  end if;
  if tg_op = 'INSERT' then
    new.followers := 0;
    new.rating_sum := 0;
    new.rating_count := 0;
  else
    new.followers := old.followers;
    new.rating_sum := old.rating_sum;
    new.rating_count := old.rating_count;
  end if;
  return new;
end;
$$;

drop trigger if exists guard_business_counters on public.businesses;
create trigger guard_business_counters
  before insert or update on public.businesses
  for each row execute function public.guard_business_counters();

alter function public.update_likes_count() security definer set search_path = public;

create or replace function public.guard_post()
returns trigger language plpgsql set search_path = public as $$
begin
  if auth.uid() is null or pg_trigger_depth() > 1 then
    return new;
  end if;
  if tg_op = 'INSERT' then
    new.owner_id := auth.uid();
    new.likes_count := 0;
  else
    new.owner_id := old.owner_id;
    new.business_id := old.business_id;
    new.likes_count := old.likes_count;
  end if;
  return new;
end;
$$;

drop trigger if exists guard_post on public.posts;
create trigger guard_post
  before insert or update on public.posts
  for each row execute function public.guard_post();

drop policy if exists "Business owner can update post" on public.posts;
create policy "Business owner can update post"
  on public.posts for update to authenticated
  using (exists (select 1 from public.businesses b where b.id = posts.business_id and b.owner_id = auth.uid()));

drop policy if exists "Owner can update post images" on public.post_images;
create policy "Owner can update post images"
  on public.post_images for update to authenticated
  using (exists (select 1 from public.posts p where p.id = post_images.post_id and p.owner_id = auth.uid()));

create or replace function public.guard_appointment()
returns trigger language plpgsql set search_path = public as $$
begin
  if auth.uid() is null then
    return new;
  end if;
  if tg_op = 'INSERT' then
    new.status := 'pending';
    return new;
  end if;
  if exists (select 1 from public.businesses b where b.id = old.business_id and b.owner_id = auth.uid()) then
    new.user_id := old.user_id;
    new.business_id := old.business_id;
    return new;
  end if;
  if new.status = 'cancelled' then
    new := old;
    new.status := 'cancelled';
  elsif old.status = 'suggested' and new.status = 'accepted' then
    new := old;
    new.status := 'accepted';
    new.requested_date := old.suggested_date;
    new.requested_time := old.suggested_time;
    new.suggested_date := null;
    new.suggested_time := null;
  else
    raise exception 'appointment_change_not_allowed';
  end if;
  return new;
end;
$$;

drop trigger if exists guard_appointment on public.appointments;
create trigger guard_appointment
  before insert or update on public.appointments
  for each row execute function public.guard_appointment();

drop policy if exists "User can cancel own appointment" on public.appointments;
drop policy if exists "User can cancel or accept suggestion" on public.appointments;
create policy "User can cancel or accept suggestion"
  on public.appointments for update to authenticated
  using (auth.uid() = user_id)
  with check (auth.uid() = user_id and status in ('cancelled', 'accepted'));

create or replace view public.profiles as
  select id, display_name from public.users;
revoke all on public.profiles from public, anon, authenticated;
grant select on public.profiles to authenticated;

update public.businesses b
set followers = (select count(*) from public.follows f where f.business_id = b.id),
    rating_sum = (select coalesce(round(sum(r.rating)::numeric), 0) from public.ratings r where r.business_id = b.id),
    rating_count = (select count(*) from public.ratings r where r.business_id = b.id);

update public.posts p
set likes_count = (select count(*) from public.likes l where l.post_id = p.id);

commit;

begin;

drop policy if exists "Allow authenticated deletes" on storage.objects;
drop policy if exists "Users delete own files" on storage.objects;
create policy "Users delete own files"
  on storage.objects for delete to authenticated
  using (bucket_id = 'business-posts' and owner_id = auth.uid()::text);

drop policy if exists "Users read own files" on storage.objects;
create policy "Users read own files"
  on storage.objects for select to authenticated
  using (bucket_id = 'business-posts' and owner_id = auth.uid()::text);

commit;

notify pgrst, 'reload schema';

select 'function' as kind, p.proname::text as name,
       regexp_replace(pg_get_functiondef(p.oid), '(eyJ[A-Za-z0-9_.-]+|sb_secret_[A-Za-z0-9_-]+|os_v2_[A-Za-z0-9_-]+)', '***', 'g') as details
from pg_proc p
where p.pronamespace = 'public'::regnamespace and p.prokind = 'f'
  and (p.proname like 'notify%' or p.proname = 'update_likes_count')
union all
select 'columns', table_name::text, string_agg(column_name || ' ' || data_type, ', ' order by ordinal_position)
from information_schema.columns
where table_schema = 'public' and table_name in ('notifications', 'appointments')
group by table_name
union all
select 'duplicates', 'follows', count(*)::text
from (select 1 from public.follows group by follower_id, business_id having count(*) > 1) d
union all
select 'duplicates', 'ratings', count(*)::text
from (select 1 from public.ratings group by user_id, business_id having count(*) > 1) d
union all
select 'duplicates', 'likes', count(*)::text
from (select 1 from public.likes group by user_id, post_id having count(*) > 1) d
order by 1, 2;
