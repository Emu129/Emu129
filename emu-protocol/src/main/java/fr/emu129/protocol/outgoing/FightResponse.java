package fr.emu129.protocol.outgoing;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalLong;

import fr.emu129.protocol.codec.PathCodec;

/** Le déroulement d'un combat. */
public sealed interface FightResponse extends ServerMessage {

    /**
     * GJK : le client passe en mode combat, phase de placement. Champs : état (2 = placement), bouton
     * d'abandon, défi, spectateur, temps de placement en millisecondes, type de combat (0 = défi, 1 = agression,
     * 4 = contre des monstres).
     */
    record FightJoined(int placementMillis, int fightType) implements FightResponse {

        private static final int PLACEMENT_STATE = 2;
        public static final int MONSTER_FIGHT = 4;

        public FightJoined(int placementMillis) {
            this(placementMillis, MONSTER_FIGHT);
        }

        @Override
        public String encode() {
            return "GJK" + PLACEMENT_STATE + "|0|1|0|" + placementMillis + '|' + fightType;
        }
    }

    /** GJK : le joueur entre dans un combat déjà commencé, en spectateur (quatrième champ). */
    record FightWatched(int fightType) implements FightResponse {
        @Override
        public String encode() {
            return "GJK2|0|0|1|0|" + fightType;
        }
    }

    /**
     * GP : cellules de placement des deux équipes (2 caractères par cellule), puis celle du joueur (0 ou 1).
     */
    record FightPlaces(List<Integer> firstTeam, List<Integer> secondTeam, int team) implements FightResponse {

        public FightPlaces {
            firstTeam = List.copyOf(firstTeam);
            secondTeam = List.copyOf(secondTeam);
        }

        @Override
        public String encode() {
            StringBuilder message = new StringBuilder("GP");
            firstTeam.forEach(cell -> message.append(PathCodec.encodeCell(cell)));
            message.append('|');
            secondTeam.forEach(cell -> message.append(PathCodec.encodeCell(cell)));
            return message.append('|').append(team).toString();
        }
    }

    /** GIC|id;cellule;1|… : combattants posés sur leurs cellules. */
    record FightersPlaced(List<FighterCell> fighters) implements FightResponse {

        public FightersPlaced {
            fighters = List.copyOf(fighters);
        }

        @Override
        public String encode() {
            StringBuilder message = new StringBuilder("GIC|");
            fighters.forEach(fighter -> message.append(fighter.id()).append(';').append(fighter.cellId())
                    .append(";1|"));
            return message.toString();
        }

        public record FighterCell(long id, int cellId) {
        }
    }

    /** GR : un combattant est prêt (1) ou ne l'est plus (0) pendant le placement. */
    record FighterReady(long fighterId, boolean ready) implements FightResponse {
        @Override
        public String encode() {
            return "GR" + (ready ? '1' : '0') + fighterId;
        }
    }

    /** GS : fin du placement, le combat commence. */
    record FightStarted() implements FightResponse {
        @Override
        public String encode() {
            return "GS";
        }
    }

    /** GTL|id|id… : ordre de jeu. */
    record TurnOrder(List<Long> fighterIds) implements FightResponse {

        public TurnOrder {
            fighterIds = List.copyOf(fighterIds);
        }

        @Override
        public String encode() {
            StringBuilder message = new StringBuilder("GTL");
            fighterIds.forEach(id -> message.append('|').append(id));
            return message.toString();
        }
    }

    /** GTM|id;0;vie;PA;PM;cellule;;vie max|… (un combattant hors de combat : id;1). */
    record FightersState(List<FighterState> fighters) implements FightResponse {

        public FightersState {
            fighters = List.copyOf(fighters);
        }

        @Override
        public String encode() {
            StringBuilder message = new StringBuilder("GTM");
            for (FighterState fighter : fighters) {
                message.append('|').append(fighter.id()).append(';');
                if (fighter.dead()) {
                    message.append('1');
                } else {
                    message.append("0;").append(fighter.life()).append(';').append(fighter.actionPoints())
                            .append(';').append(fighter.movementPoints()).append(';').append(fighter.cellId())
                            .append(";;").append(fighter.maxLife());
                }
            }
            return message.toString();
        }

        public record FighterState(long id, boolean dead, int life, int actionPoints, int movementPoints,
                                   int cellId, int maxLife) {
        }
    }

