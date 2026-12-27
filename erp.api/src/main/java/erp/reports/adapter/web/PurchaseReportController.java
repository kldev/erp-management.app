package erp.reports.adapter.web;

import erp.reports.application.ShowPurchases;
import erp.reports.domain.Purchases;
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
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reports")
@Tag(name = "reports")
class PurchaseReportController {

    record PurchaseReportResponse(
            @Schema(description = "First day of the period") LocalDate from,
            @Schema(description = "Last day of the period") LocalDate to,
            @Schema(description = "Number of received purchases") long purchases,
            @Schema(description = "Number of their suppliers") long supplierCount,
            @Schema(description = "Net total in PLN") MoneyBody net,
            @Schema(description = "Every month of the period, also without any purchases")
                    List<MonthPurchasesResponse> months,
            @Schema(description = "At most ten suppliers, from the largest one")
                    List<SupplierPurchasesResponse> suppliers,
            @Schema(description = "Net total of the suppliers who are not listed")
                    MoneyBody otherSuppliers,
            @Schema(description = "At most ten categories, from the largest one")
                    List<CategoryPurchasesResponse> categories,
            @Schema(description = "Net total of the categories that are not listed")
                    MoneyBody otherCategories,
            @Schema(description = "At most ten products, from the largest one")
                    List<ProductPurchasesResponse> products,
            @Schema(description = "Net total of the products that are not listed")
                    MoneyBody otherProducts) {

        static PurchaseReportResponse of(Purchases report) {
            return new PurchaseReportResponse(
                    report.period().from(),
                    report.period().to(),
                    report.purchases(),
                    report.supplierCount(),
                    MoneyBody.of(report.net()),
                    report.months().stream().map(MonthPurchasesResponse::of).toList(),
                    report.suppliers().stream().map(SupplierPurchasesResponse::of).toList(),
                    MoneyBody.of(report.otherSuppliers()),
                    report.categories().stream().map(CategoryPurchasesResponse::of).toList(),
                    MoneyBody.of(report.otherCategories()),
                    report.products().stream().map(ProductPurchasesResponse::of).toList(),
                    MoneyBody.of(report.otherProducts()));
        }
    }

    record MonthPurchasesResponse(
            @Schema(description = "First day of the month") LocalDate month,
            @Schema(description = "Net total of the days that belong to the period")
                    MoneyBody net) {

        static MonthPurchasesResponse of(Purchases.Month month) {
            return new MonthPurchasesResponse(month.month().atDay(1), MoneyBody.of(month.net()));
        }
    }

    record SupplierPurchasesResponse(
            @Schema(description = "Identifier of the supplier") UUID id,
            @Schema(description = "Current name of the supplier") String name,
            @Schema(description = "Net total") MoneyBody net) {

        static SupplierPurchasesResponse of(Purchases.Supplier supplier) {
            return new SupplierPurchasesResponse(
                    supplier.id(), supplier.name(), MoneyBody.of(supplier.net()));
        }
    }

    record CategoryPurchasesResponse(
            @Schema(description = "Identifier of the category") UUID id,
            @Schema(description = "Name of the category in which the products are now") String name,
            @Schema(description = "Net total") MoneyBody net) {

        static CategoryPurchasesResponse of(Purchases.Category category) {
            return new CategoryPurchasesResponse(
                    category.id(), category.name(), MoneyBody.of(category.net()));
        }
    }

    record ProductPurchasesResponse(
            @Schema(description = "Identifier of the product") UUID id,
            @Schema(description = "Current SKU") String sku,
            @Schema(description = "Current name") String name,
            @Schema(description = "Pieces received") long pieces,
            @Schema(description = "Net total") MoneyBody net) {

        static ProductPurchasesResponse of(Purchases.Product product) {
            return new ProductPurchasesResponse(
                    product.id(),
                    product.sku(),
                    product.name(),
                    product.pieces(),
                    MoneyBody.of(product.net()));
        }
    }

    private final ShowPurchases showPurchases;

    PurchaseReportController(ShowPurchases showPurchases) {
        this.showPurchases = showPurchases;
    }

    @GetMapping("/purchases")
    @RequirePermission(Permission.REPORTS_READ)
    @Operation(
            summary = "Show the purchases of a period",
            description =
                    "Received purchases by the day of the receipt in Poland, net and in PLN. These are not payments. The period has at most 366 days. A purchase in EUR counts at its own exchange rate.")
    ResponseEntity<PurchaseReportResponse> showPurchases(
            @Parameter(description = "First day of the period") @RequestParam LocalDate from,
            @Parameter(description = "Last day of the period, which also counts") @RequestParam
                    LocalDate to) {
        return Problems.respond(
                showPurchases.handle(from, to),
                purchases -> ResponseEntity.ok(PurchaseReportResponse.of(purchases)));
    }
}
