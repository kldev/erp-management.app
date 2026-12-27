package erp.reports;

import static org.assertj.core.api.Assertions.assertThat;

import erp.catalog.CatalogRows;
import erp.testing.ApiSupport;
import java.net.http.HttpResponse;
import java.sql.DriverManager;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

class IdleStockIT extends ApiSupport {

    private static final String REPORT = "/api/reports/idle-stock";
    private static final LocalDate TODAY = LocalDate.now(ZoneId.of("Europe/Warsaw"));

    private UUID ewa;
    private String key;
    private UUID category;
    private int lastNumber;

    @BeforeEach
    void financeAndCategory() throws Exception {
        ewa = addAccount("ewa@example.com", "finance");
        key = signIn("ewa@example.com");
        category = CatalogRows.addCategory("Lampy");
    }

    @AfterEach
    void whatTheTestsBreak() {
        ADMIN.sql("drop trigger if exists stop on app.idle_stock_report").update();
        ADMIN.sql("drop function if exists app.stop()").update();
        ADMIN.sql("alter table app.idle_stock_report drop constraint if exists broken").update();
    }

    @Test
    void goodsNeverSoldWaitSinceTheirReceipt() throws Exception {
        var lamp = product();
        ADMIN.sql("update app.products set cost = 48.5").update();
        receive(lamp, 70, 100);

        var report = report(90);

        assertThat(report.at("/build/asOf").asString()).isEqualTo(TODAY.toString());
        assertThat(report.at("/build/by").asString()).isEqualTo("ewa");
        assertThat(report.at("/build/tookMs").asInt()).isNotNegative();
        assertThat(report.get("sharePercent").asString()).isEqualTo("100.0");
        assertThat(report.get("products").asInt()).isEqualTo(1);
        assertThat(report.get("pieces").asInt()).isEqualTo(70);
        assertThat(report.get("value").toString())
                .isEqualTo("{\"amount\":\"3395.00\",\"currency\":\"PLN\"}");
        assertThat(report.get("items").toString())
                .isEqualTo(
                        ("[{\"id\":\"%s\",\"sku\":\"P-01\",\"name\":\"Lampa\",\"active\":true,\"category\":\"Lampy\","
                                        + "\"pieces\":70,\"value\":{\"amount\":\"3395.00\",\"currency\":\"PLN\"},"
                                        + "\"lastSoldOn\":null,\"idleDays\":100}]")
                                .formatted(lamp));
        var longer = read(REPORT + "?days=180");
        assertThat(longer.get("sharePercent").asString()).isEqualTo("0.0");
        assertThat(longer.get("items")).isEmpty();
    }

    @Test
    void theLastDayOfTheLimitCounts() throws Exception {
        var before = product();
        receive(before, 10, 300);
        sell(before, 1, 90);
        var after = product();
        receive(after, 10, 300);
        sell(after, 1, 200);
        sell(after, 1, 89);

        var items = items(90);

        assertThat(items).hasSize(1);
        assertThat(items.getFirst().get("id").asString()).isEqualTo(before.toString());
        assertThat(items.getFirst().get("idleDays").asInt()).isEqualTo(90);
        assertThat(items.getFirst().get("lastSoldOn").asString())
                .isEqualTo(TODAY.minusDays(90).toString());
    }

    @Test
    void goodsOnAnEmptyShelfStartAgain() throws Exception {
        var received = product();
        receive(received, 10, 300);
        sell(received, 10, 200);
        receive(received, 5, 1);
        var found = product();
        receive(found, 10, 300);
        sell(found, 10, 200);
        adjust(found, 5, 1);

        assertThat(items(90)).isEmpty();
    }

    @Test
    void moreGoodsOnAFullShelfChangeNothing() throws Exception {
        var lamp = product();
        receive(lamp, 10, 300);
        sell(lamp, 9, 200);
        // As many as there already are, which must not look like an empty shelf.
        receive(lamp, 1, 2);
        adjust(lamp, 3, 1);

        assertThat(items(180))
                .extracting(item -> item.get("idleDays").asInt() + " " + item.get("pieces").asInt())
                .containsExactly("200 5");
    }

    @Test
    void aCancelledOrderIsNotASale() throws Exception {
        var some = product();
        receive(some, 10, 300);
        sell(some, 1, 200);
        sellAndCancel(some, 2, 1);
        // Their return comes to an empty shelf.
        var all = product();
        receive(all, 10, 200);
        sellAndCancel(all, 10, 1);

        assertThat(items(180))
                .extracting(item -> item.get("idleDays").asInt())
                .containsExactly(200, 200);
    }

