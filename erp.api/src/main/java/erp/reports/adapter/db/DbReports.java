package erp.reports.adapter.db;

import erp.reports.application.Reports;
import erp.reports.domain.IdleStock;
import erp.reports.domain.OrdersByPerson;
import erp.reports.domain.Period;
import erp.reports.domain.Purchases;
import erp.reports.domain.Receivables;
import erp.reports.domain.Sales;
import erp.reports.domain.SalesGrowth;
import erp.reports.domain.StockValue;
import erp.shared.domain.Currency;
import erp.shared.domain.Money;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.data.domain.Limit;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Component
class DbReports implements Reports {

    private static final Limit LARGEST = Limit.of(Sales.LARGEST);
    private static final Limit LARGEST_RECEIVED = Limit.of(Purchases.LARGEST);

    private final SalesLineView sales;
    private final StockValueListView stock;
    private final ReceivableListView receivables;
    private final ReceivedLineView received;
    private final SalesGrowthView growth;
    private final PersonOrderView personOrders;
    private final IdleStockView idle;
    private final ReportBuildView builds;

    DbReports(
            SalesLineView sales,
            StockValueListView stock,
            ReceivableListView receivables,
            ReceivedLineView received,
            SalesGrowthView growth,
            PersonOrderView personOrders,
            IdleStockView idle,
            ReportBuildView builds) {
        this.sales = sales;
        this.stock = stock;
        this.receivables = receivables;
        this.received = received;
        this.growth = growth;
        this.personOrders = personOrders;
        this.idle = idle;
        this.builds = builds;
    }

    /** One snapshot for all the queries, so the tables add up to the sum. */
    @Override
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public Sales sales(Period period) {
        var from = period.from();
        var to = period.to();
        var totals = sales.sum(from, to);
        return new Sales(
                period,
                totals.invoices(),
                pln(totals.net()),
                pln(totals.vat()),
                sales.sumByMonth(from, to).stream()
                        .collect(
                                Collectors.toMap(
                                        sum -> YearMonth.of(sum.year(), sum.month()),
                                        sum -> pln(sum.net()))),
                sales.sumByCustomer(from, to, LARGEST).stream()
                        .map(sum -> new Sales.Customer(sum.id(), sum.name(), pln(sum.net())))
                        .toList(),
                sales.sumByProduct(from, to, LARGEST).stream()
                        .map(sum ->
                                new Sales.Product(
                                        sum.sku(), sum.name(), sum.pieces(), pln(sum.net())))
                        .toList(),
                pln(totals.services()));
    }

    @Override
    @Transactional(readOnly = true)
    public Money netSales(Period period) {
        return pln(sales.sum(period.from(), period.to()).net());
    }

    /** One snapshot for all the queries, so the tables add up to the sum. */
    @Override
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public Purchases purchases(Period period) {
        var from = period.from();
        var to = period.to();
        var totals = received.sum(from, to);
        return new Purchases(
                period,
                totals.purchases(),
                totals.suppliers(),
                pln(totals.net()),
                received.sumByMonth(from, to).stream()
                        .collect(
                                Collectors.toMap(
                                        sum -> YearMonth.of(sum.year(), sum.month()),
                                        sum -> pln(sum.net()))),
                received.sumBySupplier(from, to, LARGEST_RECEIVED).stream()
                        .map(sum -> new Purchases.Supplier(sum.id(), sum.name(), pln(sum.net())))
                        .toList(),
                received.sumByCategory(from, to, LARGEST_RECEIVED).stream()
                        .map(sum -> new Purchases.Category(sum.id(), sum.name(), pln(sum.net())))
                        .toList(),
                received.sumByProduct(from, to, LARGEST_RECEIVED).stream()
                        .map(sum ->
                                new Purchases.Product(
                                        sum.id(),
                                        sum.sku(),
                                        sum.name(),
                                        sum.pieces(),
                                        pln(sum.net())))
                        .toList());
    }

    @Override
    public SalesGrowth salesGrowth(int year) {
        var first = LocalDate.of(year, 1, 1);
        return new SalesGrowth(
                year,
                growth.findByMonthBetweenOrderByMonth(first, first.withMonth(12)).stream()
                        .map(row ->
                                new SalesGrowth.Month(
                                        row.month,
                                        pln(row.net),
                                        row.change == null ? null : pln(row.change),
                                        row.changePercent,
                                        row.finished))
                        .toList());
    }

    @Override
    public List<OrdersByPerson.PersonWeek> ordersOfPeople(LocalDate firstWeek, LocalDate lastWeek) {
        return personOrders.sumByPersonAndWeek(firstWeek, lastWeek).stream()
                .map(sum ->
                        new OrdersByPerson.PersonWeek(
                                sum.id(), sum.name(), sum.week(), sum.orders(), sum.net()))
                .toList();
    }

    /** One snapshot, so everything comes from the same build and the pages add up to the sum. */
    @Override
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public IdleStock idleStock(int days, int page, int size) {
        var totals = idle.sum(days);
        var slice =
                idle.findByIdleDaysGreaterThanEqualOrderByValueDescSku(
                        days, PageRequest.of(page, size));
        return new IdleStock(
                days,
                builds.findFirstByReportOrderByIdDesc(DbReportBuilds.IDLE_STOCK)
                        .map(row ->
                                new IdleStock.Build(
                                        row.asOf, row.builtAt, row.builtByName, row.tookMs))
                        .orElse(null),
                totals.products(),
                totals.pieces(),
                pln(totals.value()),
                pln(idle.sum(0).value()),
                slice.getContent().stream()
                        .map(row ->
                                new IdleStock.Product(
                                        row.productId,
                                        row.sku,
                                        row.name,
                                        row.active,
                                        row.categoryName,
                                        row.quantity,
                                        pln(row.value),
                                        row.lastSoldOn,
                                        row.idleDays))
                        .toList(),
                slice.hasNext());
    }

    @Override
    public Money wholeStockValue() {
        return pln(stock.sum());
    }

    @Override
    public Money unpaid() {
        return pln(receivables.sum());
    }

    @Override
    public StockValue stockValue() {
        return new StockValue(
                stock.sumByCategory().stream()
                        .map(sum ->
                                new StockValue.Category(
                                        sum.id(),
                                        sum.name(),
                                        sum.products(),
                                        sum.pieces(),
                                        pln(sum.value())))
                        .toList());
    }

    @Override
    public List<Receivables.Due> dues() {
        return receivables.sumByCustomerAndDueDate().stream()
                .map(sum ->
                        new Receivables.Due(
                                sum.customerId(),
                                sum.customerName(),
                                sum.dueDate(),
                                pln(sum.gross())))
                .toList();
    }

    private static Money pln(BigDecimal amount) {
        return new Money(amount, Currency.PLN);
    }
}
