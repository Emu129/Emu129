package fr.emu129.domain.npc;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalInt;
import java.util.function.Consumer;

import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.monster.ArrangedFight;
import fr.emu129.domain.monster.SummonedMonster;
import fr.emu129.domain.world.MapPosition;

/** Ce que déclenche une réponse choisie dans un dialogue. */
public sealed interface AnswerAction {

    /** Ce que la réponse apporte au joueur, avant de poursuivre le dialogue ou de le laisser partir. */
    sealed interface Gift extends AnswerAction {
    }

    /** Le PNJ enchaîne sur une autre question. */
    record AskQuestion(int questionId) implements AnswerAction {
    }

    /** Une voyante enchaîne sur la question de la première vision qui se vérifie ; si aucune, le dialogue se ferme. */
    record Foretell(List<Vision> visions) implements AnswerAction {

        public Foretell {
            visions = List.copyOf(visions);
        }
    }

    /** Le joueur est envoyé ailleurs (porte, passeur, entrée de donjon…). */
    record Teleport(MapPosition destination) implements AnswerAction {

        public Teleport {
            Objects.requireNonNull(destination, "destination");
        }
    }

    /** Le joueur est envoyé au pied de la statue de sa classe. */
    record GoToClassStatue(Place place) implements AnswerAction {

        public enum Place {
            INCARNAM,
            ASTRUB
        }

        public GoToClassStatue {
            Objects.requireNonNull(place, "place");
        }
    }

    /** Le dialogue se ferme. */
    record EndDialog() implements AnswerAction {
    }

    /** Le PNJ donne des objets ; le dialogue continue avec l'effet suivant. */
    record GiveItem(int templateId, int quantity) implements Gift {

        public GiveItem {
            if (quantity <= 0) {
                throw new IllegalArgumentException("Quantity must be positive: " + quantity);
            }
        }
    }

    /** Le joueur met cet objet de son sac, s'il le peut ; le dialogue continue avec l'effet suivant. */
    record WearItem(int templateId) implements Gift {
    }

    /** Le PNJ donne au hasard un seul de ces lots ; le dialogue continue avec l'effet suivant. */
    record GiveOneOf(List<GiveItem> lots) implements Gift {

        public GiveOneOf {
            lots = List.copyOf(lots);
            if (lots.isEmpty()) {
                throw new IllegalArgumentException("No lot to draw");
            }
        }
    }

    /** Félix Nowel désigne au joueur un voleur à punir ; le dialogue continue avec l'effet suivant. */
    record AssignGiftMission() implements Gift {
    }

    /** Le joueur rend à Félix Nowel la caisse volée, contre un cadeau ; le dialogue continue avec l'effet suivant. */
    record ReturnCrate() implements Gift {
    }

    /** Le PNJ donne des kamas ; le dialogue continue avec l'effet suivant. */
    record GiveKamas(long amount) implements Gift {

        public GiveKamas {
            if (amount <= 0) {
                throw new IllegalArgumentException("Amount must be positive: " + amount);
            }
        }
    }

    /**
     * Le joueur change d'allure.
     *
     * @param gfxId dessin qu'il prend ; 0 pour retrouver le sien
     */
    record ChangeLook(int gfxId) implements Gift {

        public ChangeLook {
            if (gfxId < 0) {
                throw new IllegalArgumentException("Invalid look: " + gfxId);
            }
        }
    }

    /**
     * Le joueur tente sa chance. S'il gagne, il empoche son gain et la réponse continue avec l'effet suivant.
     *
     * @param oneIn        il gagne une fois sur ce nombre
     * @param prize        kamas gagnés
     * @param lostQuestion ce que lui dit le PNJ quand il perd
     */
    record Gamble(int oneIn, long prize, int lostQuestion) implements AnswerAction {

        public Gamble {
            if (oneIn <= 0 || prize < 0) {
                throw new IllegalArgumentException("Invalid gamble: 1 in " + oneIn + " for " + prize);
            }
        }
    }

    /** Le joueur commence une partie de ce jeu ; le dialogue se ferme. */
    record PlayMinigame(Minigame game) implements AnswerAction {

        public PlayMinigame {
            Objects.requireNonNull(game, "game");
        }
    }

