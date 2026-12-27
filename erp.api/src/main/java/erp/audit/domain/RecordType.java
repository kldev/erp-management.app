package erp.audit.domain;

import erp.shared.domain.Checks;
import erp.shared.domain.GeneralErrors;
import java.util.Arrays;
import java.util.Optional;

/** What the history follows. */
public enum RecordType {
    ACCOUNT("account"),
    /** One role given to an account or taken away from it. */
    ACCOUNT_ROLE("account_role"),
    CATEGORY("category"),
    PRODUCT("product"),
    CUSTOMER("customer"),
    SUPPLIER("supplier"),
    ORDER("order"),
    INVOICE("invoice"),
    EXPORT_EVIDENCE("export_evidence"),
    PURCHASE("purchase");

    private final String code;

    RecordType(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }

    /** Empty for an unknown code, and then its error is already added. */
    static Optional<RecordType> check(Checks checks, String field, String code) {
        var type = Arrays.stream(values()).filter(known -> known.code.equals(code)).findFirst();
        if (type.isEmpty()) {
            checks.add(field, GeneralErrors.INVALID_FORMAT);
        }
        return type;
    }
}
