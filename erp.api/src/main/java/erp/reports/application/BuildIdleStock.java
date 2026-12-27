package erp.reports.application;

import erp.reports.domain.ReportErrors;
import erp.shared.application.Today;
import erp.shared.application.WriteSession;
import erp.shared.domain.Result;
import org.springframework.stereotype.Service;

@Service
public class BuildIdleStock {

    private final ReportBuilds builds;
    private final WriteSession writeSession;
    private final Today today;

    BuildIdleStock(ReportBuilds builds, WriteSession writeSession, Today today) {
        this.builds = builds;
        this.writeSession = writeSession;
        this.today = today;
    }

    /** Returns the number of the build. */
    public Result<Long> handle() {
        var run = writeSession.execute(() -> builds.buildIdleStock(today.date()));
        return switch (run.status()) {
            case DONE -> Result.ok(run.id());
            case BUSY -> Result.refused(ReportErrors.BUSY);
            // A mistake in the program. The reason is in the entry.
            case FAILED ->
                    throw new IllegalStateException("The report run " + run.id() + " has failed");
        };
    }
}
