package erp.audit.adapter.db;

import erp.audit.application.History;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.Repository;
import org.springframework.transaction.annotation.Transactional;

/** Reads the view app.change_list. Extends Repository, not JpaRepository, so there is no save. */
@Transactional(readOnly = true)
interface ChangeListView
        extends Repository<ChangeListRow, Long>, JpaSpecificationExecutor<ChangeListRow> {

    /** Each condition is always present; without a value it is simply true. */
    static Specification<ChangeListRow> matching(History.ChangeFilter filter) {
        var tables = FollowedTables.of(filter.record());
        var recordId = filter.record().id();
        return Specification.allOf(
                (row, _, where) ->
                        switch (tables.size()) {
                            case 0 -> where.conjunction();
                            // Compared with one name, the rows come from the index already sorted.
                            // With a list of names they do not.
                            case 1 -> where.equal(row.get("tableName"), tables.getFirst());
                            default -> row.get("tableName").in(tables);
                        },
                (row, _, where) ->
                        recordId == null
                                ? where.conjunction()
                                : where.equal(row.get("rowId"), recordId),
                Conditions.ofPerson(filter.personId()),
                Conditions.in(filter.days(), "changedAt"));
    }
}
