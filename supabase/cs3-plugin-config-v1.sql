-- Personal CS3 Supabase project only; does not modify watch history.
begin;
create table if not exists public.cs3_plugin_config_v1 (
    owner_id uuid not null default auth.uid() references auth.users(id) on delete cascade,
    scope_key text not null check (scope_key ~ '^[0-9a-f]{64}$'),
    revision bigint not null check (revision > 0),
    payload jsonb not null check (jsonb_typeof(payload) = 'object' and octet_length(payload::text) <= 128000),
    primary key (owner_id, scope_key)
);
alter table public.cs3_plugin_config_v1 enable row level security;
revoke all on public.cs3_plugin_config_v1 from public, anon, authenticated;
grant select, insert, update on public.cs3_plugin_config_v1 to authenticated;
drop policy if exists cs3_plugin_config_owner on public.cs3_plugin_config_v1;
create policy cs3_plugin_config_owner on public.cs3_plugin_config_v1 for all to authenticated
    using (owner_id = (select auth.uid())) with check (owner_id = (select auth.uid()));

create or replace function public.cs3_plugin_config_pull_v1(p_scope text)
returns table(revision bigint, payload jsonb) language sql stable security invoker set search_path = '' as $$
    select c.revision, c.payload from public.cs3_plugin_config_v1 c
    where c.owner_id = (select auth.uid()) and c.scope_key = p_scope
$$;

create or replace function public.cs3_plugin_config_push_v1(p_scope text, p_expected bigint, p_payload jsonb)
returns void language plpgsql security invoker set search_path = '' as $$
declare changed integer;
begin
    if auth.uid() is null or p_scope is null or p_scope !~ '^[0-9a-f]{64}$' or
       p_expected is null or p_expected < 0 or p_expected >= 9223372036854775807 or
       jsonb_typeof(p_payload) is distinct from 'object' or octet_length(p_payload::text) > 128000 or
       jsonb_typeof(p_payload->'repositories') is distinct from 'array' or
       jsonb_typeof(p_payload->'plugins') is distinct from 'array' then
        raise exception 'Invalid plugin configuration';
    end if;
    if jsonb_array_length(p_payload->'repositories') > 20 or jsonb_array_length(p_payload->'plugins') > 200 then
        raise exception 'Plugin configuration too large';
    end if;
    if p_expected = 0 then
        insert into public.cs3_plugin_config_v1(owner_id, scope_key, revision, payload)
            values(auth.uid(), p_scope, 1, p_payload) on conflict do nothing;
    else
        update public.cs3_plugin_config_v1 set revision = p_expected + 1, payload = p_payload
            where owner_id = auth.uid() and scope_key = p_scope and revision = p_expected;
    end if;
    get diagnostics changed = row_count;
    if changed <> 1 then raise exception 'Configuration revision conflict'; end if;
end $$;
revoke all on function public.cs3_plugin_config_pull_v1(text) from public, anon;
revoke all on function public.cs3_plugin_config_push_v1(text,bigint,jsonb) from public, anon;
grant execute on function public.cs3_plugin_config_pull_v1(text) to authenticated;
grant execute on function public.cs3_plugin_config_push_v1(text,bigint,jsonb) to authenticated;
commit;
