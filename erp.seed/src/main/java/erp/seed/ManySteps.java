package erp.seed;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Small steps that people see as one. */
record ManySteps(String name, List<SeedStep> steps) implements SeedStep {

    @Override
    public Summary run(Database database) throws SQLException {
        var added = new ArrayList<String>();
        var existing = new ArrayList<String>();
        var skipped = new ArrayList<String>();
        for (var step : steps) {
            var summary = step.run(database);
            added.addAll(summary.added());
            existing.addAll(summary.existing());
            skipped.addAll(summary.skipped());
        }
        return new Summary(added, existing, skipped);
    }
}
