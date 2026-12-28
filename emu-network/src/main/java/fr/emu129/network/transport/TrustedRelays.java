package fr.emu129.network.transport;

import java.net.InetAddress;
import java.util.Arrays;
import java.util.List;

/**
 * Réseaux de nos propres relais (client web) : eux seuls peuvent dire au nom de quel joueur ils se connectent.
 * Une même annonce venue d'ailleurs est ignorée, sinon un joueur choisirait l'adresse qu'il montre.
 */
public record TrustedRelays(List<Network> networks) {

    public static final TrustedRelays NONE = new TrustedRelays(List.of());

    public TrustedRelays {
        networks = List.copyOf(networks);
    }

    /** @param networks adresses (« 10.0.1.4 ») ou réseaux (« 10.0.1.0/24 »), jamais des noms */
    public static TrustedRelays of(List<String> networks) {
        return new TrustedRelays(networks.stream().map(Network::parse).toList());
    }

    boolean contains(InetAddress address) {
        return networks.stream().anyMatch(network -> network.contains(address));
    }

    /** @param prefixLength nombre de bits communs à toutes les adresses du réseau */
    public record Network(InetAddress address, int prefixLength) {

        static Network parse(String text) {
            String[] parts = text.trim().split("/", -1);
            try {
                InetAddress address = InetAddress.ofLiteral(parts[0]);
                int bits = address.getAddress().length * Byte.SIZE;
                int prefixLength = parts.length == 1 ? bits : Integer.parseInt(parts[1]);
                if (parts.length > 2 || prefixLength < 0 || prefixLength > bits) {
                    throw new IllegalArgumentException("Bad prefix length");
                }
                return new Network(address, prefixLength);
            } catch (IllegalArgumentException malformed) {
                throw new IllegalArgumentException("Invalid relay network: " + text, malformed);
            }
        }

        boolean contains(InetAddress other) {
            byte[] own = address.getAddress();
            byte[] tested = other.getAddress();
            if (own.length != tested.length) {
                return false;
            }
            int wholeBytes = prefixLength / Byte.SIZE;
            int remainingBits = prefixLength % Byte.SIZE;
            return Arrays.equals(own, 0, wholeBytes, tested, 0, wholeBytes)
                    && (remainingBits == 0
                    || (own[wholeBytes] ^ tested[wholeBytes]) >> (Byte.SIZE - remainingBits) == 0);
        }
    }
}
