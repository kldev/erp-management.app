-- The only way to build any report: who, when, one at a time, and how it ended.
create or replace procedure app.report_build(
    p_report text, p_params jsonb, out p_run_id bigint, out p_status text)
    language plpgsql
    -- Runs with the rights of its owner, so erp_app needs only EXECUTE and never touches the tables.
    security definer
    -- Names must carry their schema, so nobody can slip in an object of the same name.
    set search_path = ''
as $$
declare
    rows_built integer;
    problem    text;
begin
    -- Somebody is building the same report. It does not wait, because the other one will be as fresh.
    if not pg_try_advisory_xact_lock(hashtextextended('erp.report.' || p_report, 0)) then
        p_status := 'busy';
        insert into app.report_runs (report, params, requested_by, finished_at, status)
        values (p_report, p_params, app.current_actor(), clock_timestamp(), p_status)
        returning id into p_run_id;
        return;
    end if;

    insert into app.report_runs (report, params, requested_by, status)
    values (p_report, p_params, app.current_actor(), 'running')
    returning id into p_run_id;

    -- An error undoes only this block, so the last report and the entry about this run both stay.
    begin
        -- A closed list and not a name put into execute: this procedure has the rights of the owner.
        case p_report
            when 'idle-stock' then
                call app.idle_stock_build((p_params ->> 'as_of')::date, rows_built);
        end case;
        p_status := 'done';
    exception when others then
        p_status := 'failed';
        problem := sqlerrm;
        rows_built := null;
    end;

    update app.report_runs
       set status = p_status, finished_at = clock_timestamp(), row_count = rows_built, error = problem
     where id = p_run_id;
end
$$;

grant execute on procedure app.report_build to erp_app;
