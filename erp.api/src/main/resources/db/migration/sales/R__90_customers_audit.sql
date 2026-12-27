-- History of customers.
create or replace trigger customers_audit
    after insert or update or delete on app.customers
    for each row execute function audit.log_change('id', 'version', 'created_at', 'created_by');
