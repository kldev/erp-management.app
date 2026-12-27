-- Nobody can add an order with a date in the past, so the ones for the report of weeks are written here.
-- The week is the one of support/oldOrders.ts. Their author is the system account: the API adds the administrator only when
-- there are no people yet. All of them are delivered, so nothing waits for anybody.

insert into app.customers (id, kind, name, email, phone, street, postal_code, city, country, created_by)
values ('00000000-0000-7000-9000-000000000203', 'person', 'Dawny Klient', '', '', 'Długa 1', '30-001', 'Kraków', 'PL',
        '00000000-0000-7000-8000-000000000001');

-- Two in the week of 3 June 2019, and three in the next one.
insert into app.orders (id, number, request_key, customer_id, status, pickup, street, postal_code, city, country, currency,
                        net_total, shipped_at, delivered_at, created_at, created_by)
select gen_random_uuid(), 'SO-2019-0000' || place, gen_random_uuid(), '00000000-0000-7000-9000-000000000203', 'delivered',
       true, 'Składowa 1', '30-002', 'Kraków', 'PL', 'PLN', 100, day + interval '1 day', day + interval '2 days', day,
       '00000000-0000-7000-8000-000000000001'
from (values (1, timestamptz '2019-06-04 10:00+00'), (2, '2019-06-05 10:00+00'), (3, '2019-06-11 10:00+00'),
             (4, '2019-06-11 11:00+00'), (5, '2019-06-12 10:00+00')) old (place, day);
