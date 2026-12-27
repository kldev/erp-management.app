package erp.reports.adapter.db;

import java.math.BigDecimal;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

/** Reads the view app.idle_stock_list. Extends Repository, so there is no save. */
interface IdleStockView extends Repository<IdleStockRow, UUID> {

    record Totals(long products, long pieces, BigDecimal value) {}

    @Query(
            """
            select count(row), coalesce(sum(row.quantity), 0), coalesce(sum(row.value), 0)
            from IdleStockRow row
            where row.idleDays >= :days
            """)
    Totals sum(int days);

    Slice<IdleStockRow> findByIdleDaysGreaterThanEqualOrderByValueDescSku(int days, Pageable page);
}
