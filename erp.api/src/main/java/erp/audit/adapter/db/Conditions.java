package erp.audit.adapter.db;

import erp.audit.domain.DayRange;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;

/** What both histories may be narrowed to. */
final class Conditions {

    private Conditions() {}

    static <T> Specification<T> ofPerson(UUID personId) {
        return (row, _, where) ->
                personId == null ? where.conjunction() : where.equal(row.get("personId"), personId);
    }

    static <T> Specification<T> in(DayRange days, String time) {
        return Specification.allOf(
                (row, _, where) ->
                        days.start() == null
                                ? where.conjunction()
                                : where.greaterThanOrEqualTo(row.<Instant>get(time), days.start()),
                (row, _, where) ->
                        days.end() == null
                                ? where.conjunction()
                                : where.lessThan(row.<Instant>get(time), days.end()));
    }
}
