package fr.emu129.application.service.conquest;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import fr.emu129.application.port.out.AllegianceNotification;
import fr.emu129.application.port.out.ConquestEvent.DefenceShown;
import fr.emu129.application.port.out.ConquestEvent.DefenceState;
import fr.emu129.application.port.out.ConquestEvent;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.siege.SiegeBattles.Defender;
import fr.emu129.application.service.siege.SiegeBattles.SiegeReport;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.conquest.PrismId;

/** Ceux dont la fenêtre montre le combat d'un prisme, et ce qu'ils y voient. */
final class PrismDefences {

    private final PresenceRegistry presence;
    private final PrismBattles battles;
    private final Map<CharacterId, PrismId> watchers = new ConcurrentHashMap<>();

    PrismDefences(PresenceRegistry presence, PrismBattles battles) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.battles = Objects.requireNonNull(battles, "battles");
    }

    /** @param prismId le prisme de sa zone, s'il est de son camp */
    void watch(CharacterId characterId, Optional<PrismId> prismId) {
        if (prismId.isEmpty()) {
            watchers.remove(characterId);
            show(characterId, DefenceShown.of(DefenceState.NO_PRISM));
            return;
        }
        watchers.put(characterId, prismId.get());
        show(characterId, prismId.get());
    }

    void forget(CharacterId characterId) {
        watchers.remove(characterId);
    }

    /** Tout reprendre : le combat commence, se ferme aux défenseurs ou se termine. */
    void refresh(PrismId id) {
        watchersOf(id).forEach(watcher -> show(watcher, id));
    }

    /** Ce prisme n'est plus là. */
    void dismiss(PrismId id) {
        watchersOf(id).forEach(watcher -> watch(watcher, Optional.empty()));
    }

    void tell(PrismId id, ConquestEvent event) {
        watchersOf(id).forEach(watcher -> show(watcher, event));
    }

    private List<CharacterId> watchersOf(PrismId id) {
        return watchers.entrySet().stream().filter(entry -> entry.getValue().equals(id)).map(Map.Entry::getKey)
                .toList();
    }

    private void show(CharacterId watcher, PrismId id) {
        Optional<SiegeReport> siege = battles.siegeOf(id);
        if (siege.isEmpty() || !siege.get().recruiting()) {
            show(watcher, DefenceShown.of(siege.isEmpty() ? DefenceState.PEACEFUL : DefenceState.FIGHTING));
            return;
        }
        SiegeReport report = siege.get();
        show(watcher, new DefenceShown(DefenceState.RECRUITING, report.remaining(), report.recruitment(),
                report.maxDefenders()));
        show(watcher, new ConquestEvent.DefendersShown(id.value(), charactersOf(report.defenders()), false));
        show(watcher, new ConquestEvent.DefendersShown(id.value(), charactersOf(report.reservists()), true));
        show(watcher, new ConquestEvent.AttackersShown(id.value(), report.attackers()));
    }

    private static List<PlayerCharacter> charactersOf(List<Defender> defenders) {
        return defenders.stream().map(Defender::character).toList();
    }

    private void show(CharacterId watcher, ConquestEvent event) {
        presence.find(watcher).ifPresent(player ->
                player.connection().notify(new AllegianceNotification.ConquestChanged(event)));
    }
}
