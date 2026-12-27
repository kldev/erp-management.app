package erp.reports.adapter.db;

import java.time.LocalDate;
import java.util.List;
import org.springframework.data.repository.Repository;
import org.springframework.transaction.annotation.Transactional;

/** Reads the view app.sales_growth_list. Extends Repository, so there is no save. */
@Transactional(readOnly = true)
interface SalesGrowthView extends Repository<SalesGrowthRow, LocalDate> {

    List<SalesGrowthRow> findByMonthBetweenOrderByMonth(LocalDate first, LocalDate last);
}
