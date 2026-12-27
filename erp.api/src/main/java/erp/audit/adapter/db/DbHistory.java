package erp.audit.adapter.db;

import erp.audit.application.History;
import erp.audit.domain.ChangeAction;
import erp.audit.domain.SessionState;
import erp.shared.application.Chunk;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.cfg.JsonNodeFeature;
import tools.jackson.databind.json.JsonMapper;

@Component
class DbHistory implements History {

    /** The values of a row that was not there. */
    private static final String NOTHING = "{}";

    /** Numbers stay as they were written, so 129.90 does not become 129.9. */
    private static final JsonMapper JSON =
            JsonMapper.builder()
                    .enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS)
                    .disable(JsonNodeFeature.STRIP_TRAILING_BIGDECIMAL_ZEROES)
                    .build();

    /** An entry with its values read, but still with the names of tables and columns. */
    private record Entry(ChangeListRow row, List<Field> fields) {

        /** All the records it speaks about: the changed one and those its values point at. */
        Stream<UUID> records() {
            return Stream.concat(
                    Stream.of(row.rowId),
                    fields.stream()
                            .filter(field -> FollowedTables.REFERENCES.containsKey(field.name()))
                            .flatMap(field -> Stream.of(field.before(), field.after()))
                            .filter(value -> value != null)
                            .map(UUID::fromString));
        }
    }

    /** A plain list could not have a null in it. */
    private record Field(String name, String before, String after) {}

    private final ChangeListView changes;
    private final SignInListView signIns;
    private final RecordNameView recordNames;

    DbHistory(ChangeListView changes, SignInListView signIns, RecordNameView recordNames) {
        this.changes = changes;
        this.signIns = signIns;
        this.recordNames = recordNames;
    }

    /** One operation gives all its entries the same time, and the identifier keeps their order. */
    @Override
    @Transactional(readOnly = true)
    public Chunk<Change> changes(ChangeFilter filter, int page, int size) {
        var pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "changedAt", "id"));
        var slice = changes.findBy(ChangeListView.matching(filter), query -> query.slice(pageable));
        var entries =
                slice.getContent().stream().map(row -> new Entry(row, fieldsOf(row))).toList();
        // One question about the names of the whole page.
        var ids = entries.stream().flatMap(Entry::records).distinct().toList();
        var names = new RecordNames(ids.isEmpty() ? List.of() : recordNames.findByIdIn(ids));
        return new Chunk<>(
                entries.stream().map(entry -> toChange(entry, names)).toList(), slice.hasNext());
    }

    @Override
    public long countChanges(ChangeFilter filter) {
        return changes.count(ChangeListView.matching(filter));
    }

    @Override
    @Transactional(readOnly = true)
    public Chunk<SignIn> signIns(SignInFilter filter, int page, int size) {
        var newestFirst = Sort.by(Sort.Direction.DESC, "signedInAt").and(Sort.by("personId"));
        var pageable = PageRequest.of(page, size, newestFirst);
        var slice = signIns.findBy(SignInListView.matching(filter), query -> query.slice(pageable));
        return new Chunk<>(
                slice.getContent().stream().map(DbHistory::toSignIn).toList(), slice.hasNext());
    }

    @Override
    public long countSignIns(SignInFilter filter) {
        return signIns.count(SignInListView.matching(filter));
    }

    private static Change toChange(Entry entry, RecordNames names) {
        var row = entry.row();
        var table = FollowedTables.namedIn(row.tableName);
        return new Change(
                row.id,
                FollowedTables.typeOf(row.tableName),
                row.rowId,
                names.of(table, row.rowId),
                names.has(table, row.rowId),
                actionOf(row),
                entry.fields().stream().map(field -> toChangedField(field, names)).toList(),
                row.personName,
                row.changedAt);
    }

    private static ChangeAction actionOf(ChangeListRow row) {
        if (row.before.equals(NOTHING)) {
            return ChangeAction.CREATED;
        }
        return row.after.equals(NOTHING) ? ChangeAction.DELETED : ChangeAction.CHANGED;
    }

    private static ChangedField toChangedField(Field field, RecordNames names) {
        return new ChangedField(
                field.name(),
                field.before(),
                field.after(),
                nameOf(field.name(), field.before(), names),
                nameOf(field.name(), field.after(), names));
    }

    private static String nameOf(String column, String value, RecordNames names) {
        var table = FollowedTables.REFERENCES.get(column);
        return value == null || table == null ? null : names.of(table, UUID.fromString(value));
    }

    /** A new or a deleted row has its columns only on one side. */
    private static List<Field> fieldsOf(ChangeListRow row) {
        var before = JSON.readTree(row.before);
        var after = JSON.readTree(row.after);
        var columns = new ArrayList<>(before.propertyNames());
        after.propertyNames().stream().filter(column -> !before.has(column)).forEach(columns::add);
        return columns.stream()
                .map(column ->
                        new Field(column, textOf(before.path(column)), textOf(after.path(column))))
                .toList();
    }

    private static String textOf(JsonNode value) {
        if (value.isMissingNode() || value.isNull()) {
            return null;
        }
        return value.isString() ? value.stringValue() : value.toString();
    }

    private static SignIn toSignIn(SignInListRow row) {
        return new SignIn(
                row.personId,
                row.personName,
                row.signedInAt,
                row.lastUsedAt,
                row.endedAt,
                SessionState.of(row.state));
    }
}
