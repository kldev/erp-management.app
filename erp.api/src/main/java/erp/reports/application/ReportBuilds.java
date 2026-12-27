package erp.reports.application;

import erp.shared.application.RefusedException;
import java.time.LocalDate;

/** Reports that are counted on demand and stay the same until somebody builds them again. */
public interface ReportBuilds {

    enum Status {
        DONE,
        BUSY,
        FAILED
    }

    record Run(long id, Status status) {}

    /**
     * Needs an open write session. A failed build throws nothing, because that would also undo the
     * entry about it, so the status has to be read after the session.
     *
     * @throws RefusedException when it takes too long
     */
    Run buildIdleStock(LocalDate asOf);
}
