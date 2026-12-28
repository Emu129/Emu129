package fr.emu129.application.service.fight;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;

import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.service.siege.SiegeBattles.Defender;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.fight.FightTeam;
import fr.emu129.domain.fight.Fighter;

/**
 * Attaque de ce que des joueurs viennent défendre, percepteur ou prisme : qui le défend, et d'où il vient. Gardé par le
 * verrou de son combat.
 *
 * @param <K> numéro de ce que l'on attaque
 */
final class Siege<K> {

    /** Places de défenseurs dans la fenêtre du client. */
    private static final int MAX_DEFENDERS = 7;

    private final Sieges<K, ?> host;
    private final RunningFight running;
    private final K targetId;
    private final Predicate<OnlinePlayer> ally;
    private final int capacity;
    private final int maxReservists;
    private final Instant recruitmentEnd;
    /** Les défenseurs, dans l'ordre : ceux qui combattront, puis les réservistes. */
    private final List<Defender> fighters = new ArrayList<>();
    private final List<Defender> reservists = new ArrayList<>();
    /** D'où vient chaque défenseur : il y retourne s'il gagne. */
    private final Map<Long, MapPosition> origins = new HashMap<>();
    private boolean recruiting = true;

    /**
     * @param ally          ce joueur est du côté des défenseurs : il ne peut pas attaquer
     * @param places        cellules de l'équipe des défenseurs, celle de la cible comprise
     * @param maxReservists défenseurs qui peuvent s'inscrire en plus, au cas où
     */
    Siege(Sieges<K, ?> host, RunningFight running, K targetId, Predicate<OnlinePlayer> ally, int places,
          int maxReservists, Instant recruitmentEnd) {
        this.host = Objects.requireNonNull(host, "host");
        this.running = Objects.requireNonNull(running, "running");
        this.targetId = Objects.requireNonNull(targetId, "targetId");
        this.ally = Objects.requireNonNull(ally, "ally");
        this.capacity = Math.min(MAX_DEFENDERS, places - 1);
        this.maxReservists = maxReservists;
        this.recruitmentEnd = recruitmentEnd;
    }

    Sieges<K, ?> host() {
        return host;
    }

    RunningFight running() {
        return running;
    }

    K targetId() {
        return targetId;
    }

    /** Ce joueur est du côté des défenseurs : il ne peut pas attaquer. */
    boolean isDefendedBy(OnlinePlayer player) {
        return ally.test(player);
    }

    int capacity() {
        return capacity;
    }

    boolean recruiting() {
        return recruiting;
    }

    Duration remainingAt(Instant now) {
        Duration left = Duration.between(now, recruitmentEnd);
        return !recruiting || left.isNegative() ? Duration.ZERO : left;
    }

    List<Defender> fighters() {
        return List.copyOf(fighters);
    }

    List<Defender> reservists() {
        return List.copyOf(reservists);
    }

    /** Tous les inscrits, dans l'ordre où ils seront appelés. */
    List<Defender> enrolled() {
        List<Defender> all = new ArrayList<>(fighters);
        all.addAll(reservists);
        return all;
    }

    /** Il combattra s'il reste une place, sinon il attend parmi les réservistes. */
    boolean enrol(Defender defender) {
        if (!recruiting || indexOf(fighters, defender.id()) >= 0 || indexOf(reservists, defender.id()) >= 0) {
            return false;
        }
        if (fighters.size() < capacity) {
            return fighters.add(defender);
        }
        return reservists.size() < maxReservists && reservists.add(defender);
    }

    boolean isReservist(CharacterId id) {
        return indexOf(reservists, id) >= 0;
    }

    /** Un défenseur prioritaire peut prendre la place d'un autre qui ne l'est pas. */
    boolean canReplace(Defender newcomer, CharacterId replaced) {
        int index = indexOf(fighters, replaced);
        return recruiting && newcomer.priority() && index >= 0 && !fighters.get(index).priority();
    }

    /** @return faux s'il n'était pas inscrit, ou si les inscriptions sont closes */
    boolean withdraw(CharacterId defenderId) {
        return recruiting && (fighters.removeIf(defender -> defender.id().equals(defenderId))
                || reservists.removeIf(defender -> defender.id().equals(defenderId)));
    }

    /** Une place s'est libérée : le premier réserviste la prend. */
    Optional<Defender> promote() {
        if (!recruiting || reservists.isEmpty() || fighters.size() >= capacity) {
            return Optional.empty();
        }
        Defender promoted = reservists.removeFirst();
        fighters.add(promoted);
        return Optional.of(promoted);
    }

    /** Un combattant et un réserviste échangent leurs places. */
    boolean exchange(CharacterId fighterId, CharacterId reservistId) {
        int fighter = indexOf(fighters, fighterId);
        int reservist = indexOf(reservists, reservistId);
        if (!recruiting || fighter < 0 || reservist < 0) {
            return false;
        }
        reservists.set(reservist, fighters.set(fighter, reservists.get(reservist)));
        return true;
    }

    private static int indexOf(List<Defender> defenders, CharacterId id) {
        for (int index = 0; index < defenders.size(); index++) {
            if (defenders.get(index).id().equals(id)) {
                return index;
            }
        }
        return -1;
    }

    void endRecruitment() {
        recruiting = false;
    }

    void cameFrom(CharacterId defenderId, MapPosition origin) {
        origins.put(defenderId.value(), origin);
    }

    Optional<MapPosition> originOf(long fighterId) {
        return Optional.ofNullable(origins.get(fighterId));
    }

    // ------------------------------------------------------------------ ce que le combat lui signale

    /** Temps de placement qui reste aux attaquants. */
    int placementMillis() {
        return host.placementMillis(this);
    }

    void attackerJoined(Fighter attacker) {
        host.joined(this, attacker);
    }

    void left(Fighter fighter) {
        host.left(this, fighter);
    }

    void ended(Optional<FightTeam> winner) {
        host.ended(this, winner);
    }

    void withdrawFromHost(CharacterId defenderId) {
        host.withdrawFrom(this, defenderId);
    }
}
