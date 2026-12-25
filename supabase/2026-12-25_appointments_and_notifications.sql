begin;

alter table public.businesses
  add column if not exists accepts_appointments boolean not null default true;

create or replace function public.check_business_accepts_appointments()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
begin
  if exists (
    select 1 from public.businesses b
    where b.id::text = new.business_id::text
      and b.accepts_appointments = false
  ) then
    raise exception 'appointments_disabled';
  end if;
  return new;
end;
$$;

drop trigger if exists check_business_accepts_appointments on public.appointments;
create trigger check_business_accepts_appointments
  before insert on public.appointments
  for each row execute function public.check_business_accepts_appointments();

drop policy if exists "Users delete own notifications" on public.notifications;
create policy "Users delete own notifications"
  on public.notifications for delete to authenticated
  using (user_id::text = auth.uid()::text);

commit;

notify pgrst, 'reload schema';