    @Test
    void onlyGoodsInStockCountAlsoInactiveOnes() throws Exception {
        var gone = product();
        receive(gone, 10, 300);
        sell(gone, 10, 200);
        var inactive = product();
        receive(inactive, 10, 300);
        ADMIN.sql("update app.products set active = false where id = ?").param(inactive).update();
        receive(product(), 30, 1);

        var report = report(90);

        assertThat(report.get("items")).hasSize(1);
        assertThat(report.at("/items/0/id").asString()).isEqualTo(inactive.toString());
        assertThat(report.at("/items/0/active").asBoolean()).isFalse();
        assertThat(report.get("sharePercent").asString()).isEqualTo("25.0");
    }

    @Test
    void thePagesAddUpToTheSum() throws Exception {
        for (var i = 1; i <= 5; i++) {
            // The first two are worth the same.
            receive(product(), Math.max(i, 2), 300);
        }
        build();

        var pages = new ArrayList<JsonNode>();
        for (var page = 0; page < 3; page++) {
            pages.add(read(REPORT + "?days=90&size=2&page=" + page));
        }

        assertThat(pages).allMatch(page -> amount(page).equals("1280.00"));
        assertThat(pages)
                .extracting(page -> page.get("hasMore").asBoolean())
                .containsExactly(true, true, false);
        assertThat(pages.stream().flatMap(page -> page.get("items").valueStream()))
                .extracting(item -> item.get("sku").asString() + " " + amount(item))
                .containsExactly(
                        "P-05 400.00", "P-04 320.00", "P-03 240.00", "P-01 160.00", "P-02 160.00");
    }

    @Test
    void theDayInPolandDecides() throws Exception {
        var before = product();
        receive(before, 10, 300);
        sell(before, 1, 100);
        moveLast(before, 100, "23:59");
        var after = product();
        receive(after, 10, 300);
        sell(after, 1, 99);
        moveLast(after, 99, "00:01");

        assertThat(items(90))
                .extracting(item -> item.get("idleDays").asInt())
                .containsExactly(100, 99);
    }

    @Test
    void beforeTheFirstBuildThereIsNothing() throws Exception {
        receive(product(), 10, 300);

        assertThat(call(key, "GET", REPORT).body())
                .isEqualTo(
                        "{\"days\":90,\"build\":null,\"value\":{\"amount\":\"0.00\",\"currency\":\"PLN\"},"
                                + "\"sharePercent\":\"0.0\",\"products\":0,\"pieces\":0,\"items\":[],\"hasMore\":false}");
    }

    @Test
    void theReportChangesOnlyWhenItIsBuiltAgain() throws Exception {
        var lamp = product();
        receive(lamp, 10, 300);
        build();
        var before = call(key, "GET", REPORT).body();
        sell(lamp, 10, 1);

        assertThat(call(key, "GET", REPORT).body()).isEqualTo(before);
        assertThat(items(90)).isEmpty();
        assertThat(runs("concat_ws(' ', status, row_count)")).containsExactly("done 1", "done 0");
    }

    @Test
    void onlyOnePersonBuildsAtATime() throws Exception {
        try (var other = DriverManager.getConnection(URL, "postgres", "test")) {
            other.setAutoCommit(false);
            other.createStatement()
                    .execute(
                            "select pg_advisory_xact_lock(hashtextextended('erp.report.idle-stock', 0))");
            assertRefused(tryBuild(), 409, "report.busy");
            other.rollback();
        }
        build();

        assertThat(runs("status")).containsExactly("busy", "done");
    }

    @Test
    void aFailedBuildLeavesTheLastReport() throws Exception {
        receive(product(), 10, 300);
        build();
        var before = call(key, "GET", REPORT).body();
        ADMIN.sql(
                        "alter table app.idle_stock_report add constraint broken check (quantity < 1) not valid")
                .update();

        assertThat(tryBuild().statusCode()).isEqualTo(500);

        assertThat(call(key, "GET", REPORT).body()).isEqualTo(before);
        assertThat(runs("status")).containsExactly("done", "failed");
        assertThat(runs("coalesce(error, '')").getLast()).contains("broken");
    }

    /** A trigger tells the limit, so nobody waits for it. */
    @Test
    void aBuildHasAMinute() throws Exception {
        receive(product(), 10, 300);
        stopWith("raise exception 'limit %', current_setting('statement_timeout')");

        assertThat(tryBuild().statusCode()).isEqualTo(500);

        assertThat(runs("error")).containsExactly("limit 1min");
    }

