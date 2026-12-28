package fr.emu129.application.port.out;

import java.util.List;
import java.util.Optional;

import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.prison.Prisoner;

/** Les joueurs enfermés, connectés ou non. */
public interface PrisonerRepository {

    Optional<Prisoner> find(CharacterId id);

    List<Prisoner> findHeldBy(Alignment city);

    /** Une nouvelle peine remplace la précédente. */
    void save(Prisoner prisoner);

    void release(CharacterId id);
}
