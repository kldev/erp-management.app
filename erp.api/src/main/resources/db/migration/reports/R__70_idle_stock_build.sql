-- Counts the goods in the warehouse and how long nobody has bought them. Called only by app.report_build.
create or replace procedure app.idle_stock_build(p_as_of date, out p_rows integer)
    language plpgsql
    -- Nobody gets EXECUTE: the common procedure is the only way in.
    security definer
    -- Names must carry their schema, so nobody can slip in an object of the same name.
    set search_path = ''
as $$
begin
    if p_as_of is null then
        raise exception 'The report needs as_of';
    end if;

    -- Not truncate, which would stop everybody who reads the last report until this one is ready.
    delete from app.idle_stock_report;

    insert into app.idle_stock_report
        (product_id, sku, name, active, category_name, quantity, value, last_sold_on, idle_days)
    select product.id,
           product.sku,
           product.name,
           product.active,
           category.name,
           stock.quantity,
           stock.quantity * product.cost,
           (sold.at at time zone 'Europe/Warsaw')::date,
           -- Goods put on an empty shelf start again. Without a sale only this day is left: greatest skips a null.
           -- What moves during the first seconds of the next day has waited for zero days.
           greatest(p_as_of - (greatest(sold.at, filled.at) at time zone 'Europe/Warsaw')::date, 0)
    from app.stock_items stock
    join app.products product on product.id = stock.product_id
    join app.categories category on category.id = product.category_id
    left join (
        select issue.product_id, max(issue.created_at) as at
        from app.stock_movements issue
        where issue.type = 'issue'
          -- A cancelled order gives the goods back, so it was not a sale.
          and not exists (
              select
              from app.stock_movements given_back
              where given_back.document_id = issue.document_id
                and given_back.product_id = issue.product_id
                and given_back.type = 'return'
          )
        group by issue.product_id
    ) sold on sold.product_id = stock.product_id
    left join (
        select product_id, max(created_at) as at
        from app.stock_movements
        -- Not a return: the goods of a cancelled order have been here all the time.
        where type in ('receipt', 'adjustment') and change > 0 and quantity_after = change
        group by product_id
    ) filled on filled.product_id = stock.product_id
    where stock.quantity > 0;

    get diagnostics p_rows = row_count;
end
$$;
