package erp.audit.domain;

import java.util.Arrays;

public enum SessionState {
    /** The next request will be accepted. */
    ACTIVE("active"),
    /** By signing out, blocking the account or changing the password. */
    ENDED("ended"),
    /** Nobody ended it, but it was not used for too long or began too long ago. */
    EXPIRED("expired");

    private final String code;

    SessionState(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }

    public static SessionState of(String code) {
        return Arrays.stream(values())
                .filter(state -> state.code.equals(code))
                .findFirst()
                .orElseThrow();
    }
}
