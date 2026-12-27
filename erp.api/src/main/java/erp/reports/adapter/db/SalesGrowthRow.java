package erp.reports.adapter.db;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.hibernate.annotations.Immutable;

/** A row of the view app.sales_growth_list. Read only. */
@Entity
@Immutable
@Table(schema = "app", name = "sales_growth_list")
class SalesGrowthRow {

    @Id LocalDate month;

    BigDecimal net;
    BigDecimal change;
    BigDecimal changePercent;
    boolean finished;

    protected SalesGrowthRow() {}
}
