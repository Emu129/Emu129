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

    /** En tête de la liste des percepteurs : posés;maximum;prix du suivant. */
    record TaxCollectorCount(int hired, int maximum, int hireCost) {
        private String encode() {
            return hired + ";" + maximum + ';' + hireCost;
        }
    }

    /**
     * Un percepteur de la liste.
     *
     * @param name            prénom et nom : deux numéros en base 36 séparés par une virgule
     * @param hiredMillis     date de sa pose
     * @param state           0 récolte, 1 attaqué, 2 en combat
     * @param remainingMillis temps qu'il reste pour venir le défendre
     * @param maxMillis       temps qu'on a en tout pour venir
     */
    record TaxCollectorView(long id, String name, String ownerName, long ownerId, long hiredMillis, int mapId,
                            int state, long remainingMillis, long maxMillis, int maxDefenders) {

        /** Aucune récolte n'a eu lieu avant celle que l'on peut relever dès maintenant. */
        private static final String NEVER_HARVESTED = "-1";

        /** identifiant;nom,poseur,date,dernier récolteur,sa date,prochaine,numéro du poseur;carte;état;temps… */
        private String encode() {
            return base36(id) + ';' + name + ',' + ownerName + ',' + hiredMillis + ",," + NEVER_HARVESTED + ','
                    + hiredMillis + ',' + ownerId + ';' + base36(mapId) + ';' + state + ';' + remainingMillis + ';'
                    + maxMillis + ';' + maxDefenders;
        }
    }

    private static String base36(long number) {
        return Long.toString(number, GuildBadge.RADIX);
    }

    /** gITM+ posés;maximum;prix|percepteur|… : des percepteurs de la guilde apparaissent ou changent. */
    record TaxCollectors(TaxCollectorCount count, List<TaxCollectorView> collectors) implements GuildResponse {

        public TaxCollectors {
            Objects.requireNonNull(count, "count");
            collectors = List.copyOf(collectors);
        }

        @Override
        public String encode() {
            return "gITM+" + count.encode() + collectors.stream().map(collector -> "|" + collector.encode())
                    .collect(Collectors.joining());
        }
    }

    /** gITM- : un percepteur n'est plus posé. */
    record TaxCollectorUnlisted(TaxCollectorCount count, long id) implements GuildResponse {
        @Override
        public String encode() {
            return "gITM-" + count.encode() + '|' + base36(id);
        }
    }

    /** gITP+ percepteur|identifiant;nom;apparence;niveau;couleurs;prioritaire : un membre vient le défendre. */
    record DefenderEnrolled(long collectorId, long id, String name, int gfxId, int level, int primaryColor,
                            int secondaryColor, int tertiaryColor, boolean priority) implements GuildResponse {
        @Override
        public String encode() {
            return "gITP+" + base36(collectorId) + '|' + base36(id) + ';' + name + ';' + gfxId + ';' + level + ';'
                    + base36(primaryColor) + ';' + base36(secondaryColor) + ';' + base36(tertiaryColor) + ';'
                    + (priority ? '1' : '0');
        }
    }

    /** gITP- : il ne vient plus. */
    record DefenderGone(long collectorId, long id) implements GuildResponse {
        @Override
        public String encode() {
            return "gITP-" + base36(collectorId) + '|' + base36(id);
        }
    }

    /** gITp+ percepteur|identifiant;nom;niveau : un joueur l'attaque. */
    record AttackerJoined(long collectorId, long id, String name, int level) implements GuildResponse {
        @Override
        public String encode() {
            return "gITp+" + base36(collectorId) + '|' + base36(id) + ';' + name + ';' + level;
        }
    }

    /** gITp- : il ne l'attaque plus. */
    record AttackerGone(long collectorId, long id) implements GuildResponse {
        @Override
        public String encode() {
            return "gITp-" + base36(collectorId) + '|' + base36(id);
        }
    }

    /** gHK : le percepteur est posé ; le client redemande la liste. */
    record TaxCollectorHired() implements GuildResponse {
        @Override
        public String encode() {
            return "gHK";
        }
    }

    /** gHE : pas de percepteur posé ni retiré. */
    record TaxCollectorRefused(Reason reason) implements GuildResponse {

        public enum Reason {
            NOT_ALLOWED('d'),
            MAP_TAKEN('a'),
            TOO_EXPENSIVE('k'),
            MAXIMUM_REACHED('m'),
            NOT_YOURS('b'),
            FORBIDDEN_MAP('h');

            private final char code;

            Reason(char code) {
                this.code = code;
            }
        }

        @Override
        public String encode() {
            return "gHE" + reason.code;
        }
    }

    /** Un percepteur et sa carte, dans les annonces du canal guilde : nom|carte|x|y. */
    record TaxCollectorPlace(String name, int mapId, int x, int y) {
        public TaxCollectorPlace {
            Objects.requireNonNull(name, "name");
        }

        private String encode() {
            return name + '|' + mapId + '|' + x + '|' + y;
        }
    }

    /** gA : un percepteur est attaqué (A), a survécu (S) ou non (D). */
    record TaxCollectorAlert(Fate fate, TaxCollectorPlace place) implements GuildResponse {

        public enum Fate { ATTACKED, SURVIVED, DIED }

        @Override
        public String encode() {
            return switch (fate) {
                case ATTACKED -> "gAA";
                case SURVIVED -> "gAS";
                case DIED -> "gAD";
            } + place.encode();
        }
    }

    /** gT : un membre a posé (S) ou retiré (R) un percepteur. */
    record TaxCollectorMoved(boolean hired, TaxCollectorPlace place, String memberName) implements GuildResponse {
        @Override
        public String encode() {
            return (hired ? "gTS" : "gTR") + place.encode() + '|' + memberName;
        }
    }

    /** gTG …|membre|expérience;objet,quantité;…|kamas : un membre a relevé la collecte d'un percepteur. */
    record TaxCollectorCollected(TaxCollectorPlace place, String memberName, long experience,
                                 Map<Integer, Integer> items, long kamas) implements GuildResponse {

        public TaxCollectorCollected {
            items = Map.copyOf(items);
        }

        @Override
        public String encode() {
            return "gTG" + place.encode() + '|' + memberName + '|' + experience
                    + new TreeMap<>(items).entrySet().stream()
                            .map(item -> ";" + item.getKey() + ',' + item.getValue()).collect(Collectors.joining())
                    + '|' + kamas;
        }
    }

    /**
     * gIF maximum|carte;taille;objets posés,maximum;dragodindes|… : les enclos de la guilde. Chaque dragodinde en liberté
     * y prend cinq champs séparés par des virgules : race, nom, à moi, propriétaire, sexe.
     */
    record MountParks(int maximum, List<Park> parks) implements GuildResponse {

        public MountParks {
            parks = List.copyOf(parks);
        }

        public record Park(int mapId, int size, int laidObjects, int maxLaidObjects, List<ParkedMount> mounts) {
            public Park {
                mounts = List.copyOf(mounts);
            }

            private String encode() {
                return mapId + ";" + size + ';' + laidObjects + ',' + maxLaidObjects + ';'
                        + mounts.stream().map(ParkedMount::encode).collect(Collectors.joining(","));
            }
        }

        /** @param name vide : le client écrit « SansNom » */
        public record ParkedMount(int model, String name, boolean mine, String ownerName, int gender) {
            private String encode() {
                return model + "," + name + ',' + (mine ? 1 : 0) + ',' + ownerName + ',' + gender;
            }
        }

        @Override
        public String encode() {
            return "gIF" + maximum + parks.stream().map(park -> '|' + park.encode()).collect(Collectors.joining());
        }
    }

    /** gIH+maison;propriétaire;x,y;compétences;droits|… : les maisons de la guilde. */
    record Houses(List<House> houses) implements GuildResponse {

        public Houses {
            houses = List.copyOf(houses);
        }

        /** @param skills compétences de ses ateliers */
        public record House(int id, String owner, int x, int y, List<Integer> skills, int rights) {
            public House {
                skills = List.copyOf(skills);
            }

            private String encode() {
                return id + ";" + owner + ';' + x + ',' + y + ';'
                        + skills.stream().map(String::valueOf).collect(Collectors.joining(",")) + ';' + rights;
            }
        }

        @Override
        public String encode() {
            return "gIH+" + houses.stream().map(House::encode).collect(Collectors.joining("|"));
        }
    }

    /** gUF ou gUT : la fenêtre de guilde s'ouvre à ses enclos, ou à ses maisons. */
    record EstatesOpened(boolean mountParks) implements GuildResponse {
        @Override
        public String encode() {
            return mountParks ? "gUF" : "gUT";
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
