package fr.emu129.application.service.conquest;

import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

import fr.emu129.application.port.in.game.TeleportUseCase;
import fr.emu129.application.port.out.AllegianceNotification;
import fr.emu129.application.port.out.ConquestEvent.VillageNews;
import fr.emu129.application.port.out.ConquestEvent;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.conquest.Village;

/**
 * Ce que les deux camps apprennent de l'attaque d'un village, et ce qui arrive aux vaincus : ceux qui s'y trouvent encore
 * sont mis à la porte, à la fin de leur combat s'ils en ont un.
 */
final class VillageAlarms {

    private final PresenceRegistry presence;
    private final MapRepository maps;
    private final Dominion dominion;
    private final TeleportUseCase teleport;
    /** Ceux qui seront expulsés à la fin de leur combat. */
    private final Set<CharacterId> condemned = ConcurrentHashMap.newKeySet();

    VillageAlarms(PresenceRegistry presence, MapRepository maps, Dominion dominion, TeleportUseCase teleport) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.maps = Objects.requireNonNull(maps, "maps");
        this.dominion = Objects.requireNonNull(dominion, "dominion");
        this.teleport = Objects.requireNonNull(teleport, "teleport");
    }

    /** Ses gardiens sont vaincus par quelqu'un de ce camp : la porte est ouverte. */
    void doorOpened(Village village, Alignment attackers) {
        tell(village, dominion.ownerOf(village.subAreaId()), VillageNews.UNDER_ATTACK);
        tellAttackers(village, attackers, VillageNews.ALLIES_ATTACKING);
    }

    /** La salle de son cœur est ouverte. */
    void heartOpened(Village village, Alignment attackers) {
        tell(village, dominion.ownerOf(village.subAreaId()), VillageNews.HEART_EXPOSED);
        tellAttackers(village, attackers, VillageNews.HEART_WITHIN_REACH);
    }

    void heartClosed(Village village) {
        tell(village, dominion.ownerOf(village.subAreaId()), VillageNews.HEART_CLOSED);
    }

    private void tellAttackers(Village village, Alignment attackers, VillageNews news) {
        if (attackers != dominion.ownerOf(village.subAreaId())) {
            tell(village, attackers, news);
        }
    }

    private void tell(Village village, Alignment side, VillageNews news) {
        if (!side.isCity()) {
            return;
        }
        ConquestEvent event = new ConquestEvent.VillageStruggle(news,
                dominion.territories().areaOf(village.subAreaId()));
        presence.all().stream().filter(player -> sideOf(player) == side)
                .forEach(player -> player.connection().notify(new AllegianceNotification.ConquestChanged(event)));
    }

    /** Le village est pris : ceux de l'autre cité n'ont plus rien à y faire. */
    void captured(Village village) {
        presence.all().stream().filter(isIntruderIn(village)).forEach(player -> {
            if (player.fighting()) {
                condemned.add(player.character().id());
                tellExpulsion(player, true);
            } else {
                expel(player, village);
            }
        });
    }

    /** Un combat s'achève : c'est le moment de partir pour qui était condamné, s'il est toujours là. */
    void fightEnded(CharacterId characterId) {
        if (!condemned.remove(characterId)) {
            return;
        }
        presence.find(characterId).ifPresent(player -> dominion.territories().villages().stream()
                .filter(village -> isIntruderIn(village).test(player)).findFirst()
                .ifPresent(village -> expel(player, village)));
    }

    void leaveGame(CharacterId characterId) {
        condemned.remove(characterId);
    }

    private void expel(OnlinePlayer player, Village village) {
        Optional<MapPosition> doorstep = village.doors().stream().findFirst();
        doorstep.ifPresent(outside -> {
            teleport.teleport(player.character().id(), outside.mapId(), OptionalInt.of(outside.cellId()));
            tellExpulsion(player, false);
        });
    }

    private static void tellExpulsion(OnlinePlayer player, boolean afterFight) {
        player.connection().notify(new AllegianceNotification.ConquestChanged(
                new ConquestEvent.ExpelledFromVillage(afterFight)));
    }

    private Predicate<OnlinePlayer> isIntruderIn(Village village) {
        Alignment owner = dominion.ownerOf(village.subAreaId());
        return player -> owner.isCity() && sideOf(player).isCity() && sideOf(player) != owner && isIn(village, player);
    }

    private boolean isIn(Village village, OnlinePlayer player) {
        return village.doors().stream().noneMatch(outside -> outside.mapId() == player.mapId()) && maps.findById(player.mapId())
                .flatMap(map -> dominion.territories().territoryOf(map.coordinates().subAreaId()))
                .filter(territory -> territory == village.subAreaId()).isPresent();
    }

    private static Alignment sideOf(OnlinePlayer player) {
        return player.character().allegiance().alignment();
    }
}
