package fr.emu129.application.service.inventory;

import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

import fr.emu129.application.port.out.CharacterNotification;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.vitality.Energies;
import fr.emu129.application.service.vitality.Lives;
import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.Energy;
import fr.emu129.domain.character.LifeState;
import fr.emu129.domain.item.UseAction;

/** Les objets de dons qui soignent, ressuscitent ou libèrent les âmes de ceux qui sont sur la carte. */
final class Spirits {

    private static final int PERCENT = 100;

    private final PresenceRegistry presence;
    private final Lives lives;
    private final Energies energies;
    private final Inventories inventories;
    private Consumer<CharacterId> soulFreeing = characterId -> { };

    Spirits(PresenceRegistry presence, Lives lives, Energies energies, Inventories inventories) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.lives = Objects.requireNonNull(lives, "lives");
        this.energies = Objects.requireNonNull(energies, "energies");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
    }

    void freeSoulsWith(Consumer<CharacterId> freeing) {
        this.soulFreeing = Objects.requireNonNull(freeing, "freeing");
    }

    /**
     * Ceux à qui l'objet sert vraiment.
     *
     * @param user   celui qui l'utilise
     * @param target celui qu'il vise, ou lui-même
     */
    List<OnlinePlayer> beneficiaries(OnlinePlayer user, OnlinePlayer target, UseAction.SpiritAction action) {
        List<OnlinePlayer> around = presence.playersOn(user.mapId()).stream()
                .filter(player -> !player.fighting()).toList();
        return switch (action) {
            case UseAction.Revive revive -> List.of(target).stream().filter(Spirits::isGhost).toList();
            case UseAction.HealAllies heal -> around.stream().filter(player -> areAllies(user, player)
                    && player.character().energy().isAlive()
                    && lives.current(player.character()).lifeLost() > 0).toList();
            case UseAction.ReviveAllies revive -> around.stream()
                    .filter(player -> areAllies(user, player) && !player.character().energy().isAlive()).toList();
            case UseAction.FreeSoul free -> List.of(target).stream()
                    .filter(player -> areEnemies(user, player) && isBuried(player)).toList();
            case UseAction.FreeSouls free -> around.stream()
                    .filter(player -> areEnemies(user, player) && isBuried(player)).toList();
        };
    }

    /** On ne ressuscite pas un fantôme de la cité ennemie. */
    boolean isEnemyRevival(OnlinePlayer user, OnlinePlayer target, UseAction action) {
        return action instanceof UseAction.Revive && isGhost(target) && areEnemies(user, target);
    }

    void apply(OnlinePlayer player, UseAction.SpiritAction action) {
        CharacterId id = player.character().id();
        switch (action) {
            case UseAction.Revive revive -> revive(id, revive.energy());
            case UseAction.ReviveAllies revive -> revive(id, revive.energy());
            case UseAction.HealAllies heal -> {
                int maxLife = inventories.sheetOf(player.character(), inventories.of(id)).characteristics().maxLife();
                int restored = lives.heal(id, Math.max(1, maxLife * heal.percent() / PERCENT));
                player.connection().notify(new CharacterNotification.LifeRestored(restored));
                inventories.showSheet(id);
            }
            case UseAction.FreeSoul free -> soulFreeing.accept(id);
            case UseAction.FreeSouls free -> soulFreeing.accept(id);
        }
    }

    private void revive(CharacterId id, int energy) {
        energies.change(id, Energy.of(energy));
        inventories.showSheet(id);
    }

    private static boolean isGhost(OnlinePlayer player) {
        return player.character().energy().state() == LifeState.GHOST;
    }

    private static boolean isBuried(OnlinePlayer player) {
        return player.character().energy().state() == LifeState.TOMB;
    }

    private static boolean areAllies(OnlinePlayer one, OnlinePlayer other) {
        return alignmentOf(one) == alignmentOf(other);
    }

    private static boolean areEnemies(OnlinePlayer one, OnlinePlayer other) {
        return !areAllies(one, other) && alignmentOf(one) != Alignment.NEUTRAL && alignmentOf(other) != Alignment.NEUTRAL;
    }

    private static Alignment alignmentOf(OnlinePlayer player) {
        return player.character().allegiance().alignment();
    }
}
