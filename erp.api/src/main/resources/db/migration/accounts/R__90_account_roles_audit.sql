-- History of the roles of accounts.
create or replace trigger account_roles_audit
    after insert or update or delete on app.account_roles
    for each row execute function audit.log_change('account_id');
