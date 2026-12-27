package erp.reports.adapter.web;

import erp.reports.application.ShowOrdersByPerson;
import erp.reports.domain.OrdersByPerson;
import erp.shared.adapter.web.MoneyBody;
import erp.shared.adapter.web.Problems;
import erp.shared.adapter.web.RequirePermission;
import erp.shared.application.Today;
import erp.shared.domain.Permission;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reports")
@Tag(name = "reports")
class OrdersByPersonController {

    record OrdersByPersonResponse(
            @Schema(description = "Eight weeks, from the oldest one")
                    List<ReportWeekResponse> weeks,
            @Schema(
                            description =
                                    "Everybody who added an order in these weeks, from the largest number of orders")
                    List<PersonOrdersResponse> people,
            @Schema(description = "All people together") TotalOrdersResponse total) {

        static OrdersByPersonResponse of(OrdersByPerson report, LocalDate today) {
            return new OrdersByPersonResponse(
                    report.weeks().stream()
                            .map(monday -> ReportWeekResponse.of(monday, today))
                            .toList(),
                    report.people().stream().map(PersonOrdersResponse::of).toList(),
                    TotalOrdersResponse.of(report.total()));
        }
    }

    record ReportWeekResponse(
            @Schema(description = "Monday of the week") LocalDate from,
            @Schema(description = "Sunday of the week") LocalDate to,
            @Schema(description = "False for the current week, which may still grow")
                    boolean finished) {

        static ReportWeekResponse of(LocalDate monday, LocalDate today) {
            var sunday = monday.plusDays(6);
            return new ReportWeekResponse(monday, sunday, sunday.isBefore(today));
        }
    }

    record PersonOrdersResponse(
            @Schema(description = "Identifier of the account") UUID id,
            @Schema(description = "Current name of the person") String name,
            @Schema(description = "Number of orders in all the weeks") long orders,
            @Schema(description = "Their net total in PLN") MoneyBody net,
            @Schema(description = "In the order of the weeks of the report")
                    List<WeekOrdersResponse> weeks) {

        static PersonOrdersResponse of(OrdersByPerson.Person person) {
            var added = person.added();
            return new PersonOrdersResponse(
                    person.id(),
                    person.name(),
                    added.orders(),
                    MoneyBody.of(added.net()),
                    added.weeks().stream().map(WeekOrdersResponse::of).toList());
        }
    }

    record TotalOrdersResponse(
            @Schema(description = "Number of orders in all the weeks") long orders,
            @Schema(description = "Their net total in PLN") MoneyBody net,
            @Schema(description = "In the order of the weeks of the report")
                    List<WeekOrdersResponse> weeks) {

        static TotalOrdersResponse of(OrdersByPerson.Added added) {
            return new TotalOrdersResponse(
                    added.orders(),
                    MoneyBody.of(added.net()),
                    added.weeks().stream().map(WeekOrdersResponse::of).toList());
        }
    }

    record WeekOrdersResponse(
            @Schema(description = "Number of orders") long orders,
            @Schema(
                            description =
                                    "How many more than in the week before. Below zero when there were fewer")
                    long change) {

        static WeekOrdersResponse of(OrdersByPerson.Week week) {
            return new WeekOrdersResponse(week.orders(), week.change());
        }
    }

    private final ShowOrdersByPerson showOrdersByPerson;
    private final Today today;

    OrdersByPersonController(ShowOrdersByPerson showOrdersByPerson, Today today) {
        this.showOrdersByPerson = showOrdersByPerson;
        this.today = today;
    }

    @GetMapping("/orders-by-person")
    @RequirePermission(Permission.REPORTS_READ)
    @Operation(
            summary = "Show how many orders each person added week by week",
            description =
                    "Eight weeks from Monday to Sunday in Poland. An order counts for the person who added it, in the week when it was added. Cancelled orders do not count. An order in EUR counts at its own exchange rate.")
    ResponseEntity<OrdersByPersonResponse> showOrdersByPerson(
            @Parameter(
                            description =
                                    "Any day of the last week, from 2000 to 2099. Today when it is missing")
                    @RequestParam(required = false)
                    LocalDate week) {
        return Problems.respond(
                showOrdersByPerson.handle(week),
                report -> ResponseEntity.ok(OrdersByPersonResponse.of(report, today.date())));
    }
}
