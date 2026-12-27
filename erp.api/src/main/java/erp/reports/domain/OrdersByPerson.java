package erp.reports.domain;

import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.toList;

import erp.shared.domain.Checks;
import erp.shared.domain.Currency;
import erp.shared.domain.Money;
import erp.shared.domain.Result;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

/** Weeks from Monday to Sunday, the last one with the chosen day. Each is given as its Monday. */
public record OrdersByPerson(List<LocalDate> weeks, List<Person> people, Added total) {

    private static final int SHOWN = 8;

    /** What one person added in one week. */
    public record PersonWeek(
            UUID personId, String personName, LocalDate week, long orders, BigDecimal net) {}

    /** The change is from the week before, in orders. */
    public record Week(long orders, long change) {}

    /** The weeks are in the order of the report. */
    public record Added(long orders, Money net, List<Week> weeks) {}

    public record Person(UUID id, String name, Added added) {}

    /** Monday of the week with this day, or with today when there is none. */
    public static Result<LocalDate> checkWeek(LocalDate day, LocalDate today) {
        var checks = new Checks();
        if (day != null) {
            checks.day("week", day);
        }
        return checks.failed()
                ? checks.refused()
                : Result.ok(
                        (day == null ? today : day)
                                .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)));
    }

    /** The first shown week is compared with one that is not shown. */
    public static LocalDate firstCompared(LocalDate lastWeek) {
        return lastWeek.minusWeeks(SHOWN);
    }

    /** The added orders come from {@link #firstCompared} to the last week, sorted by the name. */
    public static OrdersByPerson of(LocalDate lastWeek, List<PersonWeek> added) {
        var weeks = IntStream.rangeClosed(1 - SHOWN, 0).mapToObj(lastWeek::plusWeeks).toList();
        var people =
                added.stream()
                        .collect(groupingBy(PersonWeek::personId, LinkedHashMap::new, toList()))
                        .values()
                        .stream()
                        .map(own ->
                                new Person(
                                        own.getFirst().personId(),
                                        own.getFirst().personName(),
                                        sum(weeks, own)))
                        // Somebody may have added something only in the week that is not shown.
                        .filter(person -> person.added().orders() > 0)
                        // People with the same result stay sorted by the name.
                        .sorted(
                                Comparator.comparing((Person person) -> person.added().orders())
                                        .thenComparing(person -> person.added().net().amount())
                                        .reversed())
                        .toList();
        return new OrdersByPerson(weeks, people, sum(weeks, added));
    }

    private static Added sum(List<LocalDate> weeks, List<PersonWeek> added) {
        var net =
                added.stream()
                        .filter(row -> weeks.contains(row.week()))
                        .map(PersonWeek::net)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new Added(
                weeks.stream().mapToLong(week -> ordersIn(week, added)).sum(),
                new Money(net, Currency.PLN),
                weeks.stream()
                        .map(week -> {
                            var orders = ordersIn(week, added);
                            return new Week(orders, orders - ordersIn(week.minusWeeks(1), added));
                        })
                        .toList());
    }

    private static long ordersIn(LocalDate week, List<PersonWeek> added) {
        return added.stream()
                .filter(row -> row.week().equals(week))
                .mapToLong(PersonWeek::orders)
                .sum();
    }
}
