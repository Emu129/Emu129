package fr.emu129.network.transport;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.net.InetAddress;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class TrustedRelaysTest {

    @ParameterizedTest
    @CsvSource({
            "10.0.1.0/24, 10.0.1.18, true",
            "10.0.1.0/24, 10.0.2.18, false",
            "10.0.1.0/24, 11.0.1.18, false",
            "172.16.0.0/12, 172.31.255.255, true",
            "172.16.0.0/12, 172.32.0.0, false",
            "172.16.0.0/12, 172.128.0.0, false",
            "10.0.1.4, 10.0.1.4, true",
            "10.0.1.4, 10.0.1.5, false",
            "0.0.0.0/0, 192.0.2.1, true",
            "0.0.0.0/0, 2001:db8::1, false",
            "2001:db8::/32, 2001:db8:1::1, true",
            "2001:db8::/32, 2001:db9::1, false"})
    void aRelayIsRecognisedByItsNetwork(String network, String address, boolean trusted) {
        assertThat(TrustedRelays.of(List.of(network)).contains(InetAddress.ofLiteral(address))).isEqualTo(trusted);
    }

    @Test
    void severalNetworksCanBeTrustedAndNoneIsByDefault() {
        InetAddress address = InetAddress.ofLiteral("10.0.1.18");

        assertThat(TrustedRelays.of(List.of("192.0.2.1", " 10.0.1.0/24 ")).contains(address)).isTrue();
        assertThat(TrustedRelays.NONE.contains(address)).isFalse();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "client", "10.0.1.0/33", "10.0.1.0/-1", "10.0.1.0/", "10.0.1.0/24/8", "10.0.1.0/x"})
    void aMalformedNetworkStopsTheServerAtStartup(String network) {
        assertThatThrownBy(() -> TrustedRelays.of(List.of(network))).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Invalid relay network: " + network);
    }
}
