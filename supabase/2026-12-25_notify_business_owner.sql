begin;

create or replace function public.notify_appointment_status_change()
returns trigger
language plpgsql
security definer
set search_path = public, extensions
as $$
declare
  business_owner_id uuid;
  business_name_val text;
  recipient uuid;
  message_title text := 'Appointment Update';
  message text;
  by_customer boolean;
begin
  select owner_id, name into business_owner_id, business_name_val
  from public.businesses where id = new.business_id;

  by_customer := auth.uid() is not null
    and auth.uid() = new.user_id
    and auth.uid() is distinct from business_owner_id;

  if by_customer then
    recipient := business_owner_id;
    if new.status = 'accepted' then
      message := 'A customer accepted the date you suggested for ' || coalesce(business_name_val, 'your business') || '.';
    elsif new.status = 'cancelled' then
      message := 'A customer cancelled an appointment at ' || coalesce(business_name_val, 'your business') || '.';
    end if;
  else
    recipient := new.user_id;
    if new.status = 'accepted' then
      message := 'Your appointment has been accepted!';
    elsif new.status = 'rejected' then
      message := 'Your appointment has been rejected.';
    elsif new.status = 'suggested' then
      message := 'A new date has been suggested for your appointment.';
    elsif new.status = 'cancelled' then
      message := 'Your appointment has been cancelled.';
    end if;
  end if;

  if message is null or recipient is null then
    return new;
  end if;

  insert into public.notifications (user_id, type, title, body, reference_id, reference_type)
  values (recipient, 'appointment_status', message_title, message, new.id::text, 'appointment');

  if by_customer and new.status = 'cancelled' then
    return new;
  end if;

  begin
    perform extensions.http_post(
      'https://ycoylrscbbnrmbgrsjtg.supabase.co/functions/v1/send-push-notification',
      jsonb_build_object(
        'user_id', recipient::text,
        'title', message_title,
        'body', message,
        'type', 'appointment_status',
        'reference_id', new.id::text,
        'reference_type', 'appointment'
      )
    );
  exception when others then
    raise warning 'push notification failed: %', sqlerrm;
  end;

  return new;
end;
$$;

commit;

select 'owner_notifications_ok' as result;
