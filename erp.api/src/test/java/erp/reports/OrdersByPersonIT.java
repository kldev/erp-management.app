package erp.reports;

import static erp.tax.RateRows.setRate;
import static org.assertj.core.api.Assertions.assertThat;

import erp.sales.OrdersSupport;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

class OrdersByPersonIT extends OrdersSupport {

    private static final String REPORT = "/api/reports/orders-by-person";

    private String finance;

    @BeforeEach
    void financeAndRoundPrices() throws Exception {
        addAccount("ewa@example.com", "finance");
        finance = signIn("ewa@example.com");
        ADMIN.sql("update app.products set price = 100").update();
    }

    @Test
    void comparesTheWeeksOfEachPerson() throws Exception {
        var anna = salesperson("Anna");
        var lukasz = salesperson("Łukasz");
        var lucjan = salesperson("Lucjan");
        add(anna, 3, "2003-11-19 12:00");
        add(anna, 5, "2003-11-26 12:00");
        // The same number and value, so the name decides, in Polish order.
        add(lukasz, 1, "2003-12-03 12:00");
        add(lucjan, 1, "2003-12-03 12:00");

        var report = report("2003-12-05");

        assertThat(report.get("weeks")).hasSize(8);
        assertThat(report.at("/weeks/0").toString())
                .isEqualTo("{\"from\":\"2003-10-13\",\"to\":\"2003-10-19\",\"finished\":true}");
        assertThat(report.at("/weeks/7").toString())
                .isEqualTo("{\"from\":\"2003-12-01\",\"to\":\"2003-12-07\",\"finished\":true}");
        assertThat(report.get("people"))
                .extracting(person -> person.get("name").asString() + " " + text(person))
                .containsExactly(
                        "Anna 8 800.00: 0+0 0+0 0+0 0+0 0+0 3+3 5+2 0-5",
                        "Lucjan 1 100.00: 0+0 0+0 0+0 0+0 0+0 0+0 0+0 1+1",
                        "Łukasz 1 100.00: 0+0 0+0 0+0 0+0 0+0 0+0 0+0 1+1");
        assertThat(text(report.get("total")))
                .isEqualTo("10 1000.00: 0+0 0+0 0+0 0+0 0+0 3+3 5+2 2-3");
        assertThat(report.at("/people/0/id").asString()).isEqualTo(idOf("Anna").toString());
    }

    @Test
    void aCancelledOrderDisappearsFromItsWeek() throws Exception {
        var orders = add(key, 2, "2004-06-09 12:00");
        assertThat(total("2004-06-09")).startsWith("2 200.00:");

        assertThat(move(orders.getFirst(), "cancel", 1).statusCode()).isEqualTo(200);

        assertThat(total("2004-06-09")).startsWith("1 100.00:");
    }

    @Test
    void aWeekEndsAtMidnightInPoland() throws Exception {
        // Sunday and Monday.
        add(key, 1, "2005-12-04 23:30");
        add(key, 2, "2005-12-05 00:30");

        assertThat(total("2005-12-05")).endsWith(" 1+1 2+1");
    }

    @Test
    void aWeekAtTheTurnOfTheYearIsOne() throws Exception {
        add(key, 1, "2008-12-30 12:00");
        add(key, 1, "2009-01-02 12:00");

        assertThat(report("2008-12-31")).isEqualTo(report("2009-01-01"));
        assertThat(total("2009-01-01")).endsWith(" 0+0 2+2");
    }

    @Test
    void anOrderInEuroCountsAtItsOwnRate() throws Exception {
        setRate("4.3000");
        var order = order(line(lamp, 1, null)).put("currency", "EUR");
        var created = json(create(order));
        setRate("5.0000");
        moveToPast(created, "2010-06-09 12:00");

        // 100.00 PLN is 23.26 EUR.
        assertThat(total("2010-06-09")).startsWith("1 100.02:");
    }

    @Test
    void aBlockedPersonStaysAndOneWithoutOrdersIsNotThere() throws Exception {
        add(salesperson("Anna"), 1, "2012-06-06 12:00");
        // In the ninth week from the end.
        add(salesperson("Early"), 1, "2012-04-11 12:00");
        ADMIN.sql("update app.accounts set status = 'blocked' where name = 'Anna'").update();

        var report = report("2012-06-06");

        assertThat(report.get("people"))
                .extracting(person -> person.get("name").asString())
                .containsExactly("Anna");
        assertThat(text(report.get("total")))
                .isEqualTo("1 100.00: 0-1 0+0 0+0 0+0 0+0 0+0 0+0 1+1");
    }

    @Test
    void theCurrentWeekIsNotFinished() throws Exception {
        assertThat(json(call(finance, "GET", REPORT)).get("weeks"))
                .extracting(week -> week.get("finished").asBoolean())
                .containsExactly(true, true, true, true, true, true, true, false);
    }

    @Test
    void refusesAWrongWeekAndOtherPeople() throws Exception {
        assertInvalid(call(finance, "GET", REPORT + "?week=monday"), "week general.invalid_format");
        assertInvalid(
                call(finance, "GET", REPORT + "?week=1999-12-31"), "week general.out_of_range");
        assertRefused(call(key, "GET", REPORT), 403, "general.not_allowed");
    }

    private JsonNode report(String week) throws Exception {
        var response = call(finance, "GET", REPORT + "?week=" + week);
        assertThat(response.statusCode()).as(response.body()).isEqualTo(200);
        return json(response);
    }

    private String total(String week) throws Exception {
        return text(report(week).get("total"));
    }

    /** For example "3 300.00: 1+1 2+1", where +1 is the change. */
    private static String text(JsonNode row) {
        return row.get("orders").asInt()
                + " "
                + row.at("/net/amount").asString()
                + ": "
                + row.get("weeks")
                        .valueStream()
                        .map(week ->
                                "%d%+d"
                                        .formatted(
                                                week.get("orders").asInt(),
                                                week.get("change").asInt()))
                        .collect(Collectors.joining(" "));
    }

    /** Returns the session. */
    private String salesperson(String name) throws Exception {
        var email = "p" + Math.abs(name.hashCode()) + "@example.com";
        var id = addAccount(email, "sales");
        ADMIN.sql("update app.accounts set name = ? where id = ?").params(name, id).update();
        return signIn(email);
    }

    private static UUID idOf(String name) {
        return ADMIN.sql("select id from app.accounts where name = ?")
                .param(name)
                .query(UUID.class)
                .single();
    }

    /** Orders for 100 each. */
    private List<JsonNode> add(String session, int count, String timeInPoland) throws Exception {
        var orders = new ArrayList<JsonNode>();
        for (var i = 0; i < count; i++) {
            var response = create(session, newKey(), order(line(lamp, 1, null)).toString());
            assertThat(response.statusCode()).as(response.body()).isEqualTo(201);
            moveToPast(json(response), timeInPoland);
            orders.add(json(response));
        }
        return orders;
    }

    /** The guard of the table refuses it, so it is switched off, only in this connection. */
    private static void moveToPast(JsonNode order, String timeInPoland) {
        ADMIN.sql(
                        """
                        set session_replication_role = replica;
                        update app.orders set created_at = timestamp '%s' at time zone 'Europe/Warsaw'
                         where id = '%s'
                        """
                                .formatted(timeInPoland, order.get("id").asString()))
                .update();
    }
}
