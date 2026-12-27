package erp.reports.adapter.web;

import static erp.shared.adapter.web.ApiDescription.nullableReference;
import static erp.shared.adapter.web.ApiDescription.property;

import erp.reports.domain.ReportErrors;
import erp.shared.adapter.web.RefusalCodes;
import java.util.List;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Adds what the description cannot learn from types: which objects may be null. */
@Configuration
class ReportsApiDescription {

    @Bean
    RefusalCodes reportRefusalCodes() {
        return RefusalCodes.of(ReportErrors.class);
    }

    @Bean
    OpenApiCustomizer describeReports() {
        return api -> {
            property(
                    api,
                    "DashboardResponse",
                    "overdueInvoices",
                    nullableReference("OverdueInvoicesResponse"));
            for (var amount : List.of("salesThisMonth", "stockValue", "receivables")) {
                property(api, "DashboardResponse", amount, nullableReference("MoneyBody"));
            }
            property(api, "MonthGrowthResponse", "change", nullableReference("MoneyBody"));
            property(api, "IdleStockResponse", "build", nullableReference("ReportBuildResponse"));
        };
    }
}
