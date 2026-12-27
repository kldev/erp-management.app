package erp.seed;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** The generated data, without a database. */
class ManyDataTest {

    private static final List<CatalogSeed.Product> PRODUCTS =
            Stream.concat(CatalogSeed.PRODUCTS.stream(), ManyProducts.PRODUCTS.stream()).toList();

    /** Other numbers would mix with the data from an earlier run of the program. */
    @Test
    void theDataIsTheSameInEveryRun() {
        var picks = new Picks(1);
        assertThat(IntStream.range(0, 6).map(_ -> picks.between(1, 1_000_000)))
                .containsExactly(822466, 428520, 890591, 780236, 968762, 530049);
        assertThat(sum(ManyDocuments.ORDERS, OrdersSeed.Order::netTotal)).isEqualTo("1250703.12");
        var purchases =
                ManyDocuments.PURCHASES.stream()
                        .collect(Collectors.partitioningBy(PurchasesSeed.Purchase::inEuro));
        assertThat(sum(purchases.get(false), PurchasesSeed.Purchase::netTotal))
                .isEqualTo("1316069.19");
        assertThat(sum(purchases.get(true), PurchasesSeed.Purchase::netTotal))
                .isEqualTo("23754.78");
    }

    @Test
    void thereIsEnoughOfEverything() {
        assertThat(PRODUCTS).hasSize(500);
        assertThat(SuppliersSeed.SUPPLIERS.size() + ManyCompanies.SUPPLIERS.size()).isEqualTo(50);
        assertThat(CustomersSeed.CUSTOMERS.size() + ManyCompanies.CUSTOMERS.size()).isEqualTo(52);
        assertThat(ManyDocuments.ORDERS).hasSize(300);
        assertThat(ManyDocuments.INVOICES).hasSize(263);
        assertThat(ManyDocuments.PURCHASES).hasSize(120);
    }

    @Test
    void nothingRepeats() {
        assertThat(PRODUCTS).extracting(CatalogSeed.Product::sku).doesNotHaveDuplicates();
        assertThat(PRODUCTS).extracting(CatalogSeed.Product::name).doesNotHaveDuplicates();
        assertThat(ManyCompanies.SUPPLIERS)
                .extracting(SuppliersSeed.Supplier::taxNumber)
                .doesNotHaveDuplicates()
                .doesNotContainAnyElementsOf(
                        SuppliersSeed.SUPPLIERS.stream()
                                .map(SuppliersSeed.Supplier::taxNumber)
                                .toList());
        assertThat(ManyCompanies.CUSTOMERS)
                .extracting(CustomersSeed.Customer::taxNumber)
                .doesNotHaveDuplicates()
                .doesNotContainAnyElementsOf(
                        CustomersSeed.CUSTOMERS.stream()
                                .map(CustomersSeed.Customer::taxNumber)
                                .toList());
    }

    /** The number and the code are written again next to the stock, so they could differ. */
    @Test
    void theStockIsOfTheProductItNames() {
        var skus =
                PRODUCTS.stream()
                        .collect(
                                Collectors.toMap(
                                        CatalogSeed.Product::id, CatalogSeed.Product::sku));
        assertThat(Stream.concat(StockSeed.ITEMS.stream(), ManyDocuments.STOCK.stream()))
                .allSatisfy(item -> assertThat(item.sku()).isEqualTo(skus.get(item.productId())));
    }

    @Test
    void threePeopleSell() {
        var orders =
                ManyDocuments.ORDERS.stream()
                        .collect(
                                Collectors.groupingBy(
                                        OrdersSeed.Order::author, Collectors.counting()));

        assertThat(orders).hasSize(3);
        assertThat(orders.get(seller("Piotr Wrona")))
                .isGreaterThan(orders.get(seller("Kinga Maj")));
        assertThat(orders.get(seller("Kinga Maj")))
                .isGreaterThan(orders.get(seller("Marek Dudek")));
    }

    /** Also on a Sunday, and in the days when the clocks change. */
    @ParameterizedTest
    @ValueSource(strings = {"2026-12-27", "2027-01-01", "2027-03-29", "2027-10-31", "2028-02-29"})
    void everythingHappensOnWorkdaysBeforeToday(LocalDate today) {
        var times =
                Stream.of(
                                ManyDocuments.ORDERS.stream().map(OrdersSeed.Order::times),
                                ManyDocuments.INVOICES.stream().map(InvoicesSeed.Invoice::times),
                                ManyDocuments.PURCHASES.stream().map(PurchasesSeed.Purchase::times))
                        .flatMap(Function.identity())
                        .map(time -> time.apply(today))
                        .toList();
        var start = Workdays.ago(today, ManyDocuments.YEAR, 7, 0);

        assertThat(times)
                .allSatisfy(time -> {
                    assertThat(time.created()).isAfter(start);
                    var before = time.created();
                    for (var move : time.moves()) {
                        assertThat(move.at()).isAfter(before);
                        before = move.at();
                    }
                    var last = before.atZoneSameInstant(ExchangeRate.POLAND).toLocalDate();
                    assertThat(last).isBefore(today);
                    assertThat(last.getDayOfWeek()).isNotIn(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY);
                });
    }

    private static UUID seller(String name) {
        return AccountsSeed.named(name).id();
    }

    private static <T> BigDecimal sum(List<T> documents, Function<T, BigDecimal> amount) {
        return documents.stream().map(amount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