    /** GTS id|temps|tour de table : début du tour de ce combattant, qui a tant de millisecondes pour jouer. */
    record TurnStarted(long fighterId, int turnMillis, int round) implements FightResponse {
        @Override
        public String encode() {
            return "GTS" + fighterId + '|' + turnMillis + '|' + round;
        }
    }

    /** GTF id : fin du tour de ce combattant. */
    record TurnEnded(long fighterId) implements FightResponse {
        @Override
        public String encode() {
            return "GTF" + fighterId;
        }
    }

    /** GTR id : le client doit confirmer (GT) qu'il a affiché la fin de ce tour. */
    record TurnReady(long fighterId) implements FightResponse {
        @Override
        public String encode() {
            return "GTR" + fighterId;
        }
    }

    /** GAS id : une action de ce combattant commence (le client bloque les autres en attendant). */
    record FightActionStarted(long fighterId) implements FightResponse {
        @Override
        public String encode() {
            return "GAS" + fighterId;
        }
    }

    /** GA;129;id;id,-n : le combattant a dépensé n PM. */
    record MovementPointsUsed(long fighterId, int used) implements FightResponse {
        @Override
        public String encode() {
            return "GA;129;" + fighterId + ';' + fighterId + ",-" + used;
        }
    }

    /** GAF2|id : l'action en cours de ce combattant est terminée. */
    record FightActionFinished(long fighterId) implements FightResponse {
        @Override
        public String encode() {
            return "GAF2|" + fighterId;
        }
    }

    /** GAF0|id : le sort de ce combattant a fini de s'appliquer. */
    record SpellActionFinished(long fighterId) implements FightResponse {
        @Override
        public String encode() {
            return "GAF0|" + fighterId;
        }
    }

    /**
     * GA;300;lanceur;sort,cellule,dessin,niveau,paramètres du dessin : un sort part, le client joue son
     * animation (aucune pour le dessin -1).
     */
    record SpellCastShown(long casterId, int spellId, int cellId, int spriteId, int spellLevel, String spriteInfos)
            implements FightResponse {
        public SpellCastShown {
            Objects.requireNonNull(spriteInfos, "spriteInfos");
        }

        @Override
        public String encode() {
            return "GA;300;" + casterId + ';' + spellId + ',' + cellId + ',' + spriteId + ',' + spellLevel + ','
                    + spriteInfos;
        }
    }

    /** GA;301;lanceur;sort : coup critique. */
    record CriticalHit(long casterId, int spellId) implements FightResponse {
        @Override
        public String encode() {
            return "GA;301;" + casterId + ';' + spellId;
        }
    }

    /** GA;302;lanceur;sort : échec critique, le sort ne fait rien. */
    record CriticalFailure(long casterId, int spellId) implements FightResponse {
        @Override
        public String encode() {
            return "GA;302;" + casterId + ';' + spellId;
        }
    }

    /** GA;303;lanceur;cellule : un coup d'arme (ou à mains nues) part vers cette cellule. */
    record CloseCombatShown(long casterId, int cellId) implements FightResponse {
        @Override
        public String encode() {
            return "GA;303;" + casterId + ';' + cellId;
        }
    }

    /** GA;304;lanceur; : coup critique sur un coup d'arme. */
    record CloseCombatCriticalHit(long casterId) implements FightResponse {
        @Override
        public String encode() {
            return "GA;304;" + casterId + ';';
        }
    }

    /** GA;305;lanceur; : échec critique sur un coup d'arme, qui ne fait rien et termine le tour. */
    record CloseCombatCriticalFailure(long casterId) implements FightResponse {
        @Override
        public String encode() {
            return "GA;305;" + casterId + ';';
        }
    }

    /**
     * GA;100;source;cible,±n[,élément] : la cible gagne (+) ou perd (-) n points de vie. L'élément, ajouté par
     * Dofus Retro, donne la couleur des dégâts dans le chat ; le client 1.29 d'origine l'ignore.
     *
     * @param element 0 neutre, 1 terre, 2 feu, 3 eau, 4 air
     */
    record LifeChanged(long sourceId, long targetId, int delta, Optional<Integer> element) implements FightResponse {
        @Override
        public String encode() {
            return "GA;100;" + sourceId + ';' + targetId + ',' + (delta >= 0 ? "+" : "") + delta
                    + element.map(id -> "," + id).orElse("");
        }
    }

