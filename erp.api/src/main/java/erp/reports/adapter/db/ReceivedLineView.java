package erp.reports.adapter.db;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

/** Reads the view app.received_line_list. Extends Repository, so there is no save. */
interface ReceivedLineView extends Repository<ReceivedLineRow, ReceivedLineRow.Key> {

    record Totals(long purchases, long suppliers, BigDecimal net) {}

    record MonthSum(int year, int month, BigDecimal net) {}

    record NamedSum(UUID id, String name, BigDecimal net) {}

    record ProductSum(UUID id, String sku, String name, long pieces, BigDecimal net) {}

    @Query(
            """
            select count(distinct row.purchaseOrderId), count(distinct row.supplierId), coalesce(sum(row.net), 0)
            from ReceivedLineRow row
            where row.receivedOn between :from and :to
            """)
    Totals sum(LocalDate from, LocalDate to);

    @Query(
            """
            select year(row.receivedOn), month(row.receivedOn), sum(row.net)
            from ReceivedLineRow row
            where row.receivedOn between :from and :to
            group by year(row.receivedOn), month(row.receivedOn)
            """)
    List<MonthSum> sumByMonth(LocalDate from, LocalDate to);

    @Query(
            """
            select row.supplierId, row.supplierName, sum(row.net)
            from ReceivedLineRow row
            where row.receivedOn between :from and :to
            group by row.supplierId, row.supplierName
            order by sum(row.net) desc, row.supplierName, row.supplierId
            """)
    List<NamedSum> sumBySupplier(LocalDate from, LocalDate to, Limit limit);

    @Query(
            """
            select row.categoryId, row.categoryName, sum(row.net)
            from ReceivedLineRow row
            where row.receivedOn between :from and :to
            group by row.categoryId, row.categoryName
            order by sum(row.net) desc, row.categoryName, row.categoryId
            """)
    List<NamedSum> sumByCategory(LocalDate from, LocalDate to, Limit limit);

    @Query(
            """
            select row.productId, row.sku, row.productName, sum(row.quantity), sum(row.net)
            from ReceivedLineRow row
            where row.receivedOn between :from and :to
            group by row.productId, row.sku, row.productName
            order by sum(row.net) desc, row.sku
            """)
    List<ProductSum> sumByProduct(LocalDate from, LocalDate to, Limit limit);
}
