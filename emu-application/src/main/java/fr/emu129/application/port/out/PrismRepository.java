package fr.emu129.application.port.out;

import java.time.Instant;
import java.util.List;

import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.conquest.Prism;
import fr.emu129.domain.conquest.PrismId;

/** Les prismes posés, dans la sauvegarde. Une zone en a un au plus. */
public interface PrismRepository {

    List<Prism> findAll();

    Prism add(int subAreaId, Alignment alignment, MapPosition position, Instant placedAt);

    /** Enregistre son camp, son honneur et le jour où il l'a pris. */
    void update(Prism prism);

    void remove(PrismId id);
}
