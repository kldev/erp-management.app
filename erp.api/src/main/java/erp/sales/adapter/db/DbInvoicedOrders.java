package erp.sales.adapter.db;

import erp.sales.InvoicedOrders;
import erp.sales.application.Orders;
import erp.sales.domain.Order;
import erp.sales.domain.OrderLine;
import erp.sales.domain.OrderStatus;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
class DbInvoicedOrders implements InvoicedOrders {

    private final Orders orders;

    DbInvoicedOrders(Orders orders) {
        this.orders = orders;
    }

    @Override
    public Optional<InvoicedOrder> find(UUID id) {
        return orders.find(id).map(DbInvoicedOrders::toInvoiced);
    }

    private static InvoicedOrder toInvoiced(Order order) {
        return new InvoicedOrder(
                order.id(),
                order.customerId(),
                order.status() == OrderStatus.CANCELLED,
                order.delivery().address().country(),
                order.lines().stream().map(DbInvoicedOrders::toLine).toList(),
                order.version());
    }

    private static Line toLine(OrderLine line) {
        return new Line(
                line.sku(),
                line.productName(),
                line.vatCategory(),
                line.quantity(),
                line.unitPrice(),
                line.discount().percent(),
                line.net());
    }
}
