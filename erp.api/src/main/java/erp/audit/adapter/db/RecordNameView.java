package erp.audit.adapter.db;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.repository.Repository;
import org.springframework.transaction.annotation.Transactional;

/** Reads the view app.record_name. Extends Repository, so there is no save. */
@Transactional(readOnly = true)
interface RecordNameView extends Repository<RecordNameRow, RecordNameRow.Key> {

    List<RecordNameRow> findByIdIn(Collection<UUID> ids);
}