    /** GA;103;source;cible : la cible tombe. */
    record FighterDied(long sourceId, long targetId) implements FightResponse {
        @Override
        public String encode() {
            return "GA;103;" + sourceId + ';' + targetId;
        }
    }

    /** GA;102;id;id,-n : le combattant a dépensé n PA. */
    record ActionPointsUsed(long fighterId, int used) implements FightResponse {
        @Override
        public String encode() {
            return "GA;102;" + fighterId + ';' + fighterId + ",-" + used;
        }
    }

    /**
     * GA;effet;source;cible,±n,tours : une valeur de la cible change pour tant de tours (PA, PM, portée,
     * caractéristique, résistance…), sous le numéro d'effet du sort.
     */
    record StatChanged(int effectId, long sourceId, long targetId, int value, int turns) implements FightResponse {
        @Override
        public String encode() {
            return "GA;" + effectId + ';' + sourceId + ';' + targetId + ',' + value + ',' + turns;
        }
    }

    /** GA;308 (PA) ou GA;309 (PM);source;cible,n : la cible esquive n points d'un retrait. */
    record PointsDodged(boolean actionPoints, long sourceId, long targetId, int amount) implements FightResponse {
        @Override
        public String encode() {
            return "GA;" + (actionPoints ? "308;" : "309;") + sourceId + ';' + targetId + ',' + amount;
        }
    }

    /** GA;950;source;cible,état,1 (ou 0) : la cible entre dans un état (ou en sort). */
    record StateChanged(long sourceId, long targetId, int stateId, boolean active) implements FightResponse {
        @Override
        public String encode() {
            return "GA;950;" + sourceId + ';' + targetId + ',' + stateId + ',' + (active ? 1 : 0);
        }
    }

    /** GA;132;source;cible : désenvoûtement, la cible perd ses effets qui duraient. */
    record BuffsRemoved(long sourceId, long targetId) implements FightResponse {
        @Override
        public String encode() {
            return "GA;132;" + sourceId + ';' + targetId;
        }
    }

    /** GA;140;source;cible : la cible passera son prochain tour. */
    record TurnSkipped(long sourceId, long targetId) implements FightResponse {
        @Override
        public String encode() {
            return "GA;140;" + sourceId + ';' + targetId;
        }
    }

    /** GA;105;cible;cible,n : une armure de la cible réduit le coup de n. */
    record DamageReduced(long targetId, int amount) implements FightResponse {
        @Override
        public String encode() {
            return "GA;105;" + targetId + ';' + targetId + ',' + amount;
        }
    }

    /**
     * GIEeffet;cible;p1;p2;p3;p4;tours;sort : un effet qui dure s'affiche sur la cible (dans la liste de ses
     * effets, au survol). Un paramètre vide quand l'effet n'en a pas.
     */
    record BuffShown(int effectId, long targetId, String param1, String param2, String param3, int turns,
                     int spellId) implements FightResponse {
        public BuffShown {
            Objects.requireNonNull(param1, "param1");
            Objects.requireNonNull(param2, "param2");
            Objects.requireNonNull(param3, "param3");
        }

        @Override
        public String encode() {
            return "GIE" + effectId + ';' + targetId + ';' + param1 + ';' + param2 + ';' + param3 + ";;" + turns + ';'
                    + spellId;
        }
    }

    /** GA;5;source;cible,cellule : la cible glisse jusqu'à cette cellule (poussée, attirance). */
    record FighterSlid(long sourceId, long targetId, int cellId) implements FightResponse {
        @Override
        public String encode() {
            return "GA;5;" + sourceId + ';' + targetId + ',' + cellId;
        }
    }

    /** GA;4;source;cible,cellule : la cible apparaît sur cette cellule (téléportation, échange de places). */
    record FighterTeleported(long sourceId, long targetId, int cellId) implements FightResponse {
        @Override
        public String encode() {
            return "GA;4;" + sourceId + ';' + targetId + ',' + cellId;
        }
    }

    /** GA;181;lanceur;+combattant : une invocation entre dans le combat (entrée comme dans GM). */
    record FighterSummoned(long summonerId, ActorView summon) implements FightResponse {
        public FighterSummoned {
            Objects.requireNonNull(summon, "summon");
        }

