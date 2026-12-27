package erp.reports.domain;

import erp.shared.domain.Currency;
import erp.shared.domain.Money;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * Goods received in a period, in PLN. The suppliers, categories and products are only the largest
 * ones, and the rest is counted from the whole, so each table adds up to the same sum.
 */
public record Purchases(
        Period period,
        long purchases,
        long supplierCount,
        Money net,
        Map<YearMonth, Money> byMonth,
        List<Supplier> suppliers,
        List<Category> categories,
        List<Product> products) {

    /** So many suppliers, categories and products have an own row. */
    public static final int LARGEST = 10;

    private static final Money ZERO = Money.zero(Currency.PLN);

    public record Month(YearMonth month, Money net) {}

    public record Supplier(UUID id, String name, Money net) {}

    public record Category(UUID id, String name, Money net) {}

    public record Product(UUID id, String sku, String name, long pieces, Money net) {}

    /** A month in which nothing was received has zero. */
    public List<Month> months() {
        return period.months().stream()
                .map(month -> new Month(month, byMonth.getOrDefault(month, ZERO)))
                .toList();
    }

    public Money otherSuppliers() {
        return without(suppliers.stream().map(Supplier::net));
    }

    public Money otherCategories() {
        return without(categories.stream().map(Category::net));
    }

    public Money otherProducts() {
        return without(products.stream().map(Product::net));
    }

    private Money without(Stream<Money> listed) {
        return net.minus(listed.reduce(ZERO, Money::plus));
    }
}
