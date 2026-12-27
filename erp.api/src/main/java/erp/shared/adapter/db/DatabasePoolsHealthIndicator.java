package erp.shared.adapter.db;

import java.sql.SQLException;
import java.util.Map;
import javax.sql.DataSource;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.health.contributor.AbstractHealthIndicator;
import org.springframework.boot.health.contributor.Health;
import org.springframework.stereotype.Component;

/** Ready means that both users can reach the database, not only the main pool. */
@Component("databasePools")
class DatabasePoolsHealthIndicator extends AbstractHealthIndicator {

    private static final int TIMEOUT_SECONDS = 2;

    private final Map<String, DataSource> pools;

    DatabasePoolsHealthIndicator(DataSource read, @Qualifier("writeDataSource") DataSource write) {
        super("Database pools check failed");
        this.pools = Map.of("erp-read", read, "erp-write", write);
    }

    @Override
    protected void doHealthCheck(Health.Builder builder) throws SQLException {
        for (var pool : pools.entrySet()) {
            try (var connection = pool.getValue().getConnection()) {
                if (!connection.isValid(TIMEOUT_SECONDS)) {
                    builder.down().withDetail("pool", pool.getKey());
                    return;
                }
            }
        }
        builder.up();
    }
}
