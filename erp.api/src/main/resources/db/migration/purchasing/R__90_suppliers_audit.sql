-- History of suppliers.
create or replace trigger suppliers_audit
    after insert or update or delete on app.suppliers
    for each row execute function audit.log_change('id', 'version', 'created_at', 'created_by');
