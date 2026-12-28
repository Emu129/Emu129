package fr.emu129.application.service.character;

import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.out.CharacterNotification;
import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.MapNotification;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.Energy;
import fr.emu129.domain.character.PlayerCharacter;

/** Énergie des personnages, en jeu ou non. */
public final class Energies {

    private final CharacterRepository characters;
    private final PresenceRegistry presence;

    public Energies(CharacterRepository characters, PresenceRegistry presence) {
        this.characters = Objects.requireNonNull(characters, "characters");
        this.presence = Objects.requireNonNull(presence, "presence");
    }

    /** Celle d'un personnage inconnu est pleine : il n'a jamais rien perdu. */
    public Energy of(CharacterId id) {
        return find(id).map(PlayerCharacter::energy).orElse(Energy.FULL);
    }

    public Optional<PlayerCharacter> find(CharacterId id) {
        return presence.find(id).map(OnlinePlayer::character).or(() -> characters.findById(id));
    }

    /**
     * Enregistre l'énergie. S'il meurt, devient fantôme ou revient à la vie sous les yeux des autres, tous le voient
     * changer ; pendant un combat, il ne changera d'allure qu'en revenant sur la carte.
     */
    public void change(CharacterId id, Energy energy) {
        characters.updateEnergy(id, energy);
        presence.find(id).ifPresent(player -> {
            boolean changedState = player.character().energy().state() != energy.state();
            OnlinePlayer updated = player.withCharacter(player.character().withEnergy(energy));
            presence.place(updated);
            if (changedState && !updated.fighting()) {
                updated.connection().notify(new CharacterNotification.LifeStateChanged(energy.state()));
                GameNotification redrawn = new MapNotification.AppearanceChanged(updated.toActor());
                presence.playersOn(updated.mapId()).forEach(other -> other.connection().notify(redrawn));
            }
        });
    }

    /** @return les points vraiment regagnés */
    public int restore(CharacterId id, int points) {
        Energy before = of(id);
        Energy after = before.plus(points);
        if (!after.equals(before)) {
            change(id, after);
        }
        return after.points() - before.points();
    }
}
