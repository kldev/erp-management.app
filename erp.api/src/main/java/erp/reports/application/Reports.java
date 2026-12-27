package erp.reports.application;

import erp.reports.domain.IdleStock;
import erp.reports.domain.OrdersByPerson;
import erp.reports.domain.Period;
import erp.reports.domain.Purchases;
import erp.reports.domain.Receivables;
import erp.reports.domain.Sales;
import erp.reports.domain.SalesGrowth;
import erp.reports.domain.StockValue;
import erp.shared.domain.Money;
import java.time.LocalDate;
import java.util.List;

/** Sums over documents of all modules, always in PLN. */
public interface Reports {

    /** All of it from the same moment. */
    Sales sales(Period period);

    /** Only the net total of {@link #sales}. */
    Money netSales(Period period);

    /** All of it from the same moment. */
    Purchases purchases(Period period);

    /** Only months from the first one with any sales to the current one. */
    SalesGrowth salesGrowth(int year);

    /** For each person and week that has any, by the name. Both weeks are Mondays and count. */
    List<OrdersByPerson.PersonWeek> ordersOfPeople(LocalDate firstWeek, LocalDate lastWeek);

    /** From the last build, all of it from the same moment. */
    IdleStock idleStock(int days, int page, int size);

    /** From the most valuable category. */
    StockValue stockValue();

    /** Only the total of {@link #stockValue}. */
    Money wholeStockValue();

    /** Gross total of all unpaid invoices. */
    Money unpaid();

    /** Of unpaid invoices, one for each customer and due date, by the name of the customer. */
    List<Receivables.Due> dues();
}
