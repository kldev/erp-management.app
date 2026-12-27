-- The only trace of evidence that somebody has removed.
create or replace trigger export_evidence_audit
    after insert or update or delete on app.export_evidence
    for each row execute function audit.log_change('id', 'added_at', 'added_by');