        @Override
        public String encode() {
            StringBuilder message = new StringBuilder("GA;181;").append(summonerId).append(";+");
            summon.appendTo(message);
            return message.toString();
        }
    }

    /** GDZ|+cellule;taille;couleur (ou |-) : une zone de piège ou de glyphe apparaît (ou disparaît) au sol. */
    record ZoneMarked(boolean added, int cellId, int size, int color) implements FightResponse {
        @Override
        public String encode() {
            return "GDZ|" + (added ? '+' : '-') + cellId + ';' + size + ';' + color;
        }
    }

    /** GDCcellule;dessin;calques : la mine d'un piège se plante sur sa cellule ; GDCcellule seule la retire. */
    record TrapMine(boolean added, int cellId) implements FightResponse {
        /** Une cellule qui ne porte que l'objet de la mine, et le masque des calques qu'elle remplace. */
        private static final String MINE = ";Haaaaaaaaz3005;";

        @Override
        public String encode() {
            return "GDC" + cellId + (added ? MINE : "");
        }
    }

    /** GA;999;source;message : le client ne lit ce message qu'une fois montrées les actions déjà reçues. */
    record Queued(long sourceId, FightResponse message) implements FightResponse {
        public Queued {
            Objects.requireNonNull(message, "message");
        }

        @Override
        public String encode() {
            return "GA;999;" + sourceId + ';' + message.encode();
        }
    }

    /** GA;306;cible;sort,cellule,0,niveau,1,lanceur : la cible déclenche un piège. */
    record TrapTriggered(long targetId, int spellId, int cellId, int spellLevel, long casterId)
            implements FightResponse {
        @Override
        public String encode() {
            return "GA;306;" + targetId + ';' + spellId + ',' + cellId + ",0," + spellLevel + ",1," + casterId;
        }
    }

    /**
     * GA;149;source;cible,apparence de base,nouvelle apparence,tours : la cible change d'apparence pour tant de
     * tours (de retour à celle de base : tours 0).
     */
    record AppearanceChanged(long sourceId, long targetId, int defaultGfxId, int gfxId, int turns)
            implements FightResponse {
        @Override
        public String encode() {
            return "GA;149;" + sourceId + ';' + targetId + ',' + defaultGfxId + ',' + gfxId + ',' + turns;
        }
    }

    /**
     * GA;effet;source;cible,valeur : les PA (101 en moins, 111 en plus) ou PM (127 en moins, 128 en plus)
     * affichés de la cible changent, sans nouvel effet dans sa liste.
     */
    record PointsChanged(int effectId, long sourceId, long targetId, int value) implements FightResponse {
        @Override
        public String encode() {
            return "GA;" + effectId + ';' + sourceId + ';' + targetId + ',' + value;
        }
    }

    /** GA;150;source;cible,tours : la cible devient invisible pour tant de tours (0 : de nouveau visible). */
    record Invisibility(long sourceId, long targetId, int turns) implements FightResponse {
        @Override
        public String encode() {
            return "GA;150;" + sourceId + ';' + targetId + ',' + turns;
        }
    }

    /** GA;50;porteur;porté : le porteur soulève la cible. */
    record FighterCarried(long carrierId, long carriedId) implements FightResponse {
        @Override
        public String encode() {
            return "GA;50;" + carrierId + ';' + carriedId;
        }
    }

    /** GA;51;porteur;cellule : le porteur jette celui qu'il porte sur cette cellule. */
    record FighterThrown(long carrierId, int cellId) implements FightResponse {
        @Override
        public String encode() {
            return "GA;51;" + carrierId + ';' + cellId;
        }
    }

    /** GA;104;id;id : le combattant est taclé et reste sur place. */
    record FighterTackled(long fighterId) implements FightResponse {
        @Override
        public String encode() {
            return "GA;104;" + fighterId + ';' + fighterId;
        }
    }

