package erp.reports.adapter.db;

import erp.reports.application.ReportBuilds;
import erp.reports.domain.ReportErrors;
import erp.shared.application.RefusedException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** One procedure builds every report. */
@Component
class DbReportBuilds implements ReportBuilds {

    static final String IDLE_STOCK = "idle-stock";

    /** Other changes have a few seconds. The front end waits a little longer than this. */
    private static final String LIMIT = "60s";

    private static final String STATEMENT_TIMEOUT = "57014";

    private final JdbcClient db;

    DbReportBuilds(@Qualifier("writeJdbc") JdbcClient db) {
        this.db = db;
    }

    @Override
    public Run buildIdleStock(LocalDate asOf) {
        // Only until the end of this transaction.
        db.sql("select set_config('statement_timeout', ?, true)")
                .param(LIMIT)
                .query()
                .singleValue();
        try {
            return db.sql(
                            "call app.report_build(?, jsonb_build_object('as_of', ?::date), null, null)")
                    .params(IDLE_STOCK, asOf)
                    .query((row, _) ->
                            new Run(
                                    row.getLong(1),
                                    Status.valueOf(row.getString(2).toUpperCase(Locale.ROOT))))
                    .single();
        } catch (DataAccessException e) {
            if (e.getMostSpecificCause() instanceof SQLException cause
                    && STATEMENT_TIMEOUT.equals(cause.getSQLState())) {
                throw new RefusedException(ReportErrors.TOO_LONG, e);
            }
            throw e;
        }
    }
}
