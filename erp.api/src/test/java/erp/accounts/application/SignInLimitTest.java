package erp.accounts.application;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.InetAddress;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class SignInLimitTest {

    private final AtomicLong now = new AtomicLong(-5);
    private final SignInLimit limit = new SignInLimit(now::get);

    @ParameterizedTest
    @CsvSource({
        "10.0.0.7, ::ffff:10.0.0.7, true",
        "2001:db8:1:2::1, 2001:db8:1:2:ffff::9, true",
        "2001:db8:1:2::1, 2001:db8:1:3::1, false",
        "10.0.0.7, 10.0.0.8, false"
    })
    void addressesOfOneComputerCountTogether(String first, String second, boolean together) {
        for (var i = 0; i < SignInLimit.FAILURES; i++) {
            assertThat(limit.isReached(InetAddress.ofLiteral(first))).isFalse();
            limit.failed(InetAddress.ofLiteral(first));
        }

        assertThat(limit.isReached(InetAddress.ofLiteral(first))).isTrue();
        assertThat(limit.isReached(InetAddress.ofLiteral(second))).isEqualTo(together);
    }

    @Test
    void theWindowMovesWithEveryFailure() {
        var client = InetAddress.getLoopbackAddress();
        limit.failed(client);
        wait(Duration.ofMinutes(5));
        for (var i = 1; i < SignInLimit.FAILURES; i++) {
            limit.failed(client);
        }

        wait(Duration.ofMinutes(10).minusNanos(1));
        assertThat(limit.isReached(client)).isTrue();
        wait(Duration.ofNanos(1));
        // Only the first failure is old enough.
        assertThat(limit.isReached(client)).isFalse();
        limit.failed(client);
        assertThat(limit.isReached(client)).isTrue();
    }

    private void wait(Duration time) {
        now.addAndGet(time.toNanos());
    }
}
