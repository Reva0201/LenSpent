begin;

create table public.expenses (
    owner_id uuid not null references auth.users(id) on delete cascade,
    id uuid not null,
    revision bigint not null check (revision > 0),
    deleted boolean not null,
    merchant text,
    amount bigint,
    category_id bigint,
    occurred_at bigint,
    note text,
    primary key (owner_id, id),
    check (
        (deleted and merchant is null and amount is null and category_id is null
            and occurred_at is null and note is null)
        or
        (not deleted and merchant is not null and amount is not null
            and category_id is not null and occurred_at is not null)
    )
);

alter table public.expenses enable row level security;
revoke all on table public.expenses from public, anon, authenticated;
grant select on table public.expenses to authenticated;

create policy "Read own active expenses"
    on public.expenses for select to authenticated
    using (owner_id = (select auth.uid()) and not deleted);

create function public.apply_expense_change(
    expense_id uuid,
    expense_revision bigint,
    expense_deleted boolean,
    expense_merchant text,
    expense_amount bigint,
    expense_category_id bigint,
    expense_occurred_at bigint,
    expense_note text
) returns void
    language plpgsql
    security definer
    set search_path = ''
as $$
declare
    caller_id uuid := auth.uid();
begin
    if caller_id is null then
        raise exception 'Sign-in is required' using errcode = '42501';
    end if;

    insert into public.expenses as existing (
        owner_id, id, revision, deleted, merchant, amount, category_id, occurred_at, note
    ) values (
        caller_id,
        expense_id,
        expense_revision,
        expense_deleted,
        case when not expense_deleted then expense_merchant end,
        case when not expense_deleted then expense_amount end,
        case when not expense_deleted then expense_category_id end,
        case when not expense_deleted then expense_occurred_at end,
        case when not expense_deleted then expense_note end
    )
    on conflict (owner_id, id) do update set
        revision = excluded.revision,
        deleted = excluded.deleted,
        merchant = excluded.merchant,
        amount = excluded.amount,
        category_id = excluded.category_id,
        occurred_at = excluded.occurred_at,
        note = excluded.note
    where existing.revision < excluded.revision;
end;
$$;

revoke all on function public.apply_expense_change(uuid, bigint, boolean, text, bigint, bigint, bigint, text)
    from public, anon, authenticated;
grant execute on function public.apply_expense_change(uuid, bigint, boolean, text, bigint, bigint, bigint, text)
    to authenticated;

commit;
