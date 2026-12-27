-- The history keeps the changed columns of the row before and after, and one function writes it for all tables.
alter table audit.change_log
    add column before jsonb,
    add column after  jsonb;

update audit.change_log entry
   set before = case operation when 'insert' then '{}' else side.old_values end,
       after  = case operation when 'delete' then '{}' else side.new_values end
  from (select logged.id,
               jsonb_object_agg(field.key, field.value -> 'old') as old_values,
               jsonb_object_agg(field.key, field.value -> 'new') as new_values
        from audit.change_log logged
        cross join lateral jsonb_each(logged.changes) field
        group by logged.id) side
 where side.id = entry.id;

alter table audit.change_log
    -- Empty when the row was created.
    alter column before set not null,
    -- Empty when the row was deleted.
    alter column after set not null,
    drop column operation,
    drop column changes,
    add constraint ck_change_log_changed check (before <> after);

-- Together with their triggers, which are created again with the common function.
drop function if exists
    audit.log_account(), audit.log_account_role(), audit.log_category(), audit.log_product(), audit.log_customer(),
    audit.log_supplier(), audit.log_order(), audit.log_invoice(), audit.log_export_evidence(), audit.log_purchase_order()
    cascade;
drop function if exists audit.add_change(text, uuid, text, jsonb, jsonb);