    /**
     * Gd : un challenge du combat. « numéro;cible montrée (1/0);cible;bonus d'expérience;bonus d'équipe;bonus de
     * butin;bonus d'équipe ». Le client affiche son nom et sa description d'après le lang.
     */
    record FightChallengeShown(int challengeId, OptionalLong targetId, int experienceBonus, int dropBonus)
            implements FightResponse {

        public FightChallengeShown {
            Objects.requireNonNull(targetId, "targetId");
        }

        @Override
        public String encode() {
            return "Gd" + challengeId + ';' + (targetId.isPresent() ? '1' : '0') + ';'
                    + (targetId.isPresent() ? String.valueOf(targetId.getAsLong()) : "") + ';'
                    + experienceBonus + ";0;" + dropBonus + ";0";
        }
    }

    /**
     * Gd : un challenge de succès contre un gardien de donjon, comme dans le client Retro : « numéro;cible montrée
     * (1/0);cible;2;0;succès ». La catégorie 2 est celle des challenges de succès ; il n'a pas de bonus.
     */
    record FightTrialShown(int challengeId, OptionalLong targetId, int achievementId) implements FightResponse {

        public FightTrialShown {
            Objects.requireNonNull(targetId, "targetId");
        }

        @Override
        public String encode() {
            return "Gd" + challengeId + ';' + (targetId.isPresent() ? '1' : '0') + ';'
                    + (targetId.isPresent() ? String.valueOf(targetId.getAsLong()) : "") + ";2;0;" + achievementId;
        }
    }

    /** GdOK (réussi) ou GdKO (raté) suivi du numéro du challenge. */
    record FightChallengeResolved(int challengeId, boolean succeeded) implements FightResponse {
        @Override
        public String encode() {
            return (succeeded ? "GdOK" : "GdKO") + challengeId;
        }
    }

    /** Gf : un drapeau sur la cible d'un challenge ou sur une case montrée par un allié, « combattant|cellule ». */
    record ChallengeTargetShown(long fighterId, int cellId) implements FightResponse {
        @Override
        public String encode() {
            return "Gf" + fighterId + '|' + cellId;
        }
    }

    /**
     * GE : tableau de fin de combat. En-tête « durée;bonus;tours|initiateur|0| », puis une entrée par combattant :
     * 2 (gagnant) ou 0 (perdant);id;nom;niveau;hors de combat;expérience du niveau;expérience;expérience du
     * niveau suivant;gains (expérience, guilde, monture, objets « modèle~quantité » séparés par des virgules,
     * kamas), puis l'apparence, le multiplicateur d'expérience (toujours 1) et 1 si son expérience est verrouillée.
     * Un monstre est nommé par son numéro. L'entrée 5 est ce qu'a récolté le percepteur de la carte.
     */
    record FightEnded(long durationMillis, int starBonus, int rounds, long initiatorId, List<FightResultLine> lines,
                      Optional<FightResultLine> harvest) implements FightResponse {

        private static final char WINNER = '2';
        private static final char LOSER = '0';
        private static final char HARVESTER = '5';

        public FightEnded {
            lines = List.copyOf(lines);
            Objects.requireNonNull(harvest, "harvest");
        }

        /** Sans percepteur sur la carte. */
        public FightEnded(long durationMillis, int starBonus, int rounds, long initiatorId,
                          List<FightResultLine> lines) {
            this(durationMillis, starBonus, rounds, initiatorId, lines, Optional.empty());
        }

        @Override
        public String encode() {
            StringBuilder message = new StringBuilder("GE").append(durationMillis).append(';').append(starBonus)
                    .append(';').append(rounds).append('|')
                    .append(initiatorId).append("|0|");
            lines.forEach(line -> append(message, line.winner() ? WINNER : LOSER, line));
            harvest.ifPresent(line -> append(message, HARVESTER, line));
            return message.toString();
        }

        private static void append(StringBuilder message, char code, FightResultLine line) {
            message.append(code).append(';').append(line.id()).append(';')
                    .append(line.name()).append(';').append(line.level()).append(';')
                    .append(line.dead() ? '1' : '0').append(';').append(line.experienceFloor()).append(';')
                    .append(line.experience()).append(';').append(line.experienceCeiling());
            if (line.winner()) {
                message.append(';').append(line.earnsExperience() ? String.valueOf(line.experienceWon()) : "")
                        .append(';')
                        .append(line.guildExperience() > 0 ? String.valueOf(line.guildExperience()) : "")
                        .append(';')
                        .append(line.mountExperience() > 0 ? String.valueOf(line.mountExperience()) : "")
                        .append(';').append(line.items()).append(';')
                        .append(line.kamasWon() > 0 ? String.valueOf(line.kamasWon()) : "");
            } else {
                message.append(";;;;;");
            }
            message.append(';').append(line.gfxId()).append(";1;").append(line.experienceLocked() ? '1' : '0')
                    .append('|');
        }

        /** @param items objets gagnés, « modèle~quantité » séparés par des virgules, vide sans objet */
        public record FightResultLine(boolean winner, long id, String name, int level, boolean dead,
                                      long experienceFloor, long experience, long experienceCeiling,
                                      long experienceWon, long guildExperience, long mountExperience,
                                      String items, long kamasWon,
                                      int gfxId, boolean experienceLocked) {
            public FightResultLine {
                Objects.requireNonNull(name, "name");
                Objects.requireNonNull(items, "items");
            }

            /** Un joueur voit son gain même nul (EMU129-445) ; un monstre ou un percepteur n'a pas de niveau à gagner. */
            private boolean earnsExperience() {
                return experienceWon > 0 || experienceCeiling > 0;
            }

            /** Sans rien pour la guilde. */
            public FightResultLine(boolean winner, long id, String name, int level, boolean dead,
                                   long experienceFloor, long experience, long experienceCeiling,
                                   long experienceWon, long mountExperience, String items, long kamasWon, int gfxId,
                                   boolean experienceLocked) {
                this(winner, id, name, level, dead, experienceFloor, experience, experienceCeiling, experienceWon,
                        0, mountExperience, items, kamasWon, gfxId, experienceLocked);
            }
        }
    }

