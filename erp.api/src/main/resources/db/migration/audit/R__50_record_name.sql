-- What people call a record now. A deleted one is not here, and a draft of an invoice has no number yet.
create or replace view app.record_name as
select 'accounts' as table_name, id, name from app.accounts
union all
select 'categories', id, name from app.categories
union all
select 'products', id, sku from app.products
union all
select 'customers', id, name from app.customers
union all
select 'suppliers', id, name from app.suppliers
union all
select 'orders', id, number from app.orders
union all
select 'invoices', id, number from app.invoices
union all
select 'export_evidence', id, document_number from app.export_evidence
union all
select 'purchase_orders', id, number from app.purchase_orders;

grant select on app.record_name to erp_reader;
