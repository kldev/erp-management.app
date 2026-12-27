package erp.seed;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Map;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The generated data, which the other tests leave out. All the tests but one only read the same
 * database.
 */
class ManySeedIT {

    private static final LocalDate TODAY = LocalDate.now(ExchangeRate.POLAND);

    private static TestDatabase database;
    private static SeedRun first;

    @BeforeAll
    static void seed() throws Exception {
        database = TestDatabase.create("erp_many");
        first = SeedRun.of(database.settings(true, TODAY));
        assertThat(first.errors()).isEmpty();
        assertThat(first.exitCode()).isZero();
    }

    @Test
    void fillsTheLists() throws Exception {
        assertThat(first.output())
                .contains(
                        "More catalog: 493 added, 0 already there",
                        "More stock: 464 added, 0 already there",
                        "More customers: 40 added, 0 already there",
                        "More suppliers: 45 added, 0 already there",
                        "Orders and purchases of a year: 420 added, 0 already there",
                        "Invoices: 283 added, 0 already there")
                .doesNotContain("skipped");
        // 24 products, 12 customers, 5 suppliers, 11 orders, 20 invoices and 7 purchases are
        // written by hand.
        assertThat(
                        database.query(
                                """
                                select (select count(*) from app.products), (select count(*) from app.customers),
                                       (select count(*) from app.suppliers), (select count(*) from app.orders),
                                       (select count(*) from app.invoices),
                                       (select count(*) from app.purchase_orders)
                                """))
                .containsExactly("500|52|50|311|283|127");
        assertThat(
                        database.query(
                                """
                                select distinct status from app.orders
                                where id > '00000000-0000-7000-8000-000000015000' order by 1
                                """))
                .containsExactly("cancelled", "delivered", "pending", "shipped");
        assertThat(
                        database.query(
                                """
                                select product_id from app.stock_items
                                where quantity <> (select sum(change) from app.stock_movements movement
                                                   where movement.product_id = stock_items.product_id)
                                """))
                .isEmpty();
    }

    @Test
    void doesNotListHundredsOfItems() {
        assertThat(first.output())
                .contains("  + LMP-001 Lampa biurkowa")
                .doesNotContain("  + STO-001", "  + Apteka Pod Dębem", "  + INV-");
    }

    @Test
    void theSecondRunAddsNothing() throws Exception {
        var changes = database.query("select count(*), max(id) from audit.change_log");

        var second = SeedRun.of(database.settings(true, TODAY));

        assertThat(second.exitCode()).isZero();
        assertThat(second.output())
                .contains("Orders and purchases of a year: 0 added, 420 already there")
                .doesNotContainPattern("[1-9][0-9]* added")
                .doesNotContain("skipped");
        assertThat(database.query("select count(*), max(id) from audit.change_log"))
                .isEqualTo(changes);
    }

    @Test
    void theDocumentsComeFromTheLastTwelveMonths() throws Exception {
        assertThat(
                        database.query(
                                """
                                select min(created_at) between now() - interval '13 months' and now() - interval '11 months',
                                       count(distinct date_trunc('month', created_at)) >= 12, max(created_at) <= now()
                                from app.orders
                                """))
                .containsExactly("t|t|t");
        numbersGrowWithDates(database);
    }

    @Test
    void theDatesFitTogether() throws Exception {
        // Goods move in the order of time.
        assertThat(
                        database.query(
                                """
                                select sku from (
                                    select product_id, created_at,
                                           lag(created_at) over (partition by product_id order by position) as before
                                    from app.stock_movements) movement
                                join app.products on id = product_id where movement.created_at < before
                                """))
                .isEmpty();
        // Every status follows the one before, and an invoice follows its order.
        assertThat(
                        database.query(
                                """
                                select number from app.orders
                                where shipped_at < created_at or delivered_at < shipped_at or cancelled_at < created_at
                                   or greatest(shipped_at, delivered_at, cancelled_at) > now()
                                union all
                                select number from app.purchase_orders
                                where submitted_at < created_at or approved_at < submitted_at or received_at < approved_at
                                   or cancelled_at < submitted_at or greatest(approved_at, received_at, cancelled_at) > now()
                                   or exchange_rate_date >= created_at::date
                                union all
                                select invoice.number from app.invoices invoice join app.orders on orders.id = order_id
                                where invoice.created_at < orders.created_at or invoice.paid_at < invoice.created_at
                                """))
                .isEmpty();
    }

    @Test
    void threePeopleHaveAddedTheOrdersInEveryWeek() throws Exception {
        // The ones written by hand belong to the system.
        assertThat(
                        database.query(
                                """
                                select name from app.orders join app.accounts on accounts.id = orders.created_by
                                group by name order by count(*) desc
                                """))
                .containsExactly("Piotr Wrona", "Kinga Maj", "Marek Dudek", "System");
        assertThat(
                        database.query(
                                """
                                select count(distinct date_trunc('week', created_at at time zone 'Europe/Warsaw'))
                                from app.orders
                                where status <> 'cancelled'
                                  and created_at at time zone 'Europe/Warsaw'
                                      < date_trunc('week', now() at time zone 'Europe/Warsaw')
                                  and created_at at time zone 'Europe/Warsaw'
                                      >= date_trunc('week', now() at time zone 'Europe/Warsaw') - interval '8 weeks'
                                """))
                .containsExactly("8");
        // The history and the movements of goods name the same person.
        assertThat(
                        database.query(
                                """
                                select number from app.orders join audit.change_log on row_id = orders.id
                                where actor_id <> created_by
                                union all
                                select number from app.orders join app.stock_movements movement on document_id = orders.id
                                where movement.created_by <> orders.created_by
                                """))
                .isEmpty();
    }

