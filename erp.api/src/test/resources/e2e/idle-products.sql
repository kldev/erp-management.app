-- Nobody can add goods with a date in the past, so the ones that have waited for long are written here.
-- The names are those of support/idleStock.ts. Expensive, so they are first whatever other tests add.

insert into app.categories (id, name, created_by)
values ('00000000-0000-7000-9000-000000000010', 'Zalegające', '00000000-0000-7000-8000-000000000001');

insert into app.products (id, sku, name, description, category_id, price, price_currency, cost, cost_currency,
                          vat_category, low_stock_threshold, active, created_by)
select ('00000000-0000-7000-9000-0000000001' || lpad(number::text, 2, '0'))::uuid, 'IDLE-' || lpad(number::text, 2, '0'),
       'Zalegający fotel ' || number, '', '00000000-0000-7000-9000-000000000010', 999999, 'PLN', 900000 - number, 'PLN',
       'standard', 0, number <> 2, '00000000-0000-7000-8000-000000000001'
from generate_series(1, 21) number;

insert into app.stock_items (product_id, quantity)
select id, 1000 from app.products where category_id = '00000000-0000-7000-9000-000000000010';

-- The first one was sold once, 200 days ago. The others have waited since they came.
insert into app.stock_movements (id, product_id, type, change, quantity_after, reason, created_at, created_by)
select gen_random_uuid(), id, 'adjustment', case sku when 'IDLE-01' then 1001 else 1000 end,
       case sku when 'IDLE-01' then 1001 else 1000 end, 'Opening stock', now() - interval '400 days', created_by
from app.products where category_id = '00000000-0000-7000-9000-000000000010';

insert into app.stock_movements (id, product_id, type, change, quantity_after, document_type, document_id, document_number,
                                 created_at, created_by)
values (gen_random_uuid(), '00000000-0000-7000-9000-000000000101', 'issue', -1, 1000, 'order', gen_random_uuid(),
        'SO-2020-00001', now() - interval '200 days', '00000000-0000-7000-8000-000000000001');
