package erp.audit.domain;

public enum ChangeAction {
    CREATED("created"),
    CHANGED("changed"),
    DELETED("deleted");

    private final String code;

    ChangeAction(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }
}
