-- Orders that are not cancelled, with the person who added them and the week in Poland. Always in PLN.
create or replace view app.person_order_list as
select placed.id as order_id,
       placed.created_by as person_id,
       -- Polish order, whatever the language of the database: Ł comes after L.
       person.name collate "pl-x-icu" as person_name,
       -- Its Monday, so a week at the turn of the year is one week.
       date_trunc('week', placed.created_at at time zone 'Europe/Warsaw')::date as week,
       -- An order in EUR keeps the rate of its day, so a later one changes nothing.
       case placed.currency when 'PLN' then placed.net_total else round(placed.net_total * placed.exchange_rate, 2) end
           as net
from app.orders placed
join app.accounts person on person.id = placed.created_by
where placed.status <> 'cancelled';

grant select on app.person_order_list to erp_reader;
