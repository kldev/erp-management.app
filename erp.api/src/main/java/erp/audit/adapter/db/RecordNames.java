package erp.audit.adapter.db;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** The current names of records. A deleted record is not among them. */
final class RecordNames {

    /** Not collected with streams, because a name may be null. */
    private final Map<RecordNameRow.Key, String> names = new HashMap<>();

    RecordNames(List<RecordNameRow> rows) {
        rows.forEach(row -> names.put(new RecordNameRow.Key(row.tableName, row.id), row.name));
    }

    boolean has(String table, UUID id) {
        return names.containsKey(new RecordNameRow.Key(table, id));
    }

    String of(String table, UUID id) {
        return names.get(new RecordNameRow.Key(table, id));
    }
}
