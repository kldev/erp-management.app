package erp.reports.adapter.web;

import erp.reports.application.ShowSalesGrowth;
import erp.reports.domain.SalesGrowth;
import erp.shared.adapter.web.MoneyBody;
import erp.shared.adapter.web.Problems;
import erp.shared.adapter.web.RequirePermission;
import erp.shared.domain.Permission;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reports")
@Tag(name = "reports")
class SalesGrowthController {

    record SalesGrowthResponse(
            @Schema(description = "Year of the report") int year,
            @Schema(description = "Net total of the year in PLN") MoneyBody net,
            @Schema(
                            description =
                                    "Months from January, without the ones before the first sale of the company and after the current month")
                    List<MonthGrowthResponse> months) {

        static SalesGrowthResponse of(SalesGrowth growth) {
            return new SalesGrowthResponse(
                    growth.year(),
                    MoneyBody.of(growth.net()),
                    growth.months().stream().map(MonthGrowthResponse::of).toList());
        }
    }

    record MonthGrowthResponse(
            @Schema(description = "First day of the month") LocalDate month,
            @Schema(description = "Net total in PLN") MoneyBody net,
            @Schema(
                            description =
                                    "Difference from the month before. Null for the first month with sales")
                    MoneyBody change,
            @Schema(
                            description =
                                    "The same difference in percent with one decimal place. Null also when nothing was sold in the month before",
                            nullable = true)
                    String changePercent,
            @Schema(description = "False for the current month, which may still grow")
                    boolean finished) {

        static MonthGrowthResponse of(SalesGrowth.Month month) {
            return new MonthGrowthResponse(
                    month.month(),
                    MoneyBody.of(month.net()),
                    MoneyBody.ofNullable(month.change()),
                    month.changePercent() == null ? null : month.changePercent().toPlainString(),
                    month.finished());
        }
    }

    private final ShowSalesGrowth showSalesGrowth;

    SalesGrowthController(ShowSalesGrowth showSalesGrowth) {
        this.showSalesGrowth = showSalesGrowth;
    }

    @GetMapping("/sales-growth")
    @RequirePermission(Permission.REPORTS_READ)
    @Operation(
            summary = "Show how the sales changed from month to month",
            description =
                    "Net sales of the months of a year, in PLN, each compared with the month before. January is compared with December.")
    ResponseEntity<SalesGrowthResponse> showSalesGrowth(
            @Parameter(description = "Year from 2000 to 2099. The current one when it is missing")
                    @RequestParam(required = false)
                    Integer year) {
        return Problems.respond(
                showSalesGrowth.handle(year),
                growth -> ResponseEntity.ok(SalesGrowthResponse.of(growth)));
    }
}
