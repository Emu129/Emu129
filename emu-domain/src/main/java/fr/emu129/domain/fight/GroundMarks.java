package fr.emu129.domain.fight;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Les pièges et les glyphes au sol d'un combat. */
final class GroundMarks {

    private final List<Mark> marks = new ArrayList<>();
    private final List<Mark> expired = new ArrayList<>();

    List<Mark> all() {
        return List.copyOf(marks);
    }

    void add(Mark mark) {
        marks.add(Objects.requireNonNull(mark, "mark"));
    }

    void remove(Mark mark) {
        marks.remove(mark);
    }

    Optional<Mark> trapAt(int cellId) {
        return marks.stream().filter(mark -> mark.trap() && mark.cells().contains(cellId)).findFirst();
    }

    List<Mark> glyphsAt(int cellId) {
        return marks.stream().filter(mark -> !mark.trap() && mark.cells().contains(cellId)).toList();
    }

    /** Les marques arrivées au bout depuis le dernier appel. */
    List<Mark> takeExpired() {
        List<Mark> taken = List.copyOf(expired);
        expired.clear();
        return taken;
    }

    /** Fin du tour de ce combattant : ses marques perdent un tour, celles qui arrivent à 0 s'en vont. */
    void elapseOf(long casterId) {
        List<Mark> kept = new ArrayList<>();
        for (Mark mark : marks) {
            Mark next = mark.casterId() == casterId ? mark.elapsed() : mark;
            if (next.expired()) {
                expired.add(mark);
            } else {
                kept.add(next);
            }
        }
        marks.clear();
        marks.addAll(kept);
    }
}