    /** Le joueur fait tourner la roue de cette cagnotte ; le dialogue se ferme. */
    record SpinWheel(Jackpot jackpot) implements AnswerAction {

        public SpinWheel {
            Objects.requireNonNull(jackpot, "jackpot");
        }
    }

    /** Le banquier ouvre le coffre du joueur ; le dialogue se ferme. */
    record OpenBank() implements AnswerAction {
    }

    /** Le PNJ lance ces monstres contre le joueur ; le dialogue se ferme et le combat commence. */
    record StartFight(ArrangedFight fight) implements AnswerAction {
        public StartFight {
            Objects.requireNonNull(fight, "fight");
        }

        public StartFight(List<SummonedMonster> monsters) {
            this(new ArrangedFight(monsters));
        }

        public StartFight(int monsterId, int grade) {
            this(List.of(new SummonedMonster(monsterId, grade)));
        }
    }

    /** Le maître de métier apprend ce métier au joueur, s'il le peut, avant les autres effets de la réponse. */
    record LearnJob(int jobId) implements AnswerAction {
        public LearnJob {
            if (jobId <= 0) {
                throw new IllegalArgumentException("Invalid job id: " + jobId);
            }
        }
    }

    /** Le PNJ apprend un sort au joueur, s'il ne le connaît pas ; le dialogue continue avec l'effet suivant. */
    record LearnSpell(int spellId) implements Gift {
        public LearnSpell {
            if (spellId <= 0) {
                throw new IllegalArgumentException("Invalid spell id: " + spellId);
            }
        }
    }

    /** Le PNJ apprend au joueur un sort qui dépend de sa classe ; le dialogue continue avec l'effet suivant. */
    record LearnBreedSpell(Map<Integer, Integer> spellIdsByBreed) implements Gift {
        public LearnBreedSpell {
            spellIdsByBreed = Map.copyOf(spellIdsByBreed);
        }
    }

    /** Le PNJ cherche une cible à traquer pour le joueur ; le dialogue continue avec l'effet suivant. */
    record StartHunt() implements Gift {
    }

    /** Le joueur peut de nouveau répartir ses points ; le dialogue continue avec l'effet suivant. */
    record Reset(Kind kind) implements Gift {

        public Reset {
            Objects.requireNonNull(kind, "kind");
        }

        public enum Kind {
            /** Toutes ses caractéristiques reviennent à zéro, parchemins compris. */
            CHARACTERISTICS,
            /** Ses caractéristiques redescendent à 101 : ce qu'il a investi au-dessus lui est rendu. */
            HIGH_CHARACTERISTICS,
            /** Tous les sorts de sa classe reviennent au niveau 1. */
            SPELLS
        }
    }

    /** Le joueur choisit un sort à oublier, et ne paie le prix de la réponse qu'alors ; le dialogue se ferme. */
    record ForgetSpell() implements AnswerAction {
    }

    /** Le prêtre commence la cérémonie de ceux qui se tiennent devant l'autel ; le dialogue se ferme. */
    record Marry() implements AnswerAction {
    }

    /** Le mariage du joueur est défait ; le dialogue continue avec l'effet suivant. */
    record Divorce() implements Gift {
    }

    /**
     * Le prisonnier demande sa sortie au gardien, qui le renvoie à son point de sauvegarde ; le dialogue se ferme.
     *
     * @param bail il paie sa caution, sans attendre la fin de sa peine
     */
    record LeavePrison(boolean bail) implements AnswerAction {
    }

    /** Le joueur rejoint ce camp, ou redevient neutre ; le dialogue continue avec l'effet suivant. */
    record JoinAlignment(Alignment alignment) implements Gift {
        public JoinAlignment {
            Objects.requireNonNull(alignment, "alignment");
        }
    }

    /** Son niveau d'alignement monte jusque-là, s'il est de ce camp ; le dialogue continue avec l'effet suivant. */
    record RaiseAlignment(Alignment alignment, int level) implements Gift {
        public RaiseAlignment {
            Objects.requireNonNull(alignment, "alignment");
            if (level <= 0) {
                throw new IllegalArgumentException("Level must be positive: " + level);
            }
        }
    }

