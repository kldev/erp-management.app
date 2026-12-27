-- Reports that were built, with their day and author. The newest one is what the tables of results have now.
create or replace view app.report_build_list as
select run.id,
       run.report,
       (run.params ->> 'as_of')::date as as_of,
       run.finished_at as built_at,
       author.name as built_by_name,
       (extract(epoch from run.finished_at - run.started_at) * 1000)::integer as took_ms
from app.report_runs run
join app.account_name author on author.id = run.requested_by
where run.status = 'done';

grant select on app.report_build_list to erp_reader;
