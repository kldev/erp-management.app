-- Without the hash and the counter of wrong passwords.
create or replace trigger accounts_audit
    after insert or update or delete on app.accounts
    for each row execute function audit.log_change('id', 'password_hash', 'must_change_password',
        'failed_sign_ins', 'sign_in_locked_until', 'kind', 'version');
