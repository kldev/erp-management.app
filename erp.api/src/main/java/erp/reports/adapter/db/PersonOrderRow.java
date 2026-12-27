package erp.reports.adapter.db;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.hibernate.annotations.Immutable;

/** A row of the view app.person_order_list. Read only. */
@Entity
@Immutable
@Table(schema = "app", name = "person_order_list")
class PersonOrderRow {

    @Id UUID orderId;

    UUID personId;
    String personName;
    LocalDate week;
    BigDecimal net;

    protected PersonOrderRow() {}
}
