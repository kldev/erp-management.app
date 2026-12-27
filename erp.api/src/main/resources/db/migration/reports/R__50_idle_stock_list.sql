-- The last built report of idle stock: every product that was in the warehouse then, also an inactive one.
create or replace view app.idle_stock_list as
select product_id,
       sku,
       name,
       active,
       category_name,
       quantity,
       value,
       last_sold_on,
       idle_days
from app.idle_stock_report;

grant select on app.idle_stock_list to erp_reader;
