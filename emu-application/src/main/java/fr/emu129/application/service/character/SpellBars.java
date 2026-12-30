package fr.emu129.application.service.character;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.out.CharacterNotification;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.Spellbook;

/** La barre de sorts des joueurs, vue des modules de gameplay. */
public final class SpellBars {

    private final PresenceRegistry presence;
    private final Spellbooks spellbooks;

    public SpellBars(PresenceRegistry presence, Spellbooks spellbooks) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.spellbooks = Objects.requireNonNull(spellbooks, "spellbooks");
    }

    public Spellbook of(CharacterId characterId) {
        return spellbooks.load(characterId);
    }

    /**
     * Range ces sorts, et eux seuls, dans la barre du joueur, et lui montre le résultat.
     *
     * @return faux, sans rien changer, s'il est en combat, incarné ou hors du jeu
     */
    public boolean arrange(CharacterId characterId, Map<Integer, Integer> spellsByCell) {
        Optional<OnlinePlayer> player = presence.find(characterId)
                .filter(online -> !online.fighting() && !spellbooks.isIncarnated(characterId));
        player.ifPresent(online -> online.connection().notify(new CharacterNotification.SpellsChanged(
                spellbooks.save(characterId, spellbooks.load(characterId).withBar(spellsByCell)))));
        return player.isPresent();
    }

    /** Rend au joueur les sorts qu'il a d'ordinaire, quand il cesse de jouer le rôle d'un autre. */
    public void restore(CharacterId characterId) {
        presence.find(characterId).ifPresent(online -> online.connection().notify(new CharacterNotification.SpellsChanged(
                spellbooks.shown(characterId, spellbooks.load(characterId)))));
    }
}
