package erp.audit.application;

import erp.audit.domain.ChangeAction;
import erp.audit.domain.DayRange;
import erp.audit.domain.RecordFilter;
import erp.audit.domain.RecordType;
import erp.audit.domain.SessionState;
import erp.shared.application.Chunk;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Who changed what, and who signed in. Written only by the database. */
public interface History {

    /** A null person means everybody. */
    record ChangeFilter(RecordFilter record, UUID personId, DayRange days) {}

    /** A null person means everybody. The days are those of the beginning of the session. */
    record SignInFilter(UUID personId, DayRange days) {}

    /** The name is null for a deleted record, and for one that has no name yet. */
    record Change(
            long id,
            RecordType record,
            UUID recordId,
            String recordName,
            boolean recordExists,
            ChangeAction action,
            List<ChangedField> fields,
            String personName,
            Instant changedAt) {}

    /** The names are those of the records that the values point at, otherwise null. */
    record ChangedField(
            String name, String before, String after, String beforeName, String afterName) {}

    record SignIn(
            UUID personId,
            String personName,
            Instant signedInAt,
            Instant lastUsedAt,
            Instant endedAt,
            SessionState state) {}

    /** From the newest one. */
    Chunk<Change> changes(ChangeFilter filter, int page, int size);

    long countChanges(ChangeFilter filter);

    /** From the newest one. */
    Chunk<SignIn> signIns(SignInFilter filter, int page, int size);

    long countSignIns(SignInFilter filter);
}
