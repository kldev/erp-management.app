package erp.audit.adapter.db;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.Immutable;

/** A row of the view app.change_list. Read only. */
@Entity
@Immutable
@Table(schema = "app", name = "change_list")
class ChangeListRow {

    @Id long id;

    String tableName;
    UUID rowId;
    String before;
    String after;
    UUID personId;
    String personName;
    Instant changedAt;

    protected ChangeListRow() {}
}
