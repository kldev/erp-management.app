package erp.reports.application;

import erp.reports.domain.IdleStock;
import erp.shared.domain.Result;
import org.springframework.stereotype.Service;

@Service
public class ShowIdleStock {

    private final Reports reports;

    ShowIdleStock(Reports reports) {
        this.reports = reports;
    }

    public Result<IdleStock> handle(int days, int page, int size) {
        return switch (IdleStock.checkDays(days)) {
            case Result.Ok(var known) -> Result.ok(reports.idleStock(known, page, size));
            case Result.Refused(var refusal) -> Result.refused(refusal);
        };
    }
}
