package erp.accounts.adapter.web;

import jakarta.servlet.http.HttpServletRequest;
import java.net.InetAddress;
import java.util.Arrays;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.web.util.matcher.IpAddressMatcher;
import org.springframework.stereotype.Component;

/**
 * Where a browser connected from. Browsers talk only to the front end, which says it in a header.
 * Anybody else could say anything there, so the header counts only from the trusted networks.
 */
@Component
class ClientAddress {

    private static final String HEADER = "X-Forwarded-For";

    private final List<IpAddressMatcher> trusted;

    ClientAddress(@Value("${erp.trusted-proxies}") String networks) {
        this.trusted =
                Arrays.stream(networks.split(","))
                        .map(String::strip)
                        .filter(network -> !network.isEmpty())
                        .map(ClientAddress::parse)
                        .toList();
    }

    InetAddress of(HttpServletRequest request) {
        var connection = request.getRemoteAddr();
        var header = request.getHeaders(HEADER);
        if (trusted.stream().anyMatch(network -> network.matches(connection))) {
            String last = null;
            while (header.hasMoreElements()) {
                last = header.nextElement();
            }
            if (last != null) {
                // The front end adds its part at the end. The rest was written by the browser.
                var parts = last.split(",", -1);
                try {
                    return InetAddress.ofLiteral(parts[parts.length - 1].strip());
                } catch (IllegalArgumentException _) {
                    return InetAddress.ofLiteral(connection);
                }
            }
        }
        return InetAddress.ofLiteral(connection);
    }

    private static IpAddressMatcher parse(String network) {
        try {
            if (network.contains("/")) {
                return new IpAddressMatcher(network);
            }
        } catch (IllegalArgumentException _) {
            // Refused below, like an address without a mask.
        }
        throw new IllegalStateException(
                "ERP_TRUSTED_PROXIES is not a list of networks like 10.0.0.0/24, separated by commas.");
    }
}
