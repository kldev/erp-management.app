package erp.reports.domain;

import erp.shared.domain.Refusal;
import erp.shared.domain.RefusalKind;

public final class ReportErrors {

    /** Somebody else is building the same report now. */
    public static final Refusal BUSY = Refusal.of("report.busy", RefusalKind.CONFLICT);

    /** It was stopped at the limit of time, and the last report has stayed. */
    public static final Refusal TOO_LONG = Refusal.of("report.too_long", RefusalKind.CONFLICT);

    private ReportErrors() {}
}
