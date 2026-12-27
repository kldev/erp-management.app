package erp.reports;

import static org.assertj.core.api.Assertions.assertThat;

import erp.catalog.CatalogRows;
import erp.purchasing.SupplierRows;
import erp.testing.ApiSupport;
import java.math.BigDecimal;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

class PurchaseReportIT extends ApiSupport {

    private record Line(UUID product, int quantity, String cost) {}

    private UUID ewa;
    private String key;
    private UUID light;
    private int lastNumber;

    @BeforeEach
    void financeAndSupplier() throws Exception {
        ewa = addAccount("ewa@example.com", "finance");
        key = signIn("ewa@example.com");
        light = SupplierRows.addSupplier("Światło", "1234563218");
    }

    @Test
    void sumsPurchasesByMonthSupplierCategoryAndProduct() throws Exception {
        var nord = SupplierRows.addSupplier("Nord", "5260250274");
        var lamps = CatalogRows.addCategory("Lampy");
        var chairs = CatalogRows.addCategory("Krzesła");
        var lamp = CatalogRows.addProduct("LMP-001", "Lampa", lamps);
        var chair = CatalogRows.addProduct("KRZ-001", "Krzesło", chairs);
        receive(light, "2026-10-15 12:00", null, new Line(lamp, 10, "100"));
        receive(
                light,
                "2026-12-15 12:00",
                null,
                new Line(lamp, 1, "100"),
                new Line(chair, 4, "100"));
        receive(nord, "2026-12-10 12:00", "4.3", new Line(chair, 1, "100"));

        var report = report("2026-10-15", "2026-12-15");

        assertThat(report.get("purchases").asInt()).isEqualTo(3);
        assertThat(report.get("supplierCount").asInt()).isEqualTo(2);
        assertThat(net(report)).isEqualTo("1930.00");
        assertThat(report.at("/net/currency").asString()).isEqualTo("PLN");
        assertThat(report.get("months"))
                .extracting(row -> row.get("month").asString() + " " + net(row))
                .containsExactly("2026-10-01 1000.00", "2026-11-01 0.00", "2026-12-01 930.00");
        assertThat(report.get("suppliers"))
                .extracting(PurchaseReportIT::named)
                .containsExactly(light + " Światło 1500.00", nord + " Nord 430.00");
        assertThat(report.get("categories"))
                .extracting(PurchaseReportIT::named)
                .containsExactly(lamps + " Lampy 1100.00", chairs + " Krzesła 830.00");
        assertThat(report.get("products"))
                .extracting(row ->
                        row.get("sku").asString()
                                + " "
                                + row.get("pieces").asInt()
                                + " "
                                + named(row))
                .containsExactly(
                        "LMP-001 11 " + lamp + " Lampa 1100.00",
                        "KRZ-001 5 " + chair + " Krzesło 830.00");
        for (var others : List.of("otherSuppliers", "otherCategories", "otherProducts")) {
            assertThat(report.at("/" + others + "/amount").asString()).isEqualTo("0.00");
        }
    }

    @Test
    void theDayOfTheReceiptInPolandDecides() throws Exception {
        var lamp = lamp();
        receive(light, "2026-11-30 23:59", null, new Line(lamp, 1, "1"));
        receive(light, "2026-12-01 00:30", null, new Line(lamp, 1, "10"));
        receive(light, "2026-12-31 23:59", null, new Line(lamp, 1, "100"));
        receive(light, "2027-01-01 00:00", null, new Line(lamp, 1, "1000"));

        assertThat(net(report("2026-11-01", "2026-11-30"))).isEqualTo("1.00");
        assertThat(net(report("2026-12-01", "2026-12-31"))).isEqualTo("110.00");
        assertThat(net(report("2026-12-01", "2026-12-30"))).isEqualTo("10.00");
    }

    @Test
    void onlyReceivedPurchasesCount() throws Exception {
        var purchase = add(light, null, new Line(lamp(), 1, "100"));
        for (var status : List.of("draft", "submitted", "approved", "cancelled")) {
            forceStatus(purchase, status, "null", null);
            assertThat(report("2026-05-01", "2026-05-01").get("purchases").asInt())
                    .as(status)
                    .isZero();
        }

        forceStatus(purchase, "received", "timestamptz '2026-05-01 12:00+00'", null);
        assertThat(report("2026-05-01", "2026-05-01").get("purchases").asInt()).isEqualTo(1);
    }

    @Test
    void aLineInEuroIsRoundedAtTheRateOfItsPurchase() throws Exception {
        // Each line is 0.045 zł before rounding. Rounded together they would give 0.09.
        receive(
                light,
                "2026-05-01 12:00",
                "4.5",
                new Line(lamp(), 1, "0.01"),
                new Line(lamp(), 1, "0.01"));

        assertThat(net(report("2026-05-01", "2026-05-01"))).isEqualTo("0.10");
    }

    @Test
    void whatIsBelowTheTenLargestGoesToTheOthers() throws Exception {
        for (var i = 1; i <= 12; i++) {
            var supplier = SupplierRows.addSupplier("Supplier " + i, "%010d".formatted(i));
            receive(
                    supplier,
                    "2026-05-01 12:00",
                    i == 12 ? "4.3" : null,
                    new Line(lamp(), i, "100"));
        }

        var report = report("2026-05-01", "2026-05-01");

        assertThat(net(report)).isEqualTo("11760.00");
        assertThat(report.get("supplierCount").asInt()).isEqualTo(12);
        assertThat(report.at("/suppliers/0/name").asString()).isEqualTo("Supplier 12");
        assertThat(report.at("/suppliers/9/name").asString()).isEqualTo("Supplier 3");
        for (var table : List.of("Suppliers", "Categories", "Products")) {
            assertThat(report.get(table.toLowerCase())).hasSize(10);
            assertThat(report.at("/other" + table + "/amount").asString()).isEqualTo("300.00");
        }
    }

