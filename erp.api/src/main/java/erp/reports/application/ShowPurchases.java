package erp.reports.application;

import erp.reports.domain.Period;
import erp.reports.domain.Purchases;
import erp.shared.domain.Result;
import java.time.LocalDate;
import org.springframework.stereotype.Service;

@Service
public class ShowPurchases {

    private final Reports reports;

    ShowPurchases(Reports reports) {
        this.reports = reports;
    }

    public Result<Purchases> handle(LocalDate from, LocalDate to) {
        return switch (Period.check(from, to)) {
            case Result.Ok(var period) -> Result.ok(reports.purchases(period));
            case Result.Refused(var refusal) -> Result.refused(refusal);
        };
    }
}
