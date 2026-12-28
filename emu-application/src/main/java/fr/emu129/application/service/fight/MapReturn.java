package fr.emu129.application.service.fight;

import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.MapNotification;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.character.Progressions;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.vitality.Lives;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.fight.Combatant;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.world.MapPosition;

/** Le retour d'un combattant sur la carte, avec la vie qui lui reste. */
final class MapReturn {

    private final PresenceRegistry presence;
    private final Progressions progressions;
    private final Inventories inventories;
    private final Lives lives;

    MapReturn(PresenceRegistry presence, Progressions progressions, Inventories inventories, Lives lives) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.progressions = Objects.requireNonNull(progressions, "progressions");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.lives = Objects.requireNonNull(lives, "lives");
    }

    void rejoinMap(OnlinePlayer player, Fighter fighter, Optional<MapPosition> sentTo, boolean keepsLife) {
        if (keepsLife) {
            keepLife(player.character().id(), fighter);
        }
        OnlinePlayer current = presence.find(player.character().id()).orElse(player).inFight(false);
        OnlinePlayer back = sentTo.map(position -> current.standingAt(position, current.orientation())).orElse(current);
        presence.place(back);
        MapPosition position = back.character().position();
        GameNotification appeared = new MapNotification.PlayerAppeared(back.toActor());
        presence.playersOn(position.mapId()).stream()
                .filter(other -> !other.character().id().equals(back.character().id()))
                .forEach(other -> other.connection().notify(appeared));
    }

    /**
     * La vie du combat devient celle du personnage ; la régénération repart de la fin du combat. S'il a gagné un
     * niveau depuis le début du combat, il garde la vie que ce niveau lui a rendue.
     */
    void keepLife(CharacterId id, Fighter fighter) {
        progressions.find(id).filter(character -> !hasLevelledUp(character, fighter)).ifPresent(character -> {
            int roleplayMaxLife = inventories.sheetOf(character, inventories.of(id)).characteristics().maxLife();
            lives.setLifeLost(id, Math.max(0, roleplayMaxLife - Math.max(1, fighter.life())));
        });
    }

    private static boolean hasLevelledUp(PlayerCharacter character, Fighter fighter) {
        return fighter.combatant() instanceof Combatant.Player player
                && character.level().value() > player.character().level().value();
    }
}
