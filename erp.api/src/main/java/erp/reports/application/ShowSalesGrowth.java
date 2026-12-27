package erp.reports.application;

import erp.reports.domain.SalesGrowth;
import erp.shared.application.Today;
import erp.shared.domain.Result;
import org.springframework.stereotype.Service;

@Service
public class ShowSalesGrowth {

    private final Reports reports;
    private final Today today;

    ShowSalesGrowth(Reports reports, Today today) {
        this.reports = reports;
        this.today = today;
    }

    /** A null year means the current one. */
    public Result<SalesGrowth> handle(Integer year) {
        return switch (SalesGrowth.checkYear(year == null ? today.date().getYear() : year)) {
            case Result.Ok(var known) -> Result.ok(reports.salesGrowth(known));
            case Result.Refused(var refusal) -> Result.refused(refusal);
        };
    }
}
