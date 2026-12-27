package erp.reports;

import static org.assertj.core.api.Assertions.assertThat;

import erp.invoicing.InvoicesSupport;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import tools.jackson.databind.JsonNode;

class SalesGrowthIT extends InvoicesSupport {

    private static final String REPORT = "/api/reports/sales-growth";

    private int lastNumber;

    @Test
    void comparesEveryMonthWithTheOneBefore() throws Exception {
        sell("2011-12-31", "100.00");
        sell("2012-01-01", "100.00");
        sell("2012-01-31", "50.50");
        sell("2012-02-29", "100.00");
        sell("2012-04-10", "30.00");
        draft(service("Dojazd", "standard", 1, "7.00"));

        var report = report("?year=2012");

        assertThat(report.get("year").asInt()).isEqualTo(2012);
        assertThat(report.at("/net/amount").asString()).isEqualTo("280.50");
        assertThat(report.get("months"))
                .hasSize(12)
                .allMatch(month -> month.get("finished").asBoolean())
                .extracting(SalesGrowthIT::text)
                .startsWith(
                        "2012-01-01 150.50 50.50 50.5",
                        "2012-02-01 100.00 -50.50 -33.6",
                        "2012-03-01 0.00 -100.00 -100.0",
                        // There is no percent of zero.
                        "2012-04-01 30.00 30.00 -",
                        "2012-05-01 0.00 -30.00 -100.0",
                        "2012-06-01 0.00 0.00 -");
    }

    @Test
    void theFirstMonthWithSalesHasNothingToCompare() throws Exception {
        sell("2014-05-10", "100.00");

        assertThat(report("?year=2014").get("months"))
                .hasSize(8)
                .extracting(SalesGrowthIT::text)
                .startsWith("2014-05-01 100.00 - -", "2014-06-01 0.00 -100.00 -100.0");
    }

    @Test
    void withoutAYearItIsTheCurrentOneUpToTheCurrentMonth() throws Exception {
        sell("2014-05-01", "100.00");

        var report = report("");

        assertThat(report.get("year").asInt()).isEqualTo(TODAY.getYear());
        var months = report.get("months");
        assertThat(months).hasSize(TODAY.getMonthValue());
        assertThat(months.valueStream().filter(month -> !month.get("finished").asBoolean()))
                .containsExactly(months.get(months.size() - 1));
    }

    @Test
    void aYearThatHasNotComeHasNoMonths() throws Exception {
        assertThat(call(finance, "GET", REPORT + "?year=2099").body())
                .isEqualTo(
                        "{\"year\":2099,\"net\":{\"amount\":\"0.00\",\"currency\":\"PLN\"},\"months\":[]}");
    }

    @ParameterizedTest
    @CsvSource({"last, invalid_format", "1999, out_of_range", "2100, out_of_range"})
    void refusesAWrongYear(String year, String code) throws Exception {
        assertInvalid(call(finance, "GET", REPORT + "?year=" + year), "year general." + code);
    }

    @Test
    void salesMayNotReadIt() throws Exception {
        assertRefused(call(key, "GET", REPORT), 403, "general.not_allowed");
    }

    private void sell(String day, String net) throws Exception {
        var path = draft(service("Dojazd", "standard", 1, net));
        markSent(path, "INV-" + ++lastNumber, LocalDate.parse(day), LocalDate.parse(day));
    }

    private JsonNode report(String query) throws Exception {
        var response = call(finance, "GET", REPORT + query);
        assertThat(response.statusCode()).as(response.body()).isEqualTo(200);
        return json(response);
    }

    private static String text(JsonNode month) {
        return month.get("month").asString()
                + " "
                + month.at("/net/amount").asString()
                + " "
                + (month.get("change").isNull() ? "-" : month.at("/change/amount").asString())
                + " "
                + (month.get("changePercent").isNull()
                        ? "-"
                        : month.get("changePercent").asString());
    }
}
