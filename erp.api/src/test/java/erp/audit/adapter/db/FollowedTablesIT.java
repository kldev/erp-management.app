package erp.audit.adapter.db;

import static org.assertj.core.api.Assertions.assertThat;

import erp.audit.domain.RecordType;
import erp.testing.DatabaseSupport;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

/**
 * The API names every table and every reference of the history, so a new one cannot be forgotten.
 */
class FollowedTablesIT extends DatabaseSupport {

    private static final String FOLLOWED =
            """
            (select class.oid as id, class.relname::text as name,
                    string_to_array(encode(audit.tgargs, 'escape'), '\\000') as arguments
             from pg_trigger audit
             join pg_class class on class.oid = audit.tgrelid
             where audit.tgfoid = 'audit.log_change'::regproc) followed
            """;

    @Test
    void everyFollowedTableIsAKindOfARecord() {
        assertThat(ADMIN.sql("select name from " + FOLLOWED).query(String.class).list())
                .containsExactlyInAnyOrderElementsOf(
                        Arrays.stream(RecordType.values()).map(FollowedTables::tableOf).toList());
    }

    /** Without it a person would see the identifier instead of a name. */
    @Test
    void everyFollowedIdentifierSaysWhatItPointsAt() {
        assertThat(
                        ADMIN.sql(
                                        "select distinct col.attname || ' ' || target.relname from "
                                                + FOLLOWED
                                                + """
                                                join pg_attribute col
                                                    on col.attrelid = followed.id and col.atttypid = 'uuid'::regtype
                                                left join pg_constraint link
                                                    on link.conrelid = followed.id and link.contype = 'f'
                                                        and link.conkey = array[col.attnum]
                                                left join pg_class target on target.oid = link.confrelid
                                                where col.attname <> all (followed.arguments)
                                                """)
                                .query(String.class)
                                .list())
                .containsExactlyInAnyOrderElementsOf(
                        FollowedTables.REFERENCES.entrySet().stream()
                                .map(reference -> reference.getKey() + " " + reference.getValue())
                                .toList());
    }
}
