package fr.emu129.application.service.account;

import java.util.Objects;
import java.util.Optional;
import java.util.function.IntPredicate;
import java.util.function.Predicate;

import fr.emu129.application.port.in.account.VipMembershipUseCase;
import fr.emu129.application.port.in.account.VipPerksUseCase;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.rules.ServerRules;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.LifeState;
import fr.emu129.domain.world.MapPlace;

/**
 * La banque et les zaaps depuis n'importe où, pour les VIP. Ni l'un ni l'autre ne sert à se tirer d'affaire : refusés en
 * combat, mort, en donjon, en prison et pendant un échange.
 */
public final class VipPerks implements VipPerksUseCase {

    private final PresenceRegistry presence;
    private final MapRepository maps;
    private final VipMembershipUseCase memberships;
    private final IntPredicate inDungeon;
    private final Predicate<OnlinePlayer> inPrison;
    private final Predicate<CharacterId> exchanging;
    private final ServerRules.AnywherePerks offered;

    /**
     * @param inDungeon  dit si une carte est dans un donjon
     * @param inPrison   dit si un joueur est en prison
     * @param exchanging dit si un joueur a un échange, une boutique ou un coffre ouvert
     * @param offered    ce que ce serveur propose
     */
    public VipPerks(PresenceRegistry presence, MapRepository maps, VipMembershipUseCase memberships,
                    IntPredicate inDungeon, Predicate<OnlinePlayer> inPrison, Predicate<CharacterId> exchanging,
                    ServerRules.AnywherePerks offered) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.maps = Objects.requireNonNull(maps, "maps");
        this.memberships = Objects.requireNonNull(memberships, "memberships");
        this.inDungeon = Objects.requireNonNull(inDungeon, "inDungeon");
        this.inPrison = Objects.requireNonNull(inPrison, "inPrison");
        this.exchanging = Objects.requireNonNull(exchanging, "exchanging");
        this.offered = Objects.requireNonNull(offered, "offered");
    }

    @Override
    public Optional<String> refusal(CharacterId characterId, Perk perk) {
        return presence.find(characterId).map(player -> refusal(player, perk))
                .orElseGet(() -> Optional.of("Tu n'es pas en jeu."));
    }

    private Optional<String> refusal(OnlinePlayer player, Perk perk) {
        String name = switch (perk) {
            case BANK -> "la banque";
            case ZAAP -> "les zaaps";
        };
        if (!isOffered(perk)) {
            return Optional.of("Impossible d'ouvrir " + name + " à distance sur ce serveur.");
        }
        if (!memberships.membershipOf(player.character().accountId()).isActive()) {
            return Optional.of("Réservé aux abonnés VIP.");
        }
        return obstacle(player, perk).map(obstacle -> "Impossible d'ouvrir " + name + " " + obstacle + ".");
    }

    private boolean isOffered(Perk perk) {
        return switch (perk) {
            case BANK -> offered.bank();
            case ZAAP -> offered.zaap();
        };
    }

    private Optional<String> obstacle(OnlinePlayer player, Perk perk) {
        if (player.fighting()) {
            return Optional.of("en combat");
        }
        if (player.character().energy().state() != LifeState.ALIVE) {
            return Optional.of("avant d'être revenu à la vie");
        }
        if (inDungeon.test(player.mapId())) {
            return Optional.of("dans un donjon");
        }
        if (inPrison.test(player)) {
            return Optional.of("en prison");
        }
        if (exchanging.test(player.character().id())) {
            return Optional.of("pendant un échange");
        }
        return perk == Perk.ZAAP && !allowsTeleport(player.mapId()) ? Optional.of("depuis cette carte")
                : Optional.empty();
    }

    /** Toutes les cartes d'Incarnam interdisent la téléportation, mais ses zaaps se rejoignent quand même. */
    private boolean allowsTeleport(int mapId) {
        return maps.findCapabilities(mapId).allowsTeleport()
                || maps.findPlace(mapId).filter(MapPlace::inBeginnerArea).isPresent();
    }
}
