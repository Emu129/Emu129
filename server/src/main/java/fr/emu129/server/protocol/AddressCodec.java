package fr.emu129.server.protocol;

/**
 * Codage de l'adresse du serveur de jeu dans le paquet AXK :
 * 8 caractères pour l'IP (deux par octet), 3 caractères pour le port (base 64 du client).
 */
public final class AddressCodec {

    private AddressCodec() {
    }

    public static String encodeIp(String ipv4) {
        String[] parts = ipv4.split("\\.");
        if (parts.length != 4) {
            throw new IllegalArgumentException("IPv4 attendue : " + ipv4);
        }
        StringBuilder sb = new StringBuilder(8);
        for (String part : parts) {
            int octet = Integer.parseInt(part);
            sb.append((char) ((octet >> 4) + 48)).append((char) ((octet & 15) + 48));
        }
        return sb.toString();
    }

    public static String encodePort(int port) {
        return "" + Hash64.charAt((port >> 12) & 63) + Hash64.charAt((port >> 6) & 63) + Hash64.charAt(port & 63);
    }

    public static String decodeIp(String encoded) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 8; i += 2) {
            if (i > 0) {
                sb.append('.');
            }
            sb.append(((encoded.charAt(i) - 48) << 4) | (encoded.charAt(i + 1) - 48));
        }
        return sb.toString();
    }

    public static int decodePort(String encoded) {
        return (Hash64.indexOf(encoded.charAt(0)) << 12) | (Hash64.indexOf(encoded.charAt(1)) << 6)
                | Hash64.indexOf(encoded.charAt(2));
    }
}