    @Test
    void aBuildStoppedAtTheLimitLeavesTheLastReport() throws Exception {
        receive(product(), 10, 300);
        build();
        var before = call(key, "GET", REPORT).body();
        stopWith("raise exception 'Too long' using errcode = 'query_canceled'");

        assertRefused(tryBuild(), 409, "report.too_long");

        assertThat(call(key, "GET", REPORT).body()).isEqualTo(before);
    }

    @Test
    void refusesWrongData() throws Exception {
        assertInvalid(call(key, "GET", REPORT + "?days=many"), "days general.invalid_format");
        assertInvalid(call(key, "GET", REPORT + "?days=91"), "days general.out_of_range");
        assertInvalid(
                call(key, "GET", REPORT + "?page=-1&size=0"),
                "page general.out_of_range",
                "size general.out_of_range");
    }

    @Test
    void salesMayNotReadNorBuildIt() throws Exception {
        addAccount("piotr@example.com", "sales");
        var piotr = signIn("piotr@example.com");

        assertRefused(call(piotr, "GET", REPORT), 403, "general.not_allowed");
        assertRefused(call(piotr, "POST", REPORT + "/build"), 403, "general.not_allowed");
    }

    private static void stopWith(String statement) {
        ADMIN.sql(
                        "create function app.stop() returns trigger language plpgsql as $$ begin "
                                + statement
                                + "; end $$")
                .update();
        ADMIN.sql(
                        "create trigger stop before insert on app.idle_stock_report"
                                + " for each row execute function app.stop()")
                .update();
    }

    private static List<String> runs(String column) {
        return ADMIN.sql("select " + column + " from app.report_runs order by id")
                .query(String.class)
                .list();
    }

    private static String amount(JsonNode valued) {
        return valued.at("/value/amount").asString();
    }

    private List<JsonNode> items(int days) throws Exception {
        return report(days).get("items").valueStream().toList();
    }

    private JsonNode report(int days) throws Exception {
        build();
        return read(REPORT + "?days=" + days);
    }

    private JsonNode read(String path) throws Exception {
        var response = call(key, "GET", path);
        assertThat(response.statusCode()).as(response.body()).isEqualTo(200);
        return json(response);
    }

    private void build() throws Exception {
        var response = tryBuild();
        assertThat(response.statusCode()).as(response.body()).isEqualTo(200);
        assertThat(json(response).get("id").asLong()).isPositive();
    }

    private HttpResponse<String> tryBuild() throws Exception {
        return call(key, "POST", REPORT + "/build");
    }

    /** Each piece costs 80.00. */
    private UUID product() {
        return CatalogRows.addProduct("P-%02d".formatted(++lastNumber), "Lampa", category);
    }

    private void receive(UUID product, int quantity, int daysAgo) {
        moveStock("receive", UUID.randomUUID(), product, quantity);
        moveLast(product, daysAgo, "12:00");
    }

    private void adjust(UUID product, int change, int daysAgo) {
        adminAs(ewa)
                .sql("call app.stock_adjust(?, ?, ?, 'Found')")
                .params(UUID.randomUUID(), product, change)
                .update();
        moveLast(product, daysAgo, "12:00");
    }

    /** Returns the order. */
    private UUID sell(UUID product, int quantity, int daysAgo) {
        var order = UUID.randomUUID();
        moveStock("issue", order, product, quantity);
        moveLast(product, daysAgo, "12:00");
        return order;
    }

    private void sellAndCancel(UUID product, int quantity, int daysAgo) {
        moveStock("return", sell(product, quantity, daysAgo), product, quantity);
        moveLast(product, daysAgo, "12:00");
    }

    private void moveStock(String move, UUID document, UUID product, int quantity) {
        adminAs(ewa)
                .sql(
                        "call app.stock_"
                                + move
                                + "(?, ?, 'D/1', array[?::uuid], array[?::uuid], array[?::int])")
                .params(
                        move.equals("receive") ? "purchase_order" : "order",
                        document,
                        UUID.randomUUID(),
                        product,
                        quantity)
                .update();
    }

    /**
     * The procedures take the time from the clock, and a trigger keeps the movements as they are.
     * This switches it off only in this connection.
     */
    private static void moveLast(UUID product, int daysAgo, String timeInPoland) {
        ADMIN.sql(
                        """
                        set session_replication_role = replica;
                        update app.stock_movements
                           set created_at = timestamp '%s %s' at time zone 'Europe/Warsaw'
                         where position = (select max(position) from app.stock_movements
                                            where product_id = '%s')
                        """
                                .formatted(TODAY.minusDays(daysAgo), timeInPoland, product))
                .update();
    }
}
