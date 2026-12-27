package erp.reports.domain;

import erp.shared.domain.Checks;
import erp.shared.domain.GeneralErrors;
import erp.shared.domain.Money;
import erp.shared.domain.Result;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Goods that nobody has bought for at least this many days, as a part of everything in the
 * warehouse. An estimate at the cost from the catalog when the report was built, in PLN. The build
 * is null before the first one, and the products are those of one page.
 */
public record IdleStock(
        int days,
        Build build,
        long products,
        long pieces,
        Money value,
        Money wholeStock,
        List<Product> items,
        boolean hasMore) {

    public static final int DEFAULT_DAYS = 90;

    /** Only a few limits, so everybody talks about the same numbers. */
    private static final List<Integer> LIMITS = List.of(DEFAULT_DAYS, 180, 365);

    /** The day is the one in Poland that the report is about. */
    public record Build(LocalDate asOf, Instant at, String by, int tookMs) {}

    /** The last sale is null when there was none. */
    public record Product(
            UUID id,
            String sku,
            String name,
            boolean active,
            String category,
            int pieces,
            Money value,
            LocalDate lastSoldOn,
            int idleDays) {}

    public static Result<Integer> checkDays(int days) {
        var checks = new Checks();
        if (!LIMITS.contains(days)) {
            checks.add("days", GeneralErrors.OUT_OF_RANGE);
        }
        return checks.failed() ? checks.refused() : Result.ok(days);
    }

    /** With one decimal place. Zero when the warehouse is empty. */
    public BigDecimal sharePercent() {
        return wholeStock.amount().signum() == 0
                ? new BigDecimal("0.0")
                : value.amount()
                        .multiply(BigDecimal.valueOf(100))
                        .divide(wholeStock.amount(), 1, RoundingMode.HALF_UP);
    }
}
