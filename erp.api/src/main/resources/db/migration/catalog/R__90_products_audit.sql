-- History of products.
create or replace trigger products_audit
    after insert or update or delete on app.products
    for each row execute function audit.log_change('id', 'version', 'created_at', 'created_by');
