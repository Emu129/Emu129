package fr.emu129.protocol.outgoing;

import java.util.List;
import java.util.Objects;

import fr.emu129.protocol.codec.PathCodec;

/** Messages du jeu une fois le personnage choisi : fiche, sorts, carte, personnages visibles. */
public sealed interface InGameResponse extends ServerMessage {

    /** Rx : expérience donnée à la monture (aucune monture pour l'instant). */
    record MountExperienceShare(int percent) implements InGameResponse {
        @Override
        public String encode() {
            return "Rx" + percent;
        }
    }

    /** ZS : alignement du personnage. */
    record Alignment(int alignment) implements InGameResponse {
        @Override
        public String encode() {
            return "ZS" + alignment;
        }
    }

    /** SL : sorts connus, « id~niveau~case; » ; la case est une lettre (b = 1, c = 2…), « _ » hors barre. */
    record SpellList(List<Spell> spells) implements InGameResponse {

        private static final char FIRST_BAR_POSITION = 'a';

        public SpellList {
            spells = List.copyOf(spells);
        }

        @Override
        public String encode() {
            StringBuilder message = new StringBuilder("SL");
            for (Spell spell : spells) {
                message.append(spell.id()).append('~').append(spell.level()).append('~')
                        .append(spell.position() > 0 ? (char) (FIRST_BAR_POSITION + spell.position()) : '_')
                        .append(';');
            }
            return message.toString();
        }

        public record Spell(int id, int level, int position) {
        }
    }

    /** eL : émoticônes débloquées (masque de bits), puis émoticône active. */
    record EmoteList(long unlocked, int active) implements InGameResponse {
        @Override
        public String encode() {
            return "eL" + unlocked + '|' + active;
        }
    }

    /** AR : restrictions du personnage, en base 36 (6bk = aucune restriction particulière). */
    record Restrictions(String encoded) implements InGameResponse {
        @Override
        public String encode() {
            return "AR" + encoded;
        }
    }

    /** Ow : pods utilisés et maximum. */
    record Pods(int used, int max) implements InGameResponse {
        @Override
        public String encode() {
            return "Ow" + used + '|' + max;
        }
    }

    /** FO : être prévenu quand un ami se connecte. */
    record FriendConnectionAlerts(boolean enabled) implements InGameResponse {
        @Override
        public String encode() {
            return "FO" + (enabled ? '+' : '-');
        }
    }

    /** ILS : intervalle de régénération de la vie hors combat, en millisecondes. */
    record LifeRegeneration(int intervalMillis) implements InGameResponse {
        @Override
        public String encode() {
            return "ILS" + intervalMillis;
        }
    }

    /** GCK|1|nom : contexte de jeu créé (1 = hors combat). */
    record GameContextCreated(String characterName) implements InGameResponse {
        @Override
        public String encode() {
            return "GCK|1|" + characterName;
        }
    }

    /** As : fiche complète, dans l'ordre exact attendu par le client 1.29.1. */
    record Characteristics(CharacteristicsSheet sheet) implements InGameResponse {

        /** Force, vitalité, sagesse, chance, agilité, intelligence. */
        private static final int ELEMENT_LINES = 6;
        private static final int PLAIN_LINES_AFTER_SUMMONS = 2;
        /** Esquive PA et PM, encodées comme les résistances. */
        private static final int DODGE_LINES = 2;
        private static final int PLAIN_LINES_AFTER_MASTERY = 7;
        private static final int RESISTANCE_LINES = 20;

        public Characteristics {
            Objects.requireNonNull(sheet, "sheet");
        }

        @Override
        public String encode() {
            CharacteristicsSheet s = sheet;
            StringBuilder message = new StringBuilder("As")
                    .append(s.experience()).append(',').append(s.experienceFloor()).append(',')
                    .append(s.experienceCeiling()).append('|')
                    .append(s.kamas()).append('|').append(s.characteristicPoints()).append('|')
                    .append(s.spellPoints()).append('|')
                    .append("0~0,0,0,0,0,0|")
                    .append(s.life()).append(',').append(s.maxLife()).append('|')
                    .append(s.energy()).append(',').append(s.maxEnergy()).append('|')
                    .append(s.initiative()).append('|')
                    .append(s.prospection()).append('|');
            withTotal(message, s.actionPoints());
            withTotal(message, s.movementPoints());
            for (int i = 0; i < ELEMENT_LINES; i++) {
                plain(message, 0);
            }
            plain(message, 0); // portée
            plain(message, s.summons());
            for (int i = 0; i < PLAIN_LINES_AFTER_SUMMONS; i++) {
                plain(message, 0);
            }
            message.append("0,0,0,0|");
            for (int i = 0; i < PLAIN_LINES_AFTER_MASTERY; i++) {
                plain(message, 0);
            }
            for (int i = 0; i < DODGE_LINES + RESISTANCE_LINES; i++) {
                withTotal(message, 0);
            }
            return message.toString();
        }

