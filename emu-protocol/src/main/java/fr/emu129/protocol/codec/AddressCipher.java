package fr.emu129.protocol.codec;

/**
 * Codage de l'adresse du serveur de jeu dans le paquet AXK :
 * 8 caractères pour l'IPv4 (deux par octet), 3 pour le port (alphabet du client).
 */
public final class AddressCipher {

    private static final int ZERO = '0';
    private static final int IPV4_PARTS = 4;

    private AddressCipher() {
    }

    public static String encryptIp(String ipv4) {
        String[] parts = ipv4.split("\\.");
        if (parts.length != IPV4_PARTS) {
            throw new IllegalArgumentException("IPv4 address expected: " + ipv4);
        }
        StringBuilder encrypted = new StringBuilder(2 * IPV4_PARTS);
        for (String part : parts) {
            int octet = Integer.parseInt(part);
            if (octet < 0 || octet > 255) {
                throw new IllegalArgumentException("IPv4 address expected: " + ipv4);
            }
            encrypted.append((char) ((octet >> 4) + ZERO)).append((char) ((octet & 15) + ZERO));
        }
        return encrypted.toString();
    }

    public static String decryptIp(String encrypted) {
        StringBuilder ip = new StringBuilder();
        for (int i = 0; i < 2 * IPV4_PARTS; i += 2) {
            if (i > 0) {
                ip.append('.');
            }
            ip.append(((encrypted.charAt(i) - ZERO) << 4) | (encrypted.charAt(i + 1) - ZERO));
        }
        return ip.toString();
    }

    public static String encryptPort(int port) {
        if (port < 0 || port > 0xFFFF) {
            throw new IllegalArgumentException("Invalid port: " + port);
        }
        return new String(new char[] {
            Hash64Alphabet.charAt((port >> 12) & 63),
            Hash64Alphabet.charAt((port >> 6) & 63),
            Hash64Alphabet.charAt(port & 63)});
    }

    public static int decryptPort(String encrypted) {
        return (Hash64Alphabet.indexOf(encrypted.charAt(0)) << 12)
                | (Hash64Alphabet.indexOf(encrypted.charAt(1)) << 6)
                | Hash64Alphabet.indexOf(encrypted.charAt(2));
    }
}