    /**
     * GE d'une agression : en-tête « durée;bonus;tours|initiateur|1| », puis une entrée par combattant : 2 (gagnant) ou
     * 0 (perdant);id;nom;niveau;hors de combat;honneur du grade;honneur;honneur du grade suivant;honneur
     * gagné;grade;déshonneur;déshonneur gagné;objets;kamas;expérience du niveau;expérience;expérience du niveau
     * suivant;expérience gagnée;apparence;1;expérience verrouillée;alignement.
     */
    record AggressionEnded(long durationMillis, int rounds, long initiatorId, List<Line> lines)
            implements FightResponse {

        public AggressionEnded {
            lines = List.copyOf(lines);
        }

        @Override
        public String encode() {
            StringBuilder message = new StringBuilder("GE").append(durationMillis).append(";0;").append(rounds)
                    .append('|').append(initiatorId).append("|1|");
            for (Line line : lines) {
                message.append(line.winner() ? '2' : '0').append(';').append(line.id()).append(';')
                        .append(line.name()).append(';').append(line.level()).append(';')
                        .append(line.dead() ? '1' : '0').append(';').append(line.honourFloor()).append(';')
                        .append(line.honour()).append(';').append(line.honourCeiling()).append(';')
                        .append(line.honourWon()).append(';').append(line.grade()).append(';')
                        .append(line.disgrace()).append(';').append(line.disgraceWon()).append(';')
                        .append(line.items()).append(';').append(line.kamasWon()).append(';')
                        .append(line.experienceFloor()).append(';').append(line.experience()).append(';')
                        .append(line.experienceCeiling()).append(';').append(line.experienceWon()).append(';')
                        .append(line.gfxId()).append(";1;")
                        .append(line.experienceLocked() ? '1' : '0').append(';').append(line.alignment()).append('|');
            }
            return message.toString();
        }

        /**
         * @param grade 0 pour un neutre, dont le client ne montre pas l'honneur
         * @param items objets gagnés, « modèle~quantité » séparés par des virgules
         */
        public record Line(boolean winner, long id, String name, int level, boolean dead, int honourFloor, int honour,
                           int honourCeiling, int honourWon, int grade, int disgrace, int disgraceWon,
                           String items, long kamasWon,
                           long experienceFloor, long experience, long experienceCeiling, long experienceWon,
                           int gfxId, boolean experienceLocked, int alignment) {
            public Line {
                Objects.requireNonNull(name, "name");
                Objects.requireNonNull(items, "items");
            }
        }
    }

    /** GV : le joueur quitte le combat avant la fin ; le client revient hors combat. */
    record FightLeft() implements FightResponse {
        @Override
        public String encode() {
            return "GV";
        }
    }
}
