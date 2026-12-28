package fr.emu129.application.port.out;

import java.time.Duration;
import java.util.List;

import fr.emu129.application.port.in.conquest.WorldSheet;
import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.PlayerCharacter;

/** Ce que le client d'un joueur apprend de la conquête sans l'avoir demandé. */
public sealed interface ConquestEvent {

    /** Pourquoi le serveur refuse, avec le numéro du texte du client. */
    enum Refusal {
        HOSTILE_DESTINATION(140),
        FOREIGN_PRISM(143),
        WINGS_HIDDEN(144),
        FORBIDDEN_MAP(146),
        FORBIDDEN_ZONE(147),
        WINGS_TOO_RECENT(148),
        ALREADY_A_PRISM(149),
        NOT_ENOUGH_VILLAGES(152),
        TOO_MANY_ENEMIES_TO_PLACE(153),
        PROTECTED_PRISM(154),
        RANK_TOO_LOW(155),
        PLACE_KEPT(156),
        TOO_FAR(157),
        TOO_MANY_ENEMIES_TO_ATTACK(160),
        DISGRACED(83),
        PRISM_UNAVAILABLE(221);

        private final int textId;

        Refusal(int textId) {
            this.textId = textId;
        }

        public int textId() {
            return textId;
        }
    }

    /** Où en est l'attaque d'un village, pour ceux qui le tiennent ou pour les alliés de ceux qui l'attaquent. */
    enum VillageNews {
        UNDER_ATTACK, HEART_EXPOSED, HEART_CLOSED, ALLIES_ATTACKING, HEART_WITHIN_REACH
    }

    /** @param areaId zone du village */
    record VillageStruggle(VillageNews news, int areaId) implements ConquestEvent {
    }

    /** @param afterFight il partira à la fin de son combat ; sinon, c'est fait */
    record ExpelledFromVillage(boolean afterFight) implements ConquestEvent {
    }

    record Refused(Refusal reason) implements ConquestEvent {
    }

    /**
     * Une zone change de camp.
     *
     * @param dependencies sous-zones qui la suivent (celles d'un village)
     * @param destroyed    son prisme vient d'être détruit : elle n'est plus à personne
     */
    record ZonesChanged(int territory, List<Integer> dependencies, Alignment owner, boolean destroyed)
            implements ConquestEvent {
        public ZonesChanged {
            dependencies = List.copyOf(dependencies);
        }
    }

    enum Fate {
        ATTACKED,
        SURVIVED,
        DIED
    }

    /** Le sort d'un prisme de son camp. */
    record PrismAlert(Fate fate, int mapId, int x, int y) implements ConquestEvent {
    }

    /** Il vient déjà de gagner de l'honneur à défendre un prisme : pas cette fois. */
    record NoHonourThisTime() implements ConquestEvent {
    }

    record WorldChanged(WorldSheet world) implements ConquestEvent {
    }

    enum DefenceState {
        RECRUITING,
        PEACEFUL,
        FIGHTING,
        NO_PRISM
    }

    /** Où en est le prisme de sa zone. */
    record DefenceShown(DefenceState state, Duration remaining, Duration recruitment, int maxDefenders)
            implements ConquestEvent {

        public static DefenceShown of(DefenceState state) {
            return new DefenceShown(state, Duration.ZERO, Duration.ZERO, 0);
        }
    }

    record DefendersShown(long prismId, List<PlayerCharacter> defenders, boolean reservists) implements ConquestEvent {
        public DefendersShown {
            defenders = List.copyOf(defenders);
        }
    }

    record DefenderGone(long prismId, CharacterId defenderId) implements ConquestEvent {
    }

    record AttackersShown(long prismId, List<PlayerCharacter> attackers) implements ConquestEvent {
        public AttackersShown {
            attackers = List.copyOf(attackers);
        }
    }

    record AttackerGone(long prismId, CharacterId attackerId) implements ConquestEvent {
    }
}
