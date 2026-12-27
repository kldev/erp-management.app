package erp.audit.domain;

import erp.shared.domain.Checks;
import erp.shared.domain.GeneralErrors;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

/** Days in Poland with both ends, each of which may be null. */
public record DayRange(LocalDate from, LocalDate to) {

    private static final ZoneId POLAND = ZoneId.of("Europe/Warsaw");

    /** The result is valid only when nothing failed. */
    public static DayRange check(Checks checks, LocalDate from, LocalDate to) {
        var known =
                (from == null || checks.day("from", from)) & (to == null || checks.day("to", to));
        if (known && from != null && to != null && to.isBefore(from)) {
            checks.add("to", GeneralErrors.OUT_OF_RANGE);
        }
        return new DayRange(from, to);
    }

    /** The first moment that counts, or null. */
    public Instant start() {
        return from == null ? null : from.atStartOfDay(POLAND).toInstant();
    }

    /** The first moment that does not count any more, or null. */
    public Instant end() {
        return to == null ? null : to.plusDays(1).atStartOfDay(POLAND).toInstant();
    }
}
