-- Who signed in and what became of the session. Without its key, also in the form the table keeps.
create or replace view app.sign_in_list as
select session.account_id as person_id,
       person.name as person_name,
       session.created_at as signed_in_at,
       session.last_used_at,
       session.ended_at,
       case
           when session.ended_at is not null then 'ended'
           -- The same limits as in app.session_check, which decides whether the next request is accepted.
           when session.last_used_at > now() - interval '30 minutes'
               and session.created_at > now() - interval '8 hours' then 'active'
           else 'expired'
       end as state
from app.sessions session
-- There always is one. An outer join is skipped when the rows are only counted.
left join app.accounts person on person.id = session.account_id;

grant select on app.sign_in_list to erp_reader;
