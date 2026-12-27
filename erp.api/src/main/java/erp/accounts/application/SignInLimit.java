package erp.accounts.application;

import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.function.LongSupplier;
import org.springframework.stereotype.Component;

/**
 * Counts failed sign-ins from one address. The pause after five wrong passwords protects one
 * account, and this protects against trying one password on many accounts. Kept in memory, so an
 * attempt costs the database nothing.
 */
@Component
class SignInLimit {

    static final int FAILURES = 20;
    static final Duration WINDOW = Duration.ofMinutes(15);

    /**
     * Times of the last failures of each address, from the oldest one, never more than the limit.
     */
    private final Map<InetAddress, ArrayDeque<Long>> failures = new HashMap<>();

    private final LongSupplier nanoTime;

    SignInLimit() {
        this(System::nanoTime);
    }

    /** With a time that a test can move. */
    SignInLimit(LongSupplier nanoTime) {
        this.nanoTime = nanoTime;
    }

    /**
     * Only asks. Attempts sent at once may all pass here before the first of them fails, so a few
     * more than the limit are possible.
     */
    synchronized boolean isReached(InetAddress client) {
        forgetOld();
        var own = failures.get(counted(client));
        return own != null && own.size() >= FAILURES;
    }

    synchronized void failed(InetAddress client) {
        forgetOld();
        var own = failures.computeIfAbsent(counted(client), _ -> new ArrayDeque<>());
        if (own.size() >= FAILURES) {
            own.removeFirst();
        }
        own.addLast(nanoTime.getAsLong());
    }

    /** Also whole addresses, so the memory holds only those of the last minutes. */
    private void forgetOld() {
        var now = nanoTime.getAsLong();
        failures.values()
                .removeIf(times -> {
                    while (!times.isEmpty() && now - times.getFirst() >= WINDOW.toNanos()) {
                        times.removeFirst();
                    }
                    return times.isEmpty();
                });
    }

    /** One computer usually has a whole /64 network of IPv6 addresses, so they count together. */
    private static InetAddress counted(InetAddress client) {
        if (!(client instanceof Inet6Address)) {
            return client;
        }
        var network = Arrays.copyOf(Arrays.copyOf(client.getAddress(), 8), 16);
        try {
            return InetAddress.getByAddress(network);
        } catch (UnknownHostException e) {
            throw new IllegalStateException(e);
        }
    }
}
