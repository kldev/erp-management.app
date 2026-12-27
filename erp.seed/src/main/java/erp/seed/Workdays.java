package erp.seed;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

/** Nothing happens in the company on Saturdays and Sundays. Holidays are not known here. */
final class Workdays {

    private Workdays() {}

    /** The day this many workdays before today. */
    static LocalDate dayAgo(LocalDate today, int count) {
        var day = today;
        for (var left = count; left > 0; ) {
            day = day.minusDays(1);
            if (day.getDayOfWeek() != DayOfWeek.SATURDAY
                    && day.getDayOfWeek() != DayOfWeek.SUNDAY) {
                left--;
            }
        }
        return day;
    }

    /** This time in Poland on that day, as a moment in UTC. */
    static OffsetDateTime ago(LocalDate today, int count, int hour, int minutes) {
        return dayAgo(today, count)
                .atStartOfDay(ExchangeRate.POLAND)
                .plusHours(hour)
                .plusMinutes(minutes)
                .toOffsetDateTime()
                .withOffsetSameInstant(ZoneOffset.UTC);
    }
}
