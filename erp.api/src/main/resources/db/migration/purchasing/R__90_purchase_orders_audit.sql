-- The lines have no history: after the draft they never change, and a changed draft shows its new total.
create or replace trigger purchase_orders_audit
    after insert or update or delete on app.purchase_orders
    for each row execute function audit.log_change('id', 'request_key', 'request_digest',
        'version', 'created_at', 'created_by');
