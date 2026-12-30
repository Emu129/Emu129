package fr.emu129.application.service.fight;

import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.out.CharacterNotification;
import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.character.SavePoints;
import fr.emu129.application.service.vitality.Energies;
import fr.emu129.application.service.world.Dungeons;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.Energy;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.world.MapPosition;

/**
 * Ce que coûte une défaite : de l'énergie, puis le retour au point de sauvegarde. Le personnage qui n'a plus
 * d'énergie meurt, et sa tombe reste où il est tombé, sauf dans un donjon où les tombes sont interdites.
 */
public final class Defeats {

    private final Energies energies;
    private final SavePoints savePoints;
    private final CharacterRepository characters;
    private final PresenceRegistry presence;
    private final Optional<Dungeons> dungeons;

    /** @param dungeons vide sans donjons */
    public Defeats(Energies energies, SavePoints savePoints, CharacterRepository characters,
                   PresenceRegistry presence, Optional<Dungeons> dungeons) {
        this.energies = Objects.requireNonNull(energies, "energies");
        this.savePoints = Objects.requireNonNull(savePoints, "savePoints");
        this.characters = Objects.requireNonNull(characters, "characters");
        this.presence = Objects.requireNonNull(presence, "presence");
        this.dungeons = Objects.requireNonNull(dungeons, "dungeons");
    }

    /** Retour au point de sauvegarde, sans rien perdre. */
    public MapPosition sendBack(CharacterId id) {
        return savePoints.sendBack(id);
    }

    /** @return où se trouve maintenant le personnage, même hors ligne */
    public MapPosition suffer(CharacterId id) {
        return suffer(id, 0);
    }

    /**
     * Un bot ne perd pas d'énergie : personne ne le ressusciterait.
     *
     * @param extraEnergy énergie perdue en plus de l'ordinaire
     * @return où se trouve maintenant le personnage, même hors ligne
     */
    public MapPosition suffer(CharacterId id, int extraEnergy) {
        Optional<PlayerCharacter> loser = energies.find(id);
        if (loser.isEmpty() || id.isBot()) {
            return savePoints.sendBack(id);
        }
        Energy before = loser.get().energy();
        Energy after = before.afterDefeat(loser.get().level(), extraEnergy);
        energies.change(id, after);
        tell(id, new CharacterNotification.EnergyLost(before.points() - after.points()));
        if (after.isLow()) {
            tell(id, new CharacterNotification.EnergyLow(after.points()));
        }
        MapPosition fallen = loser.get().position();
        if (after.isAlive()) {
            return savePoints.sendBack(id);
        }
        if (dungeons.filter(all -> all.isRoom(fallen.mapId())).isPresent()) {
            tell(id, new CharacterNotification.TombForbidden());
            return savePoints.sendBack(id);
        }
        characters.updatePosition(id, fallen);
        return fallen;
    }

    private void tell(CharacterId id, GameNotification notification) {
        presence.find(id).ifPresent(player -> player.connection().notify(notification));
    }
}
