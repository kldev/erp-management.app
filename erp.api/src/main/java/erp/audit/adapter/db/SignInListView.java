package erp.audit.adapter.db;

import erp.audit.application.History;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.Repository;
import org.springframework.transaction.annotation.Transactional;

/** Reads the view app.sign_in_list. Extends Repository, not JpaRepository, so there is no save. */
@Transactional(readOnly = true)
interface SignInListView
        extends Repository<SignInListRow, SignInListRow.Key>,
                JpaSpecificationExecutor<SignInListRow> {

    static Specification<SignInListRow> matching(History.SignInFilter filter) {
        return Specification.allOf(
                Conditions.ofPerson(filter.personId()), Conditions.in(filter.days(), "signedInAt"));
    }
}
