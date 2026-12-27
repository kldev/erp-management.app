package erp.reports.adapter.db;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.hibernate.annotations.Immutable;

/** A row of the view app.idle_stock_list. Read only. */
@Entity
@Immutable
@Table(schema = "app", name = "idle_stock_list")
class IdleStockRow {

    @Id UUID productId;

    String sku;
    String name;
    boolean active;
    String categoryName;
    int quantity;
    BigDecimal value;
    LocalDate lastSoldOn;
    int idleDays;

    protected IdleStockRow() {}
}
