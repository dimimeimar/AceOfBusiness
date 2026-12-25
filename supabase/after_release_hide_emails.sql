begin;

drop policy if exists "Users can read all users" on public.users;

drop policy if exists "Users read own profile" on public.users;
create policy "Users read own profile"
  on public.users for select to authenticated
  using (auth.uid() = id);

drop policy if exists "Business owner reads appointment customers" on public.users;
create policy "Business owner reads appointment customers"
  on public.users for select to authenticated
  using (exists (
    select 1
    from public.appointments a
    join public.businesses b on b.id = a.business_id
    where a.user_id = users.id and b.owner_id = auth.uid()
  ));

commit;
