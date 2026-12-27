package erp.accounts.adapter.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.net.InetAddress;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockHttpServletRequest;

class ClientAddressTest {

    private static final String NETWORKS = "127.0.0.0/8, ::1/128";

    @ParameterizedTest
    @CsvSource({
        // What a browser wrote before the last address does not matter.
        "127.0.0.1, '10.0.0.1, 198.51.100.1', 198.51.100.1",
        "::1, 2001:db8::1, 2001:db8::1",
        "127.0.0.1, , 127.0.0.1",
        "127.0.0.1, nonsense, 127.0.0.1",
        "127.0.0.1, '198.51.100.1,', 127.0.0.1",
        // A stranger cannot pretend to be somebody else.
        "203.0.113.5, 198.51.100.1, 203.0.113.5"
    })
    void onlyTheFrontEndSaysWhereTheBrowserIs(String connection, String header, String client) {
        assertThat(new ClientAddress(NETWORKS).of(request(connection, header)))
                .isEqualTo(InetAddress.ofLiteral(client));
    }

    @Test
    void theLastHeaderCounts() {
        var request = request("127.0.0.1", "10.0.0.1");
        request.addHeader("X-Forwarded-For", "198.51.100.1");

        assertThat(new ClientAddress(NETWORKS).of(request))
                .isEqualTo(InetAddress.ofLiteral("198.51.100.1"));
    }

    @Test
    void withoutTrustedNetworksTheHeaderIsIgnored() {
        assertThat(new ClientAddress("").of(request("127.0.0.1", "198.51.100.1")))
                .isEqualTo(InetAddress.ofLiteral("127.0.0.1"));
    }

    @ParameterizedTest
    @ValueSource(
            strings = {"front", "front/24", "10.0.0.1", "10.0.0.0/33", "10.0.0.0/24;10.0.1.0/24"})
    void wrongNetworksStopTheStart(String networks) {
        assertThatThrownBy(() -> new ClientAddress(networks))
                .hasMessageStartingWith("ERP_TRUSTED_PROXIES is not a list of networks");
    }

    private static MockHttpServletRequest request(String connection, String header) {
        var request = new MockHttpServletRequest();
        request.setRemoteAddr(connection);
        if (header != null) {
            request.addHeader("X-Forwarded-For", header);
        }
        return request;
    }
}
