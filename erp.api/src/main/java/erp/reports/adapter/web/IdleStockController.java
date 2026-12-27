package erp.reports.adapter.web;

import erp.reports.application.BuildIdleStock;
import erp.reports.application.ShowIdleStock;
import erp.reports.domain.IdleStock;
import erp.shared.adapter.web.MoneyBody;
import erp.shared.adapter.web.Problems;
import erp.shared.adapter.web.RequirePermission;
import erp.shared.domain.Permission;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reports")
@Tag(name = "reports")
class IdleStockController {

    record IdleStockResponse(
            @Schema(description = "Days without a sale, at least") int days,
            @Schema(description = "When and by whom it was built. Null before the first time")
                    ReportBuildResponse build,
            @Schema(description = "Value in PLN of all these goods, not only of this page")
                    MoneyBody value,
            @Schema(description = "Percent of the value of the whole stock, with one decimal place")
                    String sharePercent,
            @Schema(description = "Number of these products") long products,
            @Schema(description = "Pieces in stock") long pieces,
            @Schema(description = "Products on this page, from the most valuable stock")
                    List<IdleProductResponse> items,
            @Schema(description = "There is a next page") boolean hasMore) {

        static IdleStockResponse of(IdleStock stock) {
            return new IdleStockResponse(
                    stock.days(),
                    ReportBuildResponse.of(stock.build()),
                    MoneyBody.of(stock.value()),
                    stock.sharePercent().toPlainString(),
                    stock.products(),
                    stock.pieces(),
                    stock.items().stream().map(IdleProductResponse::of).toList(),
                    stock.hasMore());
        }
    }

    record ReportBuildResponse(
            @Schema(description = "The day in Poland that the report is about") LocalDate asOf,
            @Schema(description = "When it was built") Instant at,
            @Schema(description = "Name of the person who built it") String by,
            @Schema(description = "How long it took, in milliseconds") int tookMs) {

        static ReportBuildResponse of(IdleStock.Build build) {
            return build == null
                    ? null
                    : new ReportBuildResponse(build.asOf(), build.at(), build.by(), build.tookMs());
        }
    }

    record IdleProductResponse(
            @Schema(description = "Identifier of the product") UUID id,
            @Schema(description = "SKU") String sku,
            @Schema(description = "Name") String name,
            @Schema(description = "Could be sold then") boolean active,
            @Schema(description = "Name of the category") String category,
            @Schema(description = "Pieces in stock") int pieces,
            @Schema(description = "Value in PLN") MoneyBody value,
            @Schema(
                            description =
                                    "Day of the last sale in Poland. Null when it has never been sold",
                            nullable = true)
                    LocalDate lastSoldOn,
            @Schema(
                            description =
                                    "Days since the last sale, or since the goods came to an empty shelf when it was later")
                    int idleDays) {

        static IdleProductResponse of(IdleStock.Product product) {
            return new IdleProductResponse(
                    product.id(),
                    product.sku(),
                    product.name(),
                    product.active(),
                    product.category(),
                    product.pieces(),
                    MoneyBody.of(product.value()),
                    product.lastSoldOn(),
                    product.idleDays());
        }
    }

    record ReportBuiltResponse(@Schema(description = "Number of this build") long id) {}

    private final ShowIdleStock showIdleStock;
    private final BuildIdleStock buildIdleStock;

    IdleStockController(ShowIdleStock showIdleStock, BuildIdleStock buildIdleStock) {
        this.showIdleStock = showIdleStock;
        this.buildIdleStock = buildIdleStock;
    }

    @GetMapping("/idle-stock")
    @RequirePermission(Permission.REPORTS_READ)
    @Operation(
            summary = "Show the goods that nobody buys",
            description =
                    "The last built report, which does not change until somebody builds it again. Products in stock without a sale for at least the given days, also inactive ones. A sale is an order that is not cancelled. The value is an estimate at the current cost from the catalog.")
    ResponseEntity<IdleStockResponse> showIdleStock(
            @Parameter(description = "Days without a sale: 90, 180 or 365")
                    @RequestParam(defaultValue = "" + IdleStock.DEFAULT_DAYS)
                    int days,
            @Parameter(description = "Page, counted from 0")
                    @RequestParam(defaultValue = "0")
                    @Min(0)
                    @Max(10_000)
                    int page,
            @Parameter(description = "Products on a page")
                    @RequestParam(defaultValue = "20")
                    @Min(1)
                    @Max(100)
                    int size) {
        return Problems.respond(
                showIdleStock.handle(days, page, size),
                stock -> ResponseEntity.ok(IdleStockResponse.of(stock)));
    }

    @PostMapping("/idle-stock/build")
    @RequirePermission(Permission.REPORTS_READ)
    @Operation(
            summary = "Build the report of idle stock",
            description =
                    "Counts everything again and replaces the last report, for everybody. Refused while somebody else is building it, and stopped after a minute.")
    ResponseEntity<ReportBuiltResponse> buildIdleStock() {
        return Problems.respond(
                buildIdleStock.handle(), id -> ResponseEntity.ok(new ReportBuiltResponse(id)));
    }
}
