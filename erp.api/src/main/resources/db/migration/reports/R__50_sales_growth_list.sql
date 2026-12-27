-- Net sales of every month from the first one with any to the current one in Poland, compared with the month before.
create or replace view app.sales_growth_list as
with sold as (
    select date_trunc('month', invoice.issue_date::timestamp)::date as month, sum(line.net) as net
    from app.invoice_line_in_pln line
    join app.invoices invoice on invoice.id = line.invoice_id
    group by 1
), today as (
    select date_trunc('month', now() at time zone 'Europe/Warsaw') as month
), compared as (
    select calendar.month::date as month,
           -- A month without sales has zero, so the next one is not compared with an older month.
           coalesce(sold.net, 0) as net,
           lag(coalesce(sold.net, 0)) over (order by calendar.month) as previous_net,
           calendar.month < today.month as finished
    from today
    cross join lateral generate_series((select min(month) from sold)::timestamp, today.month, interval '1 month')
        as calendar (month)
    left join sold on sold.month = calendar.month::date
)
select month,
       net,
       -- Both are empty for the first month, which has nothing to be compared with.
       net - previous_net as change,
       -- Also empty after a month without sales: there is no percent of zero.
       round((net - previous_net) * 100 / nullif(previous_net, 0), 1) as change_percent,
       finished
from compared;

grant select on app.sales_growth_list to erp_reader;
