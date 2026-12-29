package fr.emu129.protocol.outgoing;

import java.util.List;
import java.util.Objects;
import java.util.OptionalInt;
import java.util.stream.Collectors;

/** Les combats vus de la carte : liste, défis, agressions, drapeaux et équipes. */
public sealed interface FightFlagResponse extends ServerMessage {

    /** fC : nombre de combats en cours sur la carte. */
    record FightCount(int fights) implements FightFlagResponse {
        @Override
        public String encode() {
            return "fC" + fights;
        }
    }

    /**
     * fL : combats de la carte, « numéro;début en millisecondes (-1 pendant le placement);équipe;équipe », où une
     * équipe est « sorte (0 joueurs, 1 monstres),alignement,nombre ».
     */
    record FightList(List<Entry> fights) implements FightFlagResponse {
        public FightList {
            fights = List.copyOf(fights);
        }

        @Override
        public String encode() {
            return "fL" + fights.stream()
                    .map(fight -> fight.id() + ";" + fight.startMillis() + ';' + fight.challengers().encode() + ';'
                            + fight.defenders().encode())
                    .collect(Collectors.joining("|"));
        }

        /** @param startMillis -1 pendant le placement */
        public record Entry(int id, long startMillis, Team challengers, Team defenders) {
        }

        public record Team(boolean monsters, int size) {
            String encode() {
                return (monsters ? "1" : "0") + ",0," + size;
            }
        }
    }

    /** fD : combattants d'un combat, « numéro|nom~niveau;…|nom~niveau;… » ; un monstre est nommé par son espèce. */
    record FightDetails(int fightId, List<Member> challengers, List<Member> defenders) implements FightFlagResponse {
        public FightDetails {
            challengers = List.copyOf(challengers);
            defenders = List.copyOf(defenders);
        }

        @Override
        public String encode() {
            return "fD" + fightId + '|' + encode(challengers) + '|' + encode(defenders);
        }

        private static String encode(List<Member> members) {
            return members.stream().map(member -> member.name() + '~' + member.level())
                    .collect(Collectors.joining(";"));
        }

        public record Member(String name, int level) {
        }
    }

    /** Go : les épées de ce meneur montrent, ou non, que le combat est fermé aux spectateurs. */
    record SpectatorsBlocked(long leaderId, boolean blocked) implements FightFlagResponse {
        @Override
        public String encode() {
            return "Go" + (blocked ? '+' : '-') + 'S' + leaderId;
        }
    }

    /** Go : les épées de ce meneur montrent, ou non, une option de son équipe. */
    record FlagOption(long leaderId, Option option, boolean enabled) implements FightFlagResponse {

        /** Codes du client. */
        public enum Option {
            CLOSED('A'),
            PARTY_ONLY('P'),
            HELP_WANTED('H');

            private final char code;

            Option(char code) {
                this.code = code;
            }
        }

        public FlagOption {
            Objects.requireNonNull(option, "option");
        }

        @Override
        public String encode() {
            return "Go" + (enabled ? '+' : '-') + option.code + leaderId;
        }
    }

    /** GA;903;;motif : le joueur ne peut pas rejoindre l'équipe ; « f », elle est fermée ou réservée à un groupe. */
    record TeamClosed() implements FightFlagResponse {
        @Override
        public String encode() {
            return "GA;903;;f";
        }
    }

    /** GA;903;;t : l'équipe a déjà tous ses joueurs. */
    record TeamFull() implements FightFlagResponse {
        @Override
        public String encode() {
            return "GA;903;;t";
        }
    }

    /** GA;900;celui qui défie;défié : un défi est lancé, le défié peut accepter ou refuser. */
    record ChallengeProposed(long challengerId, long targetId) implements FightFlagResponse {
        @Override
        public String encode() {
            return "GA;900;" + challengerId + ';' + targetId;
        }
    }

    /** GA;901;défié;celui qui défie (accepté) ou GA;902;… (refusé ou annulé). */
    record ChallengeAnswered(long challengerId, long targetId, boolean accepted) implements FightFlagResponse {
        @Override
        public String encode() {
            return "GA;" + (accepted ? "901;" : "902;") + targetId + ';' + challengerId;
        }
    }

    /** GA;906;agresseur;agressé : une agression, le combat commence. */
    record PlayerAggressed(long attackerId, long targetId) implements FightFlagResponse {
        @Override
        public String encode() {
            return "GA;906;" + attackerId + ';' + targetId;
        }
    }

    /** GA;909 : un joueur attaque un percepteur ou un prisme de la carte. */
    record DefendedActorAttacked(long attackerId, long targetId) implements FightFlagResponse {
        @Override
        public String encode() {
            return "GA;909;" + attackerId + ';' + targetId;
        }
    }

    /**
     * Gc+combat;type|meneur;cellule;genre;alignement|… : les épées d'un combat sur la carte, une par équipe (genre 0 pour
     * des joueurs, 1 pour des monstres, 3 pour un percepteur).
     */
    record FightFlagShown(int fightId, int fightType, List<Flag> flags) implements FightFlagResponse {

        private static final int NO_ALIGNMENT = -1;

        public FightFlagShown {
            flags = List.copyOf(flags);
        }

        /** Qui se bat sous ces épées, avec son numéro pour le client. */
        public enum Side {
            PLAYERS(0),
            MONSTERS(1),
            TAX_COLLECTOR(3);

            private final int code;

            Side(int code) {
                this.code = code;
            }
        }

        /** @param alignment camp de l'équipe dans une agression ; vide sinon */
        public record Flag(long leaderId, int cellId, Side side, OptionalInt alignment) {
        }

        @Override
        public String encode() {
            StringBuilder packet = new StringBuilder("Gc+").append(fightId).append(';').append(fightType);
            for (Flag flag : flags) {
                packet.append('|').append(flag.leaderId()).append(';').append(flag.cellId()).append(';')
                        .append(flag.side().code).append(';').append(flag.alignment().orElse(NO_ALIGNMENT));
            }
            return packet.toString();
        }
    }

    /** Gc-combat : le combat a commencé ou s'est terminé, ses épées disparaissent. */
    record FightFlagRemoved(int fightId) implements FightFlagResponse {
        @Override
        public String encode() {
            return "Gc-" + fightId;
        }
    }

    /** Gt meneur|+id;nom;niveau|-id… : qui est dans une équipe (survol des épées). */
    record FightTeamChanged(long leaderId, List<Member> added, List<Long> removed) implements FightFlagResponse {

        public FightTeamChanged {
            added = List.copyOf(added);
            removed = List.copyOf(removed);
        }

        /** @param name le nom d'un joueur, l'identifiant du modèle pour un monstre */
        public record Member(long id, String name, int level) {
        }

        @Override
        public String encode() {
            StringBuilder packet = new StringBuilder("Gt").append(leaderId);
            added.forEach(member -> packet.append("|+").append(member.id()).append(';').append(member.name())
                    .append(';').append(member.level()));
            removed.forEach(id -> packet.append("|-").append(id));
            return packet.toString();
        }
    }
}
