package erp.seed;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.flywaydb.core.Flyway;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.MountableFile;

/**
 * A database on one common server, with the real users and the migrations of the API. The
 * migrations run once, and each database is a copy.
 */
record TestDatabase(String name) {

    static final String SECRET = "test-database";
    static final String PASSWORD = "common password";

    private static final String TEMPLATE = "erp_template";
    private static final String MIGRATIONS =
            "filesystem:../erp.api/src/main/resources/db/migration";

    /** The lowest cost of BCrypt, because the real one would take most of the time of the tests. */
    private static final int PASSWORD_STRENGTH = 4;

    /** Stopped by Testcontainers after the last test. */
    private static final PostgreSQLContainer POSTGRES =
            new PostgreSQLContainer("postgres:18.7")
                    .withUsername("postgres")
                    .withPassword(SECRET)
                    .withCopyFileToContainer(
                            MountableFile.forHostPath("../infrastructure/postgres/roles.sh"),
                            "/roles.sh");

    /** As after the first start of the API, which also saves the exchange rate soon after it. */
    static TestDatabase create(String name) throws Exception {
        start();
        var database = new TestDatabase(name);
        database.replaceWith("template " + TEMPLATE);
        database.saveRate();
        return database;
    }

    static TestDatabase withoutTables(String name) throws Exception {
        start();
        var database = new TestDatabase(name);
        database.replaceWith("");
        return database;
    }

    private static void start() throws Exception {
        if (POSTGRES.isRunning()) {
            return;
        }
        POSTGRES.start();
        createTemplate();
        Flyway.configure()
                .dataSource(url(TEMPLATE), "erp_owner", SECRET)
                .defaultSchema("migrations")
                .locations(MIGRATIONS)
                .load()
                .migrate();
    }

    private static void createTemplate() throws IOException, InterruptedException {
        var result =
                POSTGRES.execInContainer(
                        "env",
                        "PGHOST=127.0.0.1",
                        "PGUSER=postgres",
                        "PGPASSWORD=" + SECRET,
                        "DB_NAME=" + TEMPLATE,
                        "DB_OWNER_PASSWORD=" + SECRET,
                        "DB_APP_PASSWORD=" + SECRET,
                        "DB_READER_PASSWORD=" + SECRET,
                        "bash",
                        "/roles.sh");
        assertThat(result.getExitCode()).as(result.getStderr()).isZero();
    }

    private void replaceWith(String source) throws SQLException {
        try (var admin = connect("postgres");
                var statement = admin.createStatement()) {
            statement.execute("drop database if exists %s with (force)".formatted(name));
            statement.execute("create database %s owner erp_owner %s".formatted(name, source));
        }
    }

    Settings settings(boolean withMany, LocalDate today) {
        return new Settings(
                url(name), SECRET, SECRET, SECRET, PASSWORD, PASSWORD_STRENGTH, withMany, today);
    }

    void saveRate() throws SQLException {
        execute(
                """
                call app.exchange_rate_save('EUR', (now() at time zone 'Europe/Warsaw')::date, 4.3000,
                    '246/A/NBP/2026', (now() at time zone 'Europe/Warsaw')::date - 1)
                """);
    }

    void execute(String sql) throws SQLException {
        try (var admin = connect(name);
                var statement = admin.createStatement()) {
            // Audit triggers need an author.
            statement.execute("set erp.actor_id = '%s'".formatted(Database.SYSTEM));
            statement.execute(sql);
        }
    }

    /** Each row as its values with a bar between them. */
    List<String> query(String sql) throws SQLException {
        try (var admin = connect(name);
                var statement = admin.createStatement();
                var rows = statement.executeQuery(sql)) {
            var found = new ArrayList<String>();
            while (rows.next()) {
                var values = new ArrayList<String>();
                for (int i = 1; i <= rows.getMetaData().getColumnCount(); i++) {
                    values.add(rows.getString(i));
                }
                found.add(String.join("|", values));
            }
            return found;
        }
    }

    private static String url(String database) {
        return "jdbc:postgresql://%s:%d/%s"
                .formatted(POSTGRES.getHost(), POSTGRES.getMappedPort(5432), database);
    }

    /** The superuser prepares data and checks results behind the back of the program. */
    private static Connection connect(String database) throws SQLException {
        return DriverManager.getConnection(url(database), "postgres", SECRET);
    }
}
