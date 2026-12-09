begin;

-- Owners can also read the deletion revision. Deleted expense details are cleared by the write RPC.
alter policy "Read own active expenses" on public.expenses
    using (owner_id = (select auth.uid()));

alter policy "Read own active expenses" on public.expenses rename to "Read own expense changes";

commit;
