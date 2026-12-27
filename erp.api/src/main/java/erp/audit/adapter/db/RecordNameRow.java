package erp.audit.adapter.db;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.util.UUID;
import org.hibernate.annotations.Immutable;

/** A row of the view app.record_name. Read only. */
@Entity
@Immutable
@Table(schema = "app", name = "record_name")
@IdClass(RecordNameRow.Key.class)
class RecordNameRow {

    record Key(String tableName, UUID id) {}

    @Id String tableName;
    @Id UUID id;

    String name;

    protected RecordNameRow() {}
}
