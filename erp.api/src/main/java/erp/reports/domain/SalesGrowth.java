package erp.reports.domain;

import erp.shared.domain.Checks;
import erp.shared.domain.Currency;
import erp.shared.domain.GeneralErrors;
import erp.shared.domain.Money;
import erp.shared.domain.Result;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Net sales of the months of a year, in PLN, each compared with the month before. */
public record SalesGrowth(int year, List<Month> months) {

    private static final int FIRST_YEAR = 2000;
    private static final int LAST_YEAR = 2099;

    /**
     * The change is null for the first month with any sales. The percent also after a month without
     * them. A month is finished when it cannot grow any more.
     */
    public record Month(
            LocalDate month, Money net, Money change, BigDecimal changePercent, boolean finished) {}

    public static Result<Integer> checkYear(int year) {
        var checks = new Checks();
        if (year < FIRST_YEAR || year > LAST_YEAR) {
            checks.add("year", GeneralErrors.OUT_OF_RANGE);
        }
        return checks.failed() ? checks.refused() : Result.ok(year);
    }

    public Money net() {
        return months.stream().map(Month::net).reduce(Money.zero(Currency.PLN), Money::plus);
    }
}
