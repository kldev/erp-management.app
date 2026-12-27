-- The history from the newest entry, of everybody, of one person or of one kind of a record.
create index ix_change_log_time on audit.change_log (changed_at desc, id desc);
create index ix_change_log_actor on audit.change_log (actor_id, changed_at desc, id desc);
create index ix_change_log_table on audit.change_log (table_name, changed_at desc, id desc);
