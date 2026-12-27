package fr.emu129.protocol.outgoing;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.stream.Collectors;

/** Guilde. */
public sealed interface GuildResponse extends ServerMessage {

    /** gn : la fenêtre de création s'ouvre. */
    record CreationOpened() implements GuildResponse {
        @Override
        public String encode() {
            return "gn";
        }
    }

    /** gV : la fenêtre de création se ferme. */
    record CreationClosed() implements GuildResponse {
        @Override
        public String encode() {
            return "gV";
        }
    }

    /** gCK : la guilde est créée. */
    record Created() implements GuildResponse {
        @Override
        public String encode() {
            return "gCK";
        }
    }

    /** gCE : pas de guilde (an : nom pris, ae : blason pris, a : déjà dans une guilde). */
    record CreationRefused(Reason reason) implements GuildResponse {

        public enum Reason { NAME, EMBLEM, ALREADY_IN_GUILD }

        @Override
        public String encode() {
            return switch (reason) {
                case NAME -> "gCEan";
                case EMBLEM -> "gCEae";
                case ALREADY_IN_GUILD -> "gCEa";
            };
        }
    }

    /** gS nom|fond|couleur|symbole|couleur|droits, en base 36 : la guilde du joueur et ses droits. */
    record Membership(GuildBadge guild, int rights) implements GuildResponse {
        @Override
        public String encode() {
            return "gS" + guild.name() + '|' + guild.emblem('|') + '|' + Integer.toString(rights, GuildBadge.RADIX);
        }
    }

    /** gRE rang;nom|… : les rangs renommés ; un nom vide rend celui d'origine (« 0 » pour le client). */
    record RankNames(Map<Integer, String> names) implements GuildResponse {

        public RankNames {
            names = Map.copyOf(names);
        }

        @Override
        public String encode() {
            return "gRE" + new TreeMap<>(names).entrySet().stream()
                    .map(entry -> entry.getKey() + ";" + (entry.getValue().isEmpty() ? "0" : entry.getValue()))
                    .collect(Collectors.joining("|"));
        }
    }

    /**
     * gIG valide|niveau|expérience du niveau|expérience|expérience du suivant|date|auteur|note. La note va jusqu'au
     * bout du message : elle peut contenir des barres.
     */
    record General(boolean valid, int level, long experienceFloor, long experience, long experienceCeiling,
                   long noteMillis, String noteAuthor, String note) implements GuildResponse {
        @Override
        public String encode() {
            return "gIG" + (valid ? '1' : '0') + '|' + level + '|' + experienceFloor + '|' + experience + '|'
                    + experienceCeiling + '|' + noteMillis + '|' + noteAuthor + '|' + note;
        }
    }

    /** gII date|auteur|texte : la page d'informations. */
    record Information(long writtenMillis, String author, String text) implements GuildResponse {
        @Override
        public String encode() {
            return "gII" + writtenMillis + '|' + author + '|' + text;
        }
    }

    /**
     * Un membre. Les couleurs sont en décimal, -1 pour celle par défaut.
     *
     * @param state 0 absent, 1 en jeu, 2 en combat
     */
    record MemberView(long id, String name, int level, int gfxId, int rank, long experienceGiven,
                      int experiencePercent, int rights, int state, int alignment, long hoursAway, int primaryColor,
                      int secondaryColor, int tertiaryColor, ItemView.Accessories accessories, int achievementScore) {

        public MemberView {
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(accessories, "accessories");
        }

        private String encode() {
            return id + ";" + name + ';' + level + ';' + gfxId + ';' + rank + ';' + experienceGiven + ';'
                    + experiencePercent + ';' + rights + ';' + state + ';' + alignment + ';' + hoursAway + ";;"
                    + primaryColor + ',' + secondaryColor + ',' + tertiaryColor + ';' + accessories.encode() + ';'
                    + achievementScore;
        }
    }

    /** gIM+ : des membres apparaissent ou changent. */
    record Members(List<MemberView> members) implements GuildResponse {

        public Members {
            members = List.copyOf(members);
        }

        @Override
        public String encode() {
            return "gIM+" + members.stream().map(MemberView::encode).collect(Collectors.joining("|"));
        }
    }

    /** gIM- : un membre n'est plus dans la guilde. */
    record MemberRemoved(long id) implements GuildResponse {
        @Override
        public String encode() {
            return "gIM-" + id;
        }
    }

