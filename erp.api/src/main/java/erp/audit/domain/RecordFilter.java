package erp.audit.domain;

import erp.shared.domain.Checks;
import erp.shared.domain.GeneralErrors;
import java.util.UUID;

/** Records of one kind, or one of them. Without a kind all records. */
public record RecordFilter(RecordType type, UUID id) {

    /** The result is valid only when nothing failed. */
    public static RecordFilter check(Checks checks, String record, UUID recordId) {
        var given = record != null && !record.isBlank();
        if (recordId != null && !given) {
            // The identifier alone does not say where to look for it.
            checks.add("record", GeneralErrors.REQUIRED);
        }
        return new RecordFilter(
                given ? RecordType.check(checks, "record", record).orElse(null) : null, recordId);
    }
}