    @Test
    void afterAChangeOfItsNameEachStillHasOneRow() throws Exception {
        var lamp = lamp();
        receive(light, "2026-05-01 12:00", null, new Line(lamp, 1, "100"));
        ADMIN.sql("update app.suppliers set name = 'Nowa nazwa', active = false").update();
        ADMIN.sql("update app.products set sku = 'NEW-001', active = false").update();
        receive(light, "2026-05-02 12:00", null, new Line(lamp, 1, "100"));

        var report = report("2026-05-01", "2026-05-02");

        assertThat(report.get("suppliers"))
                .extracting(PurchaseReportIT::named)
                .containsExactly(light + " Nowa nazwa 200.00");
        assertThat(report.get("products"))
                .extracting(row -> row.get("sku").asString() + " " + net(row))
                .containsExactly("NEW-001 200.00");
    }

    @Test
    void withoutPurchasesThereAreOnlyZeros() throws Exception {
        var report = report("2026-01-31", "2026-01-31");

        assertThat(net(report)).isEqualTo("0.00");
        assertThat(report.get("months")).hasSize(1);
        assertThat(report.get("suppliers")).isEmpty();
    }

    @Test
    void refusesAWrongPeriodAndOtherPeople() throws Exception {
        assertInvalid(period("yesterday", "2026-10-15"), "from general.invalid_format");
        assertInvalid(period("2026-10-15", "2026-10-14"), "to general.out_of_range");
        assertInvalid(period("2026-10-15", "2027-10-16"), "to general.out_of_range");
        assertInvalid(
                call(key, "GET", "/api/reports/purchases?to=2026-10-15"), "from general.required");
        addAccount("jan@example.com", "purchasing");
        assertRefused(
                call(
                        signIn("jan@example.com"),
                        "GET",
                        "/api/reports/purchases?from=2026-10-15&to=2026-10-15"),
                403,
                "general.not_allowed");
    }

    private JsonNode report(String from, String to) throws Exception {
        var response = period(from, to);
        assertThat(response.statusCode()).as(response.body()).isEqualTo(200);
        return json(response);
    }

    private HttpResponse<String> period(String from, String to) throws Exception {
        return call(key, "GET", "/api/reports/purchases?from=" + from + "&to=" + to);
    }

    private static String net(JsonNode row) {
        return row.at("/net/amount").asString();
    }

    private static String named(JsonNode row) {
        return row.get("id").asString() + " " + row.get("name").asString() + " " + net(row);
    }

    /** In a category of its own. */
    private UUID lamp() {
        var number = ++lastNumber;
        return CatalogRows.addProduct(
                "P-%03d".formatted(number), "Lampa", CatalogRows.addCategory("Category " + number));
    }

    /** With a rate the purchase is in euro. */
    private void receive(UUID supplier, String timeInPoland, String rate, Line... lines) {
        forceStatus(
                add(supplier, rate, lines),
                "received",
                "timestamp '%s' at time zone 'Europe/Warsaw'".formatted(timeInPoland),
                rate);
    }

    /** Returns a draft. */
    private UUID add(UUID supplier, String rate, Line... lines) {
        var id = UUID.randomUUID();
        var total = BigDecimal.ZERO;
        for (var line : lines) {
            total =
                    total.add(
                            new BigDecimal(line.cost()).multiply(new BigDecimal(line.quantity())));
        }
        ADMIN.sql(
                        """
                        insert into app.purchase_orders (id, number, request_key, request_digest,
                            supplier_id, author_id, currency, net_total, created_by)
                        values (?, ?, ?, repeat('0', 64), ?, ?, ?, ?, ?)
                        """)
                .params(id, "PO-" + id, id, supplier, ewa, rate == null ? "PLN" : "EUR", total, ewa)
                .update();
        for (var position = 1; position <= lines.length; position++) {
            var line = lines[position - 1];
            // The SKU and the name are the old ones, which the report does not show.
            ADMIN.sql(
                            """
                            insert into app.purchase_order_lines (purchase_order_id, position,
                                product_id, sku, product_name, vat_category, quantity, unit_cost, net)
                            values (?, ?, ?, 'OLD-001', 'Dawna', 'standard', ?, ?, ?)
                            """)
                    .params(
                            id,
                            position,
                            line.product(),
                            line.quantity(),
                            new BigDecimal(line.cost()),
                            new BigDecimal(line.cost()).multiply(new BigDecimal(line.quantity())))
                    .update();
        }
        return id;
    }

    /** All the times at once, which the procedures take from the clock. */
    private void forceStatus(UUID purchase, String status, String receivedAt, String rate) {
        ADMIN.sql(
                        """
                        update app.purchase_orders set status = '%1$s',
                            submitted_at = case when '%1$s' in ('submitted', 'approved', 'received') then now() end,
                            approved_at = case when '%1$s' in ('approved', 'received') then now() end,
                            approved_by = case when '%1$s' in ('approved', 'received') then '%2$s'::uuid end,
                            received_at = %3$s,
                            received_by = case when '%1$s' = 'received' then '%2$s'::uuid end,
                            cancelled_at = case when '%1$s' = 'cancelled' then now() end,
                            exchange_rate = %4$s,
                            exchange_rate_table = case when %4$s::numeric is not null then 'A' end,
                            exchange_rate_date = case when %4$s::numeric is not null then current_date end
                        where id = '%5$s'
                        """
                                .formatted(status, ewa, receivedAt, rate, purchase))
                .update();
    }
}
