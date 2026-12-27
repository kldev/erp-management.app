package erp.audit;

import static erp.catalog.CatalogRows.addCategory;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import erp.testing.ApiSupport;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

/** One trigger function writes the history of all tables, so it is checked here once. */
class ChangeLogIT extends ApiSupport {

    /**
     * The followed tables with the columns given to the trigger: the one with the id and those left
     * out.
     */
    private static final String TRIGGERS =
            """
            (select class.oid as id, class.relname::text as name,
                    array_remove(string_to_array(encode(audit.tgargs, 'escape'), '\\000'), '') as arguments
             from pg_trigger audit
             join pg_class class on class.oid = audit.tgrelid
             where audit.tgfoid = 'audit.log_change'::regproc) followed
            """;

    /**
     * A new column gets a history by itself. The list in the file makes somebody decide: add the
     * column there, or leave it out in the trigger of the table, which every secret needs. The
     * front end has a name for every column of the file.
     */
    @Test
    void onlyTheseColumnsHaveAHistory() throws Exception {
        var expected =
                JSON
                        .readTree(Files.readString(Path.of("followed-columns.json")))
                        .properties()
                        .stream()
                        .map(table ->
                                table.getKey()
                                        + ": "
                                        + String.join(
                                                ", ",
                                                table.getValue()
                                                        .valueStream()
                                                        .map(column -> column.asString())
                                                        .toList()))
                        .toList();

        var found =
                ADMIN.sql(
                                "select followed.name || ': '"
                                        + " || string_agg(col.attname, ', ' order by col.attname collate \"C\") as line from "
                                        + TRIGGERS
                                        + """
                                        join pg_attribute col
                                            on col.attrelid = followed.id and col.attnum > 0 and not col.attisdropped
                                        where col.attname <> all (followed.arguments)
                                        group by followed.name order by followed.name collate "C"
                                        """)
                        .query(String.class)
                        .list();

        assertThat(found).isEqualTo(expected);
    }

    /** The database accepts a misspelled one, and then the column would have a history. */
    @Test
    void theTriggersNameOnlyColumnsThatExist() {
        assertThat(
                        ADMIN.sql(
                                        "select followed.name || '.' || argument from "
                                                + TRIGGERS
                                                + """
                                                cross join unnest(followed.arguments) argument
                                                where not exists (
                                                    select from pg_attribute
                                                    where attrelid = followed.id and attname = argument)
                                                """)
                                .query(String.class)
                                .list())
                .isEmpty();
    }

    @Test
    void oneFunctionWritesTheWholeHistory() {
        assertThat(
                        ADMIN.sql(
                                        "select proname::text from pg_proc where pronamespace = 'audit'::regnamespace")
                                .query(String.class)
                                .list())
                .containsExactly("log_change");
    }

    @Test
    void aNewRowHasNothingBeforeAndADeletedOneNothingAfter() {
        var ewa = addAccount("ewa@example.com", "finance");
        ADMIN.sql("delete from app.account_roles").update();

        assertThat(
                        ADMIN.sql(
                                        "select changes from "
                                                + HISTORY
                                                + " where table_name = 'account_roles' and row_id = ? order by id")
                                .param(ewa)
                                .query(String.class)
                                .list())
                .containsExactly("{} -> {\"role\": \"finance\"}", "{\"role\": \"finance\"} -> {}");
    }

    /**
     * Nobody is known yet while signing in, so such a change must not ask for the person either.
     */
    @Test
    void aChangeWithoutAHistoryNeedsNoPerson() throws Exception {
        var ewa = addAccount("ewa@example.com", "finance");
        nobody().sql("update app.accounts set version = version + 1 where id = ?")
                .param(ewa)
                .update();
        nobody().sql("call app.sign_in_failed(?)").param(ewa).update();
        signIn("ewa@example.com");

        assertThat(
                        ADMIN.sql(
                                        "select operation from "
                                                + HISTORY
                                                + " where table_name = 'accounts' and row_id = ?")
                                .param(ewa)
                                .query(String.class)
                                .list())
                .containsExactly("insert");
    }

    @Test
    void aChangeWithoutAPersonIsUndone() {
        var category = addCategory("Lampy");

        assertThatThrownBy(
                        () -> nobody().sql("update app.categories set name = 'Krzesła'").update())
                .rootCause()
                .isInstanceOfSatisfying(
                        SQLException.class, e -> assertThat(e.getSQLState()).isEqualTo("ER001"));

        assertThat(
                        ADMIN.sql("select name from app.categories where id = ?")
                                .param(category)
                                .query(String.class)
                                .single())
                .isEqualTo("Lampy");
    }

    private static JdbcClient nobody() {
        return JdbcClient.create(new DriverManagerDataSource(URL, "postgres", "test"));
    }
}
