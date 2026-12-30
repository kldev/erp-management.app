-- An invoice for an order now needs the version of the order. The procedure without it would stay next to the new one, and
-- let an order be cancelled with an invoice.
drop procedure if exists app.invoice_create(uuid, uuid, uuid, text, date, text, numeric, numeric, numeric, jsonb);
