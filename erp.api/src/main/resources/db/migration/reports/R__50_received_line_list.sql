-- What was bought: lines of received purchases, by the day of the receipt in Poland. Always in PLN.
create or replace view app.received_line_list as
select line.purchase_order_id,
       line.position,
       (purchase.received_at at time zone 'Europe/Warsaw')::date as received_on,
       purchase.supplier_id,
       -- Polish order, whatever the language of the database: Ł comes after L.
       supplier.name collate "pl-x-icu" as supplier_name,
       product.category_id,
       category.name collate "pl-x-icu" as category_name,
       line.product_id,
       -- From the catalog now, so a product has one row in a report also after a change of its SKU.
       product.sku,
       product.name collate "pl-x-icu" as product_name,
       line.quantity,
       -- A purchase in EUR keeps the rate of its submission, so a later one changes nothing.
       case purchase.currency when 'PLN' then line.net else round(line.net * purchase.exchange_rate, 2) end as net
from app.purchase_orders purchase
join app.purchase_order_lines line on line.purchase_order_id = purchase.id
join app.suppliers supplier on supplier.id = purchase.supplier_id
join app.products product on product.id = line.product_id
join app.categories category on category.id = product.category_id
where purchase.status = 'received';

grant select on app.received_line_list to erp_reader;
