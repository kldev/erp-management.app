-- The history of all followed tables with the names of the people, also of the system account.
create or replace view app.change_list as
select entry.id,
       entry.table_name,
       entry.row_id,
       -- As a text, so the numbers keep all their digits on the way.
       entry.before::text as before,
       entry.after::text as after,
       entry.actor_id as person_id,
       person.name as person_name,
       entry.changed_at
from audit.change_log entry
-- Nobody deletes an account, so there always is one. An outer join is skipped when the rows are only counted.
left join app.accounts person on person.id = entry.actor_id;

grant select on app.change_list to erp_reader;
