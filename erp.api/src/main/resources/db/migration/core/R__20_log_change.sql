-- The history of every followed table. A new column has history unless the trigger of its table leaves it out.
create or replace function audit.log_change() returns trigger
    language plpgsql
    security definer
    set search_path = ''
as $$
declare
    -- The first argument names the column with the id, the others the columns without history.
    row_key    uuid  := to_jsonb(coalesce(new, old)) ->> tg_argv[0];
    old_values jsonb := coalesce(to_jsonb(old) - tg_argv, '{}');
    new_values jsonb := coalesce(to_jsonb(new) - tg_argv, '{}');
begin
    if tg_op = 'UPDATE' then
        select coalesce(jsonb_object_agg(key, value), '{}'),
               coalesce(jsonb_object_agg(key, new_values -> key), '{}')
          into old_values, new_values
          from jsonb_each(old_values)
         where value is distinct from new_values -> key;

        if new_values = '{}' then
            return null;
        end if;
    end if;

    -- The actor is asked for only here: signing in changes an account before anybody is known.
    insert into audit.change_log (table_name, row_id, before, after, actor_id)
    values (tg_table_name, row_key, old_values, new_values, app.current_actor());
    return null;
end
$$;
