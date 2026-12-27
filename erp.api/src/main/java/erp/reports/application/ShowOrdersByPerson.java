package erp.reports.application;

import erp.reports.domain.OrdersByPerson;
import erp.shared.application.Today;
import erp.shared.domain.Result;
import java.time.LocalDate;
import org.springframework.stereotype.Service;

@Service
public class ShowOrdersByPerson {

    private final Reports reports;
    private final Today today;

    ShowOrdersByPerson(Reports reports, Today today) {
        this.reports = reports;
        this.today = today;
    }

    /** Any day of the last week. Null means today. */
    public Result<OrdersByPerson> handle(LocalDate day) {
        return switch (OrdersByPerson.checkWeek(day, today.date())) {
            case Result.Ok(var lastWeek) ->
                    Result.ok(
                            OrdersByPerson.of(
                                    lastWeek,
                                    reports.ordersOfPeople(
                                            OrdersByPerson.firstCompared(lastWeek), lastWeek)));
            case Result.Refused(var refusal) -> Result.refused(refusal);
        };
    }
}
