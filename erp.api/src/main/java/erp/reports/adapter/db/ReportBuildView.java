package erp.reports.adapter.db;

import java.util.Optional;
import org.springframework.data.repository.Repository;

/** Reads the view app.report_build_list. Extends Repository, so there is no save. */
interface ReportBuildView extends Repository<ReportBuildRow, Long> {

    Optional<ReportBuildRow> findFirstByReportOrderByIdDesc(String report);
}