    /** Il quitte son ordre et redevient une simple recrue de sa cité ; le dialogue continue avec l'effet suivant. */
    record LeaveOrder() implements Gift {
    }

    /** Le PNJ donne de l'expérience ; le dialogue continue avec l'effet suivant. */
    record GiveExperience(long amount) implements Gift {
        public GiveExperience {
            if (amount <= 0) {
                throw new IllegalArgumentException("Amount must be positive: " + amount);
            }
        }
    }

    /** Le joueur commence cette quête, s'il ne l'a jamais commencée ; le dialogue continue. */
    record StartQuest(int questId) implements Gift {
    }

    /** Le joueur commence la première de ces quêtes qu'il n'a jamais commencée ; le dialogue continue. */
    record StartNextQuest(List<Integer> questIds) implements Gift {
        public StartNextQuest {
            questIds = List.copyOf(questIds);
        }
    }

    /** Sa quête en cours passe à cette étape : il vient de choisir un autre chemin ; le dialogue continue. */
    record MoveToStep(int stepId) implements Gift {
    }

    /** La boussole du joueur pointe vers cette carte ; le dialogue continue. */
    record PointCompass(int mapId) implements Gift {
    }

    /**
     * Le PNJ prend des kamas et des objets avant de rendre son service. Au joueur qui n'a pas de quoi payer, ou qui a
     * déjà ce qu'il viendrait chercher, il répond autre chose et rien d'autre ne se passe.
     *
     * @param kamas           kamas pris au joueur
     * @param items           objets pris ou seulement montrés
     * @param unlessOwned     objet qui, déjà possédé, fait refuser le joueur ; vide pour aucun
     * @param refusedQuestion ce que le PNJ répond en cas de refus ; vide pour prévenir le joueur et fermer le dialogue
     * @param ownCurrency     nombre de pièces qu'il prend en plus dans la monnaie propre à ce PNJ
     */
    record Pay(long kamas, List<DialogPassage.RequiredItem> items, OptionalInt unlessOwned,
               OptionalInt refusedQuestion, int ownCurrency) implements AnswerAction {
        public Pay {
            items = List.copyOf(items);
            Objects.requireNonNull(unlessOwned, "unlessOwned");
            Objects.requireNonNull(refusedQuestion, "refusedQuestion");
            if (kamas < 0) {
                throw new IllegalArgumentException("Cost cannot be negative: " + kamas);
            }
        }

        public Pay(long kamas, List<DialogPassage.RequiredItem> items, OptionalInt unlessOwned,
                   OptionalInt refusedQuestion) {
            this(kamas, items, unlessOwned, refusedQuestion, 0);
        }

        /** Ce prix pour un joueur de ce niveau. */
        public Pay forLevel(Level level) {
            return new Pay(kamas, items.stream().filter(item -> item.fromLevel() <= level.value()).toList(), unlessOwned,
                    refusedQuestion, ownCurrency);
        }

        /** Ce prix chez un PNJ dont la monnaie est cet objet. */
        public Pay in(int currencyItemId) {
            if (ownCurrency == 0) {
                return this;
            }
            List<DialogPassage.RequiredItem> all = new ArrayList<>(items);
            all.add(new DialogPassage.RequiredItem(currencyItemId, ownCurrency, true));
            return new Pay(kamas, all, unlessOwned, refusedQuestion);
        }
    }

    /** Le joueur donne à ce PNJ les pierres d'âme que ses quêtes en cours lui destinent ; le dialogue continue. */
    record HandOverSouls(int npcTemplateId) implements Gift {
    }

    /** Le PNJ prend le fragment de Dofus plein d'âmes (ou le bouclier) et remplit ses objectifs ; le dialogue continue. */
    record HandOverSoulVessel() implements Gift {
    }

    /** Ce qu'un module de gameplay fait quand le joueur choisit cette réponse ; le dialogue continue. */
    record Custom(Consumer<CharacterId> effect) implements Gift {
        public Custom {
            Objects.requireNonNull(effect, "effect");
        }
    }

    /** Cet objectif de quête est rempli, si le joueur en est là ; le dialogue continue. */
    record CompleteObjective(int objectiveId) implements Gift {
    }
}
