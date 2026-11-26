create table if not exists public.early_access_signups (
  id uuid primary key default gen_random_uuid(),
  created_at timestamptz not null default now(),
  full_name text not null check (char_length(btrim(full_name)) between 1 and 120),
  email text not null check (char_length(email) between 3 and 254),
  phone text not null check (char_length(phone) between 1 and 32),
  role text not null check (role in ('customer', 'shop_owner')),
  neighborhood text not null check (char_length(btrim(neighborhood)) between 1 and 120)
);

alter table public.early_access_signups enable row level security;

grant insert on table public.early_access_signups to anon;

create policy "Allow anonymous early access signups"
  on public.early_access_signups
  for insert
  to anon
  with check (true);