        /** base,équipement,dons,bonus| */
        private static void plain(StringBuilder message, int base) {
            message.append(base).append(",0,0,0|");
        }

        /** base,équipement,dons,bonus,total| */
        private static void withTotal(StringBuilder message, int base) {
            message.append(base).append(",0,0,0,").append(base).append('|');
        }
    }

    /** GDM|id|version|clé : le client charge data/maps/&lt;id&gt;_&lt;version&gt;X.swf avec cette clé. */
    record MapData(int mapId, String version, String key) implements InGameResponse {
        @Override
        public String encode() {
            return "GDM|" + mapId + '|' + version + '|' + key;
        }
    }

    /** fC : nombre de combats en cours sur la carte. */
    record FightCount(int fights) implements InGameResponse {
        @Override
        public String encode() {
            return "fC" + fights;
        }
    }

    /** GDK : fin de la description de la carte. */
    record MapLoaded() implements InGameResponse {
        @Override
        public String encode() {
            return "GDK";
        }
    }

    /**
     * GM|+... : personnages ajoutés sur la carte.
     * cellule;orientation;0;id;nom;classe;apparence^taille;genre;alignement,0,grade,niveau+id;
     * c1;c2;c3;équipement;aura;émoticône;durée;guilde;blason;restrictions;monture;
     */
    record ActorsAdded(List<ActorView> actors) implements InGameResponse {

        public ActorsAdded {
            actors = List.copyOf(actors);
        }

        @Override
        public String encode() {
            StringBuilder message = new StringBuilder("GM");
            for (ActorView actor : actors) {
                message.append("|+").append(actor.cellId())
                        .append(';').append(actor.orientation())
                        .append(";0")
                        .append(';').append(actor.id())
                        .append(';').append(actor.name())
                        .append(';').append(actor.breedId())
                        .append(';').append(actor.skin()).append('^').append(actor.scale())
                        .append(';').append(actor.genderId())
                        .append(';').append(actor.alignment()).append(",0,0,").append(actor.level() + actor.id())
                        .append(';').append(CharacterSummary.color(actor.primaryColor()))
                        .append(';').append(CharacterSummary.color(actor.secondaryColor()))
                        .append(';').append(CharacterSummary.color(actor.tertiaryColor()))
                        .append(";,,,,")
                        .append(';').append(actor.aura())
                        .append(";;;;;0;;;");
            }
            return message.toString();
        }
    }

    /** GM|-id : personnage retiré de la carte. */
    record ActorRemoved(long actorId) implements InGameResponse {
        @Override
        public String encode() {
            return "GM|-" + actorId;
        }
    }

    /** GA&lt;action&gt;;1;&lt;id&gt;;a&lt;départ&gt;&lt;trajet&gt; : un personnage se déplace. */
    record MovementStarted(int actionId, long actorId, int startCell, List<PathCodec.Segment> path)
            implements InGameResponse {

        public MovementStarted {
            path = List.copyOf(path);
        }

        @Override
        public String encode() {
            return "GA" + actionId + ";1;" + actorId + ";a" + PathCodec.encodeCell(startCell) + PathCodec.encode(path);
        }
    }

    /** GA;0 : action refusée, le client reste sur place. */
    record ActionRefused() implements InGameResponse {
        @Override
        public String encode() {
            return "GA;0";
        }
    }

    /** GA;2;id; : le personnage quitte la carte (écran de transition). */
    record MapChangeStarted(long actorId) implements InGameResponse {
        @Override
        public String encode() {
            return "GA;2;" + actorId + ';';
        }
    }

    /** BN : accusé de réception sans contenu. */
    record Acknowledged() implements InGameResponse {
        @Override
        public String encode() {
            return "BN";
        }
    }
}
