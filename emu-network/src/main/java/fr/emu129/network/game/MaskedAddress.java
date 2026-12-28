package fr.emu129.network.game;

/** Adresse IP telle que l'officiel la montre : tout est masqué sauf la fin, « ***.***.***.214 ». */
final class MaskedAddress {

    private static final String IPV4_MASK = "***.***.***.";
    private static final String IPV6_MASK = "***:";

    private MaskedAddress() {
    }

    /** @param remoteAddress adresse et port, « 192.0.2.214:52344 » ; en IPv6 aussi, sans crochets */
    static String of(String remoteAddress) {
        int port = remoteAddress.lastIndexOf(':');
        String host = port > 0 ? remoteAddress.substring(0, port) : remoteAddress;
        int ipv6End = host.lastIndexOf(':');
        return ipv6End >= 0
                ? IPV6_MASK + host.substring(ipv6End + 1)
                : IPV4_MASK + host.substring(host.lastIndexOf('.') + 1);
    }
}
