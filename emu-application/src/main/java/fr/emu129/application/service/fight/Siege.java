package fr.emu129.application.service.fight;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.service.guild.TaxCollectorBattles.Defender;
import fr.emu129.application.service.guild.TaxCollectorProfile;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.guild.TaxCollectorId;

/** Attaque d'un percepteur : qui vient le défendre, et d'où. Gardé par le verrou de son combat. */
final class Siege {

    /** Places de défenseurs dans la fenêtre du client. */
    private static final int MAX_DEFENDERS = 7;

    private final TaxCollectorProfile target;
    private final int capacity;
    private final Instant recruitmentEnd;
    private final Map<CharacterId, Defender> enrolled = new LinkedHashMap<>();
    /** D'où vient chaque défenseur : il y retourne s'il gagne. */
    private final Map<Long, MapPosition> origins = new HashMap<>();
    private boolean recruiting = true;

    /** @param places cellules de l'équipe du percepteur, la sienne comprise */
    Siege(TaxCollectorProfile target, int places, Instant recruitmentEnd) {
        this.target = target;
        this.capacity = Math.min(MAX_DEFENDERS, places - 1);
        this.recruitmentEnd = recruitmentEnd;
    }

    TaxCollectorProfile target() {
        return target;
    }

    TaxCollectorId targetId() {
        return target.collector().id();
    }

    /** Ce joueur est de la guilde du percepteur : il ne peut pas l'attaquer. */
    boolean isDefendedBy(OnlinePlayer player) {
        return player.guild().filter(guild -> guild.id().equals(target.guild().id())).isPresent();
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

    List<Defender> enrolled() {
        return List.copyOf(enrolled.values());
    }

    boolean enrol(Defender defender) {
        if (!recruiting || enrolled.size() >= capacity) {
            return false;
        }
        return enrolled.putIfAbsent(defender.id(), defender) == null;
    }

    /** Un défenseur prioritaire peut prendre la place d'un autre qui ne l'est pas. */
    boolean canReplace(Defender newcomer, CharacterId replaced) {
        return recruiting && newcomer.priority()
                && Optional.ofNullable(enrolled.get(replaced)).filter(present -> !present.priority()).isPresent();
    }

    /** @return faux s'il n'était pas inscrit, ou si les inscriptions sont closes */
    boolean withdraw(CharacterId defenderId) {
        return recruiting && enrolled.remove(defenderId) != null;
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
}
