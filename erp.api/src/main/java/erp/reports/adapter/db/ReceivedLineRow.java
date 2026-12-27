package erp.reports.adapter.db;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.hibernate.annotations.Immutable;

/** A row of the view app.received_line_list. Read only. */
@Entity
@Immutable
@Table(schema = "app", name = "received_line_list")
@IdClass(ReceivedLineRow.Key.class)
class ReceivedLineRow {

    record Key(UUID purchaseOrderId, int position) {}

    @Id UUID purchaseOrderId;
    @Id int position;

    LocalDate receivedOn;
    UUID supplierId;
    String supplierName;
    UUID categoryId;
    String categoryName;
    UUID productId;
    String sku;
    String productName;
    int quantity;
    BigDecimal net;

    protected ReceivedLineRow() {}
}
