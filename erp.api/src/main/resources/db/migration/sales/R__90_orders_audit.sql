-- The lines have no history, because they never change.
create or replace trigger orders_audit
    after insert or update or delete on app.orders
    for each row execute function audit.log_change('id', 'request_key', 'version', 'created_at', 'created_by');
