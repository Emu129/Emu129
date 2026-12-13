package fr.emu129.protocol.codec;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Trajets du client : une suite de segments de 3 caractères, une direction (a à h) puis la cellule
 * d'arrivée du segment sur 2 caractères de l'alphabet du client.
 */
public final class PathCodec {

    public static final int SEGMENT_LENGTH = 3;
    private static final int DIRECTIONS = 8;

    private PathCodec() {
    }

    /** Un segment : aller dans une direction (0 à 7) jusqu'à une cellule. */
    public record Segment(int direction, int cellId) {
    }

    public static Optional<List<Segment>> decode(String path) {
        if (path.isEmpty() || path.length() % SEGMENT_LENGTH != 0) {
            return Optional.empty();
        }
        List<Segment> segments = new ArrayList<>(path.length() / SEGMENT_LENGTH);
        for (int i = 0; i < path.length(); i += SEGMENT_LENGTH) {
            int direction = Hash64Alphabet.CHARACTERS.indexOf(path.charAt(i));
            int high = Hash64Alphabet.CHARACTERS.indexOf(path.charAt(i + 1));
            int low = Hash64Alphabet.CHARACTERS.indexOf(path.charAt(i + 2));
            if (direction < 0 || direction >= DIRECTIONS || high < 0 || low < 0) {
                return Optional.empty();
            }
            segments.add(new Segment(direction, high * Hash64Alphabet.SIZE + low));
        }
        return Optional.of(segments);
    }

    public static String encode(List<Segment> segments) {
        StringBuilder path = new StringBuilder(segments.size() * SEGMENT_LENGTH);
        segments.forEach(segment -> path.append(Hash64Alphabet.charAt(segment.direction()))
                .append(encodeCell(segment.cellId())));
        return path.toString();
    }

    public static String encodeCell(int cellId) {
        return "" + Hash64Alphabet.charAt(cellId / Hash64Alphabet.SIZE) + Hash64Alphabet.charAt(cellId % Hash64Alphabet.SIZE);
    }
}