    /** gIB vie|dommages|pods|prospection|sagesse|percepteurs|points|sort;niveau|… : ce que valent les percepteurs. */
    record Boosts(int life, int damage, int pods, int prospecting, int wisdom, int taxCollectors, int points,
                  Map<Integer, Integer> spells) implements GuildResponse {

        public Boosts {
            spells = Map.copyOf(spells);
        }

        @Override
        public String encode() {
            return "gIB" + life + '|' + damage + '|' + pods + '|' + prospecting + '|' + wisdom + '|' + taxCollectors
                    + '|' + points + new TreeMap<>(spells).entrySet().stream()
                            .map(spell -> "|" + spell.getKey() + ";" + spell.getValue())
                            .collect(Collectors.joining());
        }
    }

    /** gIB, gITM : trop peu de membres, l'onglet reste fermé. */
    record TabUnavailable(Tab tab) implements GuildResponse {

        public enum Tab { BOOSTS, TAX_COLLECTORS }

        @Override
        public String encode() {
            return tab == Tab.BOOSTS ? "gIB" : "gITM";
        }
    }

    /** gITM+ posés;maximum;prix : les percepteurs de la guilde. */
    record TaxCollectors(int hired, int maximum, int hireCost) implements GuildResponse {
        @Override
        public String encode() {
            return "gITM+" + hired + ';' + maximum + ';' + hireCost;
        }
    }

    /** gIF maximum : les enclos de la guilde. */
    record MountParks(int maximum) implements GuildResponse {
        @Override
        public String encode() {
            return "gIF" + maximum;
        }
    }

    /** gIH+ : les maisons de la guilde. */
    record Houses() implements GuildResponse {
        @Override
        public String encode() {
            return "gIH+";
        }
    }

    /** gJR nom : la fenêtre d'attente de celui qui invite. */
    record InvitationSent(String invitedName) implements GuildResponse {
        @Override
        public String encode() {
            return "gJR" + invitedName;
        }
    }

    /** gJr identifiant|nom|guilde : la question posée à l'invité. */
    record InvitationReceived(long inviterId, String inviterName, String guildName) implements GuildResponse {
        @Override
        public String encode() {
            return "gJr" + inviterId + '|' + inviterName + '|' + guildName;
        }
    }

    /** gJE : l'invitation échoue. */
    record InvitationFailed(Reason reason) implements GuildResponse {

        public enum Reason { ALREADY_IN_GUILD, NOT_ALLOWED, UNKNOWN, BUSY }

        @Override
        public String encode() {
            return switch (reason) {
                case ALREADY_IN_GUILD -> "gJEa";
                case NOT_ALLOWED -> "gJEd";
                case UNKNOWN -> "gJEu";
                case BUSY -> "gJEo";
            };
        }
    }

    /** gJEr nom : l'invité a refusé. */
    record InvitationRefused(String invitedName) implements GuildResponse {
        @Override
        public String encode() {
            return "gJEr" + invitedName;
        }
    }

    /** gJEc : les fenêtres d'invitation se ferment. */
    record InvitationClosed() implements GuildResponse {
        @Override
        public String encode() {
            return "gJEc";
        }
    }

    /** gJKa nom : l'invité a rejoint la guilde de celui qui l'a invité. */
    record InvitationAccepted(String invitedName) implements GuildResponse {
        @Override
        public String encode() {
            return "gJKa" + invitedName;
        }
    }

    /** gJKj : le joueur vient d'entrer dans la guilde, déjà connue par gS. */
    record Welcomed() implements GuildResponse {
        @Override
        public String encode() {
            return "gJKj";
        }
    }

    /** gKK auteur|membre : un membre est exclu ; deux fois le même nom, il part de lui-même. */
    record Dismissed(String authorName, String memberName) implements GuildResponse {
        @Override
        public String encode() {
            return "gKK" + authorName + '|' + memberName;
        }
    }

    /** gKK auteur : le joueur est exclu de sa guilde. */
    record Banished(String authorName) implements GuildResponse {
        @Override
        public String encode() {
            return "gKK" + authorName;
        }
    }

    /** gKE : l'exclusion échoue. */
    record DismissalFailed(Reason reason) implements GuildResponse {

        public enum Reason { NOT_ALLOWED, NOT_A_MEMBER }

        @Override
        public String encode() {
            return reason == Reason.NOT_ALLOWED ? "gKEd" : "gKEa";
        }
    }
}
