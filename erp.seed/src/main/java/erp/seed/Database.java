package erp.seed;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Optional;
import java.util.UUID;

/**
 * The same two users as in the API: one may only read views, the other may only call procedures. So
 * the program cannot do anything that the API could not. The third one owns the tables, and only
 * what is moved into the past needs it.
 */
class Database implements AutoCloseable {

    /** The account from the migrations that nobody can sign in to. */
    static final UUID SYSTEM = UUID.fromString("00000000-0000-7000-8000-000000000001");

    private static final String NO_SUCH_TABLE = "42P01";
    private static final String NO_SUCH_SCHEMA = "3F000";

    private final Connection reader;
    private final Connection writer;
    private final Connection owner;
    private final LocalDate today;

    private Database(Connection reader, Connection writer, Connection owner, LocalDate today) {
        this.reader = reader;
        this.writer = writer;
        this.owner = owner;
        this.today = today;
    }

    static Database open(Settings settings) {
        var opened = new ArrayList<Connection>();
        try {
            var url = settings.databaseUrl();
            opened.add(DriverManager.getConnection(url, "erp_reader", settings.readerPassword()));
            opened.add(DriverManager.getConnection(url, "erp_app", settings.appPassword()));
            opened.add(DriverManager.getConnection(url, "erp_owner", settings.ownerPassword()));
            opened.get(1).setAutoCommit(false);
            opened.get(2).setAutoCommit(false);
            return new Database(opened.get(0), opened.get(1), opened.get(2), settings.today());
        } catch (SQLException e) {
            for (var connection : opened) {
                try (connection) {
                    // Only closes it.
                } catch (SQLException again) {
                    e.addSuppressed(again);
                }
            }
            throw new SeedException(
                    "Cannot connect to %s: %s".formatted(settings.databaseUrl(), e.getMessage()),
                    e);
        }
    }

    /** The day of the run in Poland. */
    LocalDate today() {
        return today;
    }

    /** Whether the query on a view returns any row. */
    boolean exists(String query, Object... parameters) throws SQLException {
        return read(query, ResultSet::next, parameters);
    }

    /** The identifier in the first row of the query on a view. */
    Optional<UUID> findId(String query, Object... parameters) throws SQLException {
        return read(
                query,
                rows -> rows.next() ? Optional.of(rows.getObject(1, UUID.class)) : Optional.empty(),
                parameters);
    }

    /** The values in the first row of the query on a view. */
    Optional<Object[]> findRow(String query, Object... parameters) throws SQLException {
        return read(
                query,
                rows -> {
                    if (!rows.next()) {
                        return Optional.empty();
                    }
                    var values = new Object[rows.getMetaData().getColumnCount()];
                    for (int i = 0; i < values.length; i++) {
                        values[i] = rows.getObject(i + 1);
                    }
                    return Optional.of(values);
                },
                parameters);
    }

    private <T> T read(String query, Reading<T> reading, Object... parameters) throws SQLException {
        try (var statement = reader.prepareStatement(query)) {
            for (int i = 0; i < parameters.length; i++) {
                statement.setObject(i + 1, parameters[i]);
            }
            return reading.from(statement.executeQuery());
        } catch (SQLException e) {
            if (NO_SUCH_TABLE.equals(e.getSQLState()) || NO_SUCH_SCHEMA.equals(e.getSQLState())) {
                throw new SeedException(
                        "The database is empty. Start the API once, it creates the tables", e);
            }
            throw e;
        }
    }

    private interface Reading<T> {
        T from(ResultSet rows) throws SQLException;
    }

    /** All the calls succeed together or none of them does. */
    void write(Work work) throws SQLException {
        write(writer, work);
    }

    /**
     * With the rights of the owner only when the work moves something to this time in the past.
     * Null means that it does not.
     */
    void write(OffsetDateTime past, Work work) throws SQLException {
        write(past == null ? writer : owner, work);
    }

    private static void write(Connection connection, Work work) throws SQLException {
        try {
            work.run(new Procedures(connection));
            connection.commit();
        } catch (SQLException | RuntimeException e) {
            connection.rollback();
            throw e;
        }
    }

    interface Work {
        void run(Procedures procedures) throws SQLException;
    }

    @Override
    public void close() throws SQLException {
        try (reader;
                writer;
                owner) {
            // Closes all, also when one of them fails.
        }
    }
}
