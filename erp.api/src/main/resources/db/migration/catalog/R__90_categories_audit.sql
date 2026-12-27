-- History of categories.
create or replace trigger categories_audit
    after insert or update or delete on app.categories
    for each row execute function audit.log_change('id', 'version', 'created_at', 'created_by');
