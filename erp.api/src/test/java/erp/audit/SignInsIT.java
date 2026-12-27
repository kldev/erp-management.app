package erp.audit;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class SignInsIT extends HistorySupport {

    private static final String SIGN_INS = "/api/audit/sign-ins";

    private UUID olga;

    @BeforeEach
    void olga() {
        olga = addAccount("olga@example.com", "warehouse");
    }

    @Test
    void showsTheSessionWithoutItsKey() throws Exception {
        signIn("olga@example.com");

        var list = SIGN_INS + "?personId=" + olga;
        var item = read(list).at("/items/0");

        assertThat(call(key, "GET", list).body())
                .isEqualTo(
                        ("{\"items\":[{\"personId\":\"%s\",\"personName\":\"olga\",\"signedInAt\":\"%s\","
                                        + "\"lastUsedAt\":\"%s\",\"endedAt\":null,\"state\":\"active\"}],\"hasMore\":false}")
                                .formatted(
                                        olga,
                                        item.get("signedInAt").asString(),
                                        item.get("lastUsedAt").asString()));
    }

    @Test
    void signingOutEndsASession() throws Exception {
        call(signIn("olga@example.com"), "POST", "/api/auth/sign-out");

        var item = read(SIGN_INS + "?personId=" + olga).at("/items/0");

        assertThat(item.get("state").asString()).isEqualTo("ended");
        assertThat(item.get("endedAt").isNull()).isFalse();
    }

    @Test
    void aFailedSignInIsNotThere() throws Exception {
        trySignIn("olga@example.com", "wrong password");

        assertThat(items(SIGN_INS + "?personId=" + olga)).isEmpty();
    }

    /**
     * The limits are in the view of sign-ins and in the check of a request, and have to be equal.
     * All in one transaction, where the time stands still, so also the exact limits are compared.
     */
    @ParameterizedTest
    @CsvSource({
        "0 minutes, 0 minutes, false, active",
        "1 hour, 29 minutes 59.999 seconds, false, active",
        "1 hour, 30 minutes, false, expired",
        "7 hours 59 minutes 59.999 seconds, 1 minute, false, active",
        "8 hours, 1 minute, false, expired",
        "1 hour, 1 minute, true, ended",
        "9 hours, 2 hours, true, ended"
    })
    void aSessionIsActiveWhenTheNextRequestIsAccepted(
            String age, String unused, boolean ended, String state) {
        ADMIN.sql(
                        """
                        do $$
                        declare
                            key bytea := sha256('x');
                            shown text;
                            account uuid;
                            roles text[];
                            must_change boolean;
                        begin
                            insert into app.sessions (key_hash, account_id, created_at, last_used_at, ended_at)
                            values (key, '%1$s', now() - interval '%2$s', now() - interval '%3$s', %4$s);
                            select state into strict shown from app.sign_in_list where person_id = '%1$s';
                            call app.session_check(key, account, roles, must_change);
                            assert shown = '%5$s', 'shown as ' || shown;
                            assert (shown = 'active') = (account is not null), 'accepted: ' || (account is not null);
                        end $$
                        """
                                .formatted(olga, age, unused, ended ? "now()" : "null", state))
                .update();
    }

    @Test
    void filtersByPersonAndDaysInPolandAlsoForTheCount() throws Exception {
        addSession(olga, "2026-07-10 23:30");
        addSession(olga, "2026-07-11 00:30");
        addSession(adam, "2026-07-10 12:00");

        assertFound("", "2026-07-10T22:30:00Z", "2026-07-10T21:30:00Z");
        assertFound("&from=2026-07-10&to=2026-07-10", "2026-07-10T21:30:00Z");
        assertFound("&from=2026-07-11", "2026-07-10T22:30:00Z");
        assertFound("&to=2026-07-10", "2026-07-10T21:30:00Z");
        assertFound("&from=2026-07-12");
        assertThat(total(SIGN_INS + "/count?to=2026-07-10")).isEqualTo(2);
    }

    @Test
    void listsInParts() throws Exception {
        addSession(olga, "2026-07-10 10:00");
        addSession(olga, "2026-07-10 11:00");
        var list = SIGN_INS + "?personId=" + olga + "&size=1";

        assertThat(read(list).get("hasMore").asBoolean()).isTrue();
        assertThat(read(list + "&page=1").get("hasMore").asBoolean()).isFalse();
    }

    @Test
    void refusesWrongFilters() throws Exception {
        for (var path : List.of(SIGN_INS, SIGN_INS + "/count")) {
            assertInvalid(
                    call(key, "GET", path + "?personId=x"), "personId general.invalid_format");
            assertInvalid(
                    call(key, "GET", path + "?from=1999-12-31&to=2100-01-01"),
                    "from general.out_of_range",
                    "to general.out_of_range");
        }
        assertInvalid(
                call(key, "GET", SIGN_INS + "?page=-1&size=101"),
                "page general.out_of_range",
                "size general.out_of_range");
    }

    private void assertFound(String days, String... times) throws Exception {
        var filters = "?personId=" + olga + days;
        assertThat(items(SIGN_INS + filters))
                .extracting(item -> item.get("signedInAt").asString())
                .containsExactly(times);
        assertThat(total(SIGN_INS + "/count" + filters)).isEqualTo(times.length);
    }

    private static void addSession(UUID account, String timeInPoland) {
        ADMIN.sql(
                        "insert into app.sessions (key_hash, account_id, created_at)"
                                + " values (sha256(?::bytea), ?, ?::timestamp at time zone 'Europe/Warsaw')")
                .params(UUID.randomUUID().toString(), account, timeInPoland)
                .update();
    }
}
