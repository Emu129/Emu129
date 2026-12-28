package fr.emu129.protocol.outgoing;

import java.util.List;
import java.util.Objects;
import java.util.OptionalInt;
import java.util.stream.Collectors;

/** Le personnage : fiche, sorts, vie, énergie, titres et place dans son camp. */
public sealed interface CharacterResponse extends ServerMessage {

    /** Rx : part de l'expérience donnée à la monture, en pour cent. */
    record MountExperienceShare(int percent) implements CharacterResponse {
        @Override
        public String encode() {
            return "Rx" + percent;
        }
    }

    /** ZS : sa place dans son camp (numéro de spécialisation, 0 pour un neutre). */
    record Alignment(int alignment) implements CharacterResponse {
        @Override
        public String encode() {
            return "ZS" + alignment;
        }
    }

    /** ZC : sa place dans son camp vient de changer ; le client l'annonce dans une fenêtre. */
    record SpecializationChanged(int specializationId) implements CharacterResponse {
        @Override
        public String encode() {
            return "ZC" + specializationId;
        }
    }

    /** GIP : honneur que coûterait de ranger ses ailes ; le client demande au joueur de confirmer. */
    record WingsLoss(int honour) implements CharacterResponse {
        @Override
        public String encode() {
            return "GIP" + honour;
        }
    }

    /** Au : le personnage a verrouillé son expérience (1) ou non (0) (Dofus Retro). */
    record ExperienceLock(boolean locked) implements CharacterResponse {
        @Override
        public String encode() {
            return "Au" + (locked ? '1' : '0');
        }
    }

    /**
     * Ai : ce serveur de jeu ajoute (1) ou non (0) tous les équipements au butin des monstres. Le bestiaire du client
     * montre les butins en conséquence ; un client d'avant EMU129-318 ignore le message.
     */
    record AllItemDrops(boolean enabled) implements CharacterResponse {
        @Override
        public String encode() {
            return "Ai" + (enabled ? '1' : '0');
        }
    }

    /** SL : sorts connus, « id~niveau~case; » ; la case est une lettre (b = 1, c = 2…), « _ » hors barre. */
    record SpellList(List<Spell> spells) implements CharacterResponse {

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

    /** AN : le personnage passe à ce niveau (le client affiche la fenêtre de passage de niveau). */
    record LevelChanged(int level) implements CharacterResponse {
        @Override
        public String encode() {
            return "AN" + level;
        }
    }

    /** SUK id~niveau : le sort est monté à ce niveau. */
    record SpellBoosted(int spellId, int level) implements CharacterResponse {
        @Override
        public String encode() {
            return "SUK" + spellId + '~' + level;
        }
    }

    /** SUE : le sort ne peut pas monter (points ou niveau insuffisants). */
    record SpellBoostRefused() implements CharacterResponse {
        @Override
        public String encode() {
            return "SUE";
        }
    }

    /** SR&lt;case&gt; : cette case de la barre de sorts est vide (Dofus Retro). */
    record SpellRemoved(int position) implements CharacterResponse {
        @Override
        public String encode() {
            return "SR" + position;
        }
    }

    /** AR : restrictions du personnage, en base 36 (6bk = aucune restriction particulière). */
    record Restrictions(String encoded) implements CharacterResponse {
        @Override
        public String encode() {
            return "AR" + encoded;
        }
    }

    /** Ow : pods utilisés et maximum. */
    record Pods(int used, int max) implements CharacterResponse {
        @Override
        public String encode() {
            return "Ow" + used + '|' + max;
        }
    }

    /** ILS : intervalle de régénération de la vie hors combat, en millisecondes. */
    record LifeRegeneration(int intervalMillis) implements CharacterResponse {
        @Override
        public String encode() {
            return "ILS" + intervalMillis;
        }
    }

    /**
     * ILF points : le client arrête de faire remonter la vie et annonce les points regagnés s'il y en a. Sans
     * lui, le cœur continue de monter pendant un combat, jusqu'à la vie max, entre deux mises à jour du serveur.
     */
    record LifeRegenerationStopped(int restoredPoints) implements CharacterResponse {
        @Override
        public String encode() {
            return "ILF" + restoredPoints;
        }
    }

    /** As : fiche complète, dans l'ordre exact attendu par le client 1.29.1. */
    record Characteristics(CharacteristicsSheet sheet) implements CharacterResponse {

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
                    .append(s.allegiance().encode()).append('|')
                    .append(s.life()).append(',').append(s.maxLife()).append('|')
                    .append(s.energy()).append(',').append(s.maxEnergy()).append('|')
                    .append(s.initiative()).append('|')
                    .append(s.prospection()).append('|');
            for (CharacteristicsSheet.Line line : CharacteristicsSheet.Line.values()) {
                int base = s.base(line);
                int equipment = s.equipment(line);
                // base,équipement,dons,bonus|, suivis du total ou, comme dans le Retro, des points de parchemin
                message.append(base).append(',').append(equipment).append(",0,0");
                if (line.withTotal()) {
                    message.append(',').append(base + equipment);
                } else if (s.scrolled(line) > 0) {
                    message.append(',').append(s.scrolled(line));
                }
                message.append('|');
                if (line == CharacteristicsSheet.Line.PHYSICAL_DAMAGE) {
                    message.append("0,0,0,0|"); // maîtrise d'arme
                }
            }
            return message.toString();
        }
    }

    /**
     * nT&lt;porté&gt;|&lt;titre&gt;:&lt;titre&gt;*&lt;paramètre&gt;,… : les titres du personnage pour la fenêtre Titres du client
     * Dofus Retro (format de son module NameCustomization). Le premier nombre d'une entrée est ce que le client
     * renvoie dans nt pour la porter : c'est ici le numéro du titre. 0 : il n'en porte aucun.
     */
    record TitleList(OptionalInt worn, List<TitleEntry> titles) implements CharacterResponse {

        public TitleList {
            Objects.requireNonNull(worn, "worn");
            titles = List.copyOf(titles);
        }

        @Override
        public String encode() {
            return "nT" + worn.orElse(0) + "|" + titles.stream()
                    .map(title -> title.id() + ":" + title.id() + "*" + title.parameter())
                    .collect(Collectors.joining(","));
        }

        /** Un titre qu'il possède, avec le texte qui remplace son « %1 » (vide sinon). */
        public record TitleEntry(int id, String parameter) {

            public TitleEntry {
                Objects.requireNonNull(parameter, "parameter");
            }
        }
    }

    /** SBeffet;sort;valeur : bonus des objets portés sur un sort (portée, coût, relance…), valeur totale. */
    record GearSpellBoost(int effectId, int spellId, int value) implements CharacterResponse {
        @Override
        public String encode() {
            return "SB" + effectId + ';' + spellId + ';' + value;
        }
    }

    /** SF+ : la fenêtre « Oublier un sort » s'ouvre ; le client y montre les sorts de sa classe au-dessus du niveau 1. */
    record SpellForgettingOpened() implements CharacterResponse {
        @Override
        public String encode() {
            return "SF+";
        }
    }
}
