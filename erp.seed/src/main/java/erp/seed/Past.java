package erp.seed;

import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

/**
 * Moves what has just been created into the past, in the same transaction. The procedures always
 * use the clock, and that has to stay so in the application. So only the owner of the tables can do
 * it, with the guards and the history switched off for a moment.
 */
final class Past {

    /** When a document was made and when it went through each of its later statuses. */
    record Times(OffsetDateTime created, List<Move> moves) {

        private OffsetDateTime last() {
            return moves.isEmpty() ? created : moves.getLast().at();
        }
    }

    /** The column is the one with the time of this status, or null when the table has none. */
    record Move(String status, String column, OffsetDateTime at) {}

    private interface Work {
        void run() throws SQLException;
    }

    private Past() {}

    /** A product, a company or a category: only when it appeared. */
    static void moveRecord(Procedures owner, String table, UUID id, OffsetDateTime at)
            throws SQLException {
        move(owner, table, id, new Times(at, List.of()));
    }

    static void moveOpeningStock(Procedures owner, UUID movement, OffsetDateTime at)
            throws SQLException {
        withoutTriggers(
                owner,
                "stock_movements",
                () ->
                        owner.call(
                                "update app.stock_movements set created_at = ? where id = ?",
                                at,
                                movement));
    }

    /**
     * With its movements of goods. Returns the number, which is another one when the year is
     * another.
     */
    static String moveDocument(
            Procedures owner, String table, String kind, UUID id, String number, Times times)
            throws SQLException {
        move(owner, table, id, times);
        var newNumber = numberOfYear(owner, kind, number, times.created());
        if (!newNumber.equals(number)) {
            withoutTriggers(
                    owner,
                    table,
                    () ->
                            owner.call(
                                    "update app.%s set number = ? where id = ?".formatted(table),
                                    newNumber,
                                    id));
            owner.call(
                    """
                    update audit.change_log set after = after || jsonb_build_object('number', ?::text)
                    where table_name = ? and row_id = ? and before = '{}'
                    """,
                    newNumber,
                    table,
                    id);
        }
        withoutTriggers(
                owner,
                "stock_movements",
                () ->
                        owner.call(
                                """
                                update app.stock_movements
                                   set created_at = case type when 'issue' then ? else ? end,
                                       document_number = ?
                                 where document_id = ?
                                """,
                                times.created(),
                                times.last(),
                                newNumber,
                                id));
        return newNumber;
    }

    /** The row and its history. */
    static void move(Procedures owner, String table, UUID id, Times times) throws SQLException {
        withoutTriggers(
                owner,
                table,
                () -> {
                    setTime(owner, table, "created_at", id, times.created());
                    for (var move : times.moves()) {
                        if (move.column() != null) {
                            setTime(owner, table, move.column(), id, move.at());
                        }
                    }
                });
        owner.call(
                "update audit.change_log set changed_at = ? where table_name = ? and row_id = ?",
                times.created(),
                table,
                id);
        for (var move : times.moves()) {
            owner.call(
                    """
                    update audit.change_log
                       set changed_at = ?,
                           after = case when ?::text is null then after
                                        else after || jsonb_build_object(?::text, ?::timestamptz) end
                     where table_name = ? and row_id = ? and before <> '{}' and after ->> 'status' = ?
                    """,
                    move.at(),
                    move.column(),
                    move.column(),
                    move.at(),
                    table,
                    id,
                    move.status());
        }
    }

    private static void setTime(
            Procedures owner, String table, String column, UUID id, OffsetDateTime at)
            throws SQLException {
        owner.call("update app.%s set %s = ? where id = ?".formatted(table, column), at, id);
    }

    /**
     * The counter of the current year gives back its last number, which nobody could see yet: until
     * the end of the transaction others wait for it. So no year has a gap.
     */
    private static String numberOfYear(
            Procedures owner, String kind, String number, OffsetDateTime created)
            throws SQLException {
        // For example SO-2026-00001.
        var year = Integer.parseInt(number.split("-")[1]);
        if (created.withOffsetSameInstant(ZoneOffset.UTC).getYear() == year) {
            return number;
        }
        owner.call(
                """
                update app.document_numbers set last_number = last_number - 1
                where kind = ? and year = ?
                """,
                kind,
                year);
        return (String) owner.call("select app.next_document_number(?, ?)", kind, created);
    }

    private static void withoutTriggers(Procedures owner, String table, Work work)
            throws SQLException {
        owner.call("alter table app.%s disable trigger user".formatted(table));
        work.run();
        owner.call("alter table app.%s enable trigger user".formatted(table));
    }
}
