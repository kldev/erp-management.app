# Reports

There are seven reports. Six are counted from views each time somebody opens them. The seventh, idle stock, is
built on demand by a procedure and saved for everybody. The administrator and finance see them (`reports.read`).

| Report | What it shows | Reads |
|---|---|---|
| Sales | sent and paid invoices of a period: by month, the 10 largest customers and products | [`sales_line_list`][sales] |
| Sales growth | net sales of each month of a year, compared with the month before | [`sales_growth_list`][growth] |
| Orders by person | who added how many orders in eight weeks, without the cancelled ones | [`person_order_list`][person] |
| Receivables | unpaid invoices of each customer, by the days after the due date | [`receivable_list`][receivable] |
| Received purchases | what was bought in a period: by month, the 10 largest suppliers, categories and products | [`received_line_list`][received] |
| Stock value | goods in the warehouse by category, at the current cost from the catalog | [`stock_value_list`][stock] |
| Idle stock | goods that nobody has bought for 90, 180 or 365 days | [`idle_stock_list`][idle], saved by a procedure |

## Counted when opened

```mermaid
flowchart LR
  page["Page"] --> usecase["Use case<br/>checks the period"]
  usecase -->|"JPA · pool erp-read"| views[("View<br/>one row for each line, in PLN")]
  usecase --> domain["Domain<br/>others, shares, order"]
  views -->|"SELECT"| tables[("Tables")]
```

The work is split into three parts:

1. **The view says what counts.** It picks the statuses, converts to PLN and takes the day in Poland. For example,
   [`invoice_line_in_pln`][pln] is the only place that says which invoices are sales, and the sales, the sales growth and the
   receivables all use it.
2. **A query groups the rows** by month, customer or product. The database adds up, and only the sums come to the application.
3. **The domain does the rest** in plain Java: months without sales, the row for all others, how late a payment is.

Sales growth is the exception: its view also adds up and compares the months, with the window function `lag`.

What keeps the numbers right:

- **The tables add up to the total.** Only the 10 largest customers have a row, and the rest is the total minus these rows. The
  queries of one report run in one `REPEATABLE READ` transaction, so an invoice sent in the meantime cannot get into only one of them.
- **An old report does not change with the exchange rate.** Each document in EUR is converted at its own saved rate.
- **The home page shows the same amounts.** Its tiles for sales, stock value and receivables use the same views as the reports.

A period has at most 366 days. Partial indexes cover [issued invoices][ix-sales] by the day of issue and
[unpaid ones][ix-receivable] by the due date. As every read, a query may take 10 seconds.

## Built on demand: idle stock

This report has to look through the whole history of stock movements, so it is not counted on every visit. The
button **Build report** counts it, and everybody sees the saved result until somebody builds it again. The page says who built
it and when.

```mermaid
sequenceDiagram
  autonumber
  actor P as Person
  participant A as API
  participant D as PostgreSQL
  P->>A: Build report
  A->>D: call app.report_build
  D->>D: try to lock this report
  alt somebody else is building it
    D-->>A: busy
    A-->>P: refused with report.busy
  else the lock is free
    D->>D: replace the rows of the last report
    D-->>A: done
    A-->>P: the page reads the new report
  end
```

[`report_build`][build] is the common procedure for all reports of this kind, and [`idle_stock_build`][idle-build] counts
this one.

- **One build at a time.** The second person does not wait, but gets a refusal at once.
- **Reading works during a build.** The old rows are removed with `delete` and not `truncate`, so others see the last report until
  the new one is committed.
- **A failed build leaves the last report.** Only the build is undone, and the entry in `report_runs` stays with the error.
- **It has a minute** instead of the usual 5 seconds of a write. After that it is stopped with `report.too_long`, the last
  report stays, and this attempt leaves no entry.

How the idle days are counted: from the last sale, or from the day when goods came to an empty shelf, if that was later. A
cancelled order is not a sale. More goods on a shelf that is not empty change nothing.

## Adding a report

1. A view in [`db/migration/reports`](erp.api/src/main/resources/db/migration/reports), with `grant select` to `erp_reader`.
2. In the module [`erp.reports`](erp.api/src/main/java/erp/reports): a read-only entity and its queries, a record in the domain,
   a use case and a controller with `REPORTS_READ`.
3. A page in [`features/reports`](erp.web/src/features/reports) and an entry in the menu.

A report that takes too long to count on each visit gets a table for its result, a procedure that fills it, a row in
`app.reports` and a branch in `report_build`.

The tests are in [`erp/reports`](erp.api/src/test/java/erp/reports), on a real PostgreSQL, and in
[`e2e/reports`](erp.web/e2e/reports), in a browser. The screens: [what the system does](screenshots/README.md).

[sales]: erp.api/src/main/resources/db/migration/reports/R__50_sales_line_list.sql
[growth]: erp.api/src/main/resources/db/migration/reports/R__50_sales_growth_list.sql
[person]: erp.api/src/main/resources/db/migration/reports/R__50_person_order_list.sql
[receivable]: erp.api/src/main/resources/db/migration/reports/R__50_receivable_list.sql
[received]: erp.api/src/main/resources/db/migration/reports/R__50_received_line_list.sql
[stock]: erp.api/src/main/resources/db/migration/reports/R__50_stock_value_list.sql
[idle]: erp.api/src/main/resources/db/migration/reports/R__50_idle_stock_list.sql
[pln]: erp.api/src/main/resources/db/migration/reports/R__40_invoice_line_in_pln.sql
[build]: erp.api/src/main/resources/db/migration/reports/R__70_report_build.sql
[idle-build]: erp.api/src/main/resources/db/migration/reports/R__70_idle_stock_build.sql
[ix-receivable]: erp.api/src/main/resources/db/migration/reports/V018_01__receivable_index.sql
[ix-sales]: erp.api/src/main/resources/db/migration/reports/V018_02__sales_index.sql
