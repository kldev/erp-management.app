package erp.reports.adapter.db;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import org.hibernate.annotations.Immutable;

/** A row of the view app.report_build_list. Read only. */
@Entity
@Immutable
@Table(schema = "app", name = "report_build_list")
class ReportBuildRow {

    @Id long id;

    String report;
    LocalDate asOf;
    Instant builtAt;
    String builtByName;
    int tookMs;

    protected ReportBuildRow() {}
}
