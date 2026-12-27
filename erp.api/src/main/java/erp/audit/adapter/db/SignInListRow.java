package erp.audit.adapter.db;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.Immutable;

/** A row of the view app.sign_in_list. Read only. The view does not show the key of the session. */
@Entity
@Immutable
@Table(schema = "app", name = "sign_in_list")
@IdClass(SignInListRow.Key.class)
class SignInListRow {

    /** One person signs in once at a time. */
    record Key(UUID personId, Instant signedInAt) {}

    @Id UUID personId;
    @Id Instant signedInAt;

    String personName;
    Instant lastUsedAt;
    Instant endedAt;
    String state;

    protected SignInListRow() {}
}
