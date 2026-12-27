-- The lines have no history: those of a sent invoice never change, and a draft shows its new totals.
create or replace trigger invoices_audit
    after insert or update or delete on app.invoices
    for each row execute function audit.log_change('id', 'version', 'created_at', 'created_by');
