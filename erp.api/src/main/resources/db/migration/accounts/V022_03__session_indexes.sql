-- The sign-ins from the newest one, of everybody or of one person.
create index ix_session_time on app.sessions (created_at desc, account_id);
create index ix_session_account on app.sessions (account_id, created_at desc);
