package erp.reports.adapter.db;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.transaction.annotation.Transactional;

/** Reads the view app.person_order_list. Extends Repository, so there is no save. */
@Transactional(readOnly = true)
interface PersonOrderView extends Repository<PersonOrderRow, UUID> {

    record WeekSum(UUID id, String name, LocalDate week, long orders, BigDecimal net) {}

    @Query(
            """
            select row.personId, row.personName, row.week, count(row), sum(row.net)
            from PersonOrderRow row
            where row.week between :first and :last
            group by row.personId, row.personName, row.week
            order by row.personName, row.personId, row.week
            """)
    List<WeekSum> sumByPersonAndWeek(LocalDate first, LocalDate last);
}