    @Test
    void theHistorySaysTheSameAsTheDocuments() throws Exception {
        theHistoryAgrees(database);
        // Switched off only while something is moved into the past.
        assertThat(
                        database.query(
                                """
                                select tgname from pg_trigger where not tgisinternal and tgenabled <> 'O'
                                """))
                .isEmpty();
    }

    /**
     * The database has its own clock, so with a day from last year the procedures give every number
     * the wrong year.
     */
    @Test
    void continuesAfterAnInterruptedRunWithNumbersOfAnotherYear() throws Exception {
        var other = TestDatabase.create("erp_other_year");
        var lastYear = TODAY.getYear() - 1;
        var settings = other.settings(true, LocalDate.of(lastYear, 7, 1));
        // Fails at the first generated order that is cancelled, after many others.
        other.execute(
                """
                alter table app.orders add constraint interrupted
                    check (id < '00000000-0000-7000-8000-000000015000' or status <> 'cancelled')
                """);
        assertThat(SeedRun.of(settings).exitCode()).isEqualTo(1);
        assertThat(other.query("select from app.orders")).hasSizeBetween(1, 299);
        other.execute("alter table app.orders drop constraint interrupted");

        assertThat(SeedRun.of(settings).exitCode()).isZero();

        assertThat(
                        other.query(
                                """
                                select split_part(min(number), '-', 2), split_part(max(number), '-', 2), count(*)
                                from app.orders where id > '00000000-0000-7000-8000-000000015000'
                                """))
                .containsExactly("%d|%d|300".formatted(lastYear - 1, lastYear));
        numbersGrowWithDates(other);
        theHistoryAgrees(other);
    }

    /** The numbers of each year begin with 1, have no gap and grow together with the dates. */
    private static void numbersGrowWithDates(TestDatabase database) throws SQLException {
        var dates =
                Map.of(
                        "orders", "created_at",
                        "purchase_orders", "created_at",
                        "invoices", "issue_date");
        for (var date : dates.entrySet()) {
            assertThat(
                            database.query(
                                    """
                                    select number from (
                                        select number, split_part(number, '-', 2)::int as of_year,
                                               split_part(number, '-', 3)::int as place, %1$s as at,
                                               row_number() over (
                                                   partition by split_part(number, '-', 2) order by number) as expected,
                                               lag(%1$s) over (order by number) as before
                                        from app.%2$s where number is not null) document
                                    where place <> expected or of_year <> extract(year from at) or at < before
                                    """
                                            .formatted(date.getValue(), date.getKey())))
                    .as(date.getKey())
                    .isEmpty();
        }
        // The next document of each year gets the next number.
        assertThat(
                        database.query(
                                """
                                select kind, year from app.document_numbers counter
                                where last_number <> (
                                    select count(*) from (
                                        select 'SO' as of_kind, number from app.orders
                                        union all select 'PO', number from app.purchase_orders
                                        union all select 'INV', number from app.invoices) document
                                    where of_kind = kind and split_part(number, '-', 2)::int = year)
                                """))
                .isEmpty();
        // The movements name the documents as they are called now.
        assertThat(
                        database.query(
                                """
                                select document_number from app.stock_movements
                                where document_id is not null and document_number not in (
                                    select number from app.orders union all select number from app.purchase_orders)
                                """))
                .isEmpty();
    }

    private static void theHistoryAgrees(TestDatabase database) throws SQLException {
        assertThat(
                        database.query(
                                """
                                select row_id from audit.change_log change
                                join (select id, number, created_at, shipped_at as first, delivered_at as last
                                      from app.orders
                                      union all select id, number, created_at, submitted_at, received_at
                                      from app.purchase_orders) document
                                  on document.id = change.row_id
                                where before = '{}' and (changed_at <> created_at or after ->> 'number' <> number)
                                   or after ->> 'status' in ('shipped', 'submitted')
                                      and (changed_at <> first
                                           or (after ->> 'shipped_at')::timestamptz <> first)
                                   or after ->> 'status' in ('delivered', 'received') and changed_at <> last
                                """))
                .isEmpty();
        assertThat(
                        database.query(
                                """
                                select row_id from audit.change_log change
                                join (select id, created_at, paid_at from app.invoices
                                      union all select id, created_at, null from app.products
                                      union all select id, created_at, null from app.customers
                                      union all select id, created_at, null from app.suppliers) item
                                  on item.id = change.row_id
                                where before = '{}' and changed_at <> created_at
                                   or after ->> 'status' = 'paid' and changed_at <> paid_at
                                """))
                .isEmpty();
    }
}
