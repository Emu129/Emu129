package fr.emu129.application.port.out;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalLong;

import fr.emu129.domain.alignment.Allegiance;
import fr.emu129.domain.fight.Buff;
import fr.emu129.domain.fight.Fight;
import fr.emu129.domain.fight.FightPlaces;
import fr.emu129.domain.fight.FightRewards;
import fr.emu129.domain.fight.FightTeam;
import fr.emu129.domain.fight.FightType;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.fight.Mark;
import fr.emu129.domain.fight.SpellCasting;
import fr.emu129.domain.fight.TeamOption;
import fr.emu129.domain.fight.challenge.Challenge;
import fr.emu129.domain.spell.SpellAnimation;
import fr.emu129.domain.world.MovementPath;

/** Le déroulement d'un combat, vu par ses combattants et ses spectateurs. */
public sealed interface FightNotification extends GameNotification {

    /**
     * Le joueur entre dans un combat, en phase de placement.
     *
     * @param team            son équipe
     * @param placementMillis temps laissé pour se placer
     * @param type            défi, agression ou combat contre des monstres
     */
    record FightJoined(FightTeam team, FightPlaces places, int placementMillis, FightType type)
            implements FightNotification {
        public FightJoined {
            Objects.requireNonNull(team, "team");
            Objects.requireNonNull(places, "places");
            Objects.requireNonNull(type, "type");
        }
    }

    /** Les combattants du combat, à dessiner sur leurs cellules. */
    record FightersShown(List<Fighter> fighters) implements FightNotification {
        public FightersShown {
            fighters = List.copyOf(fighters);
        }
    }

    /** Un combattant change de cellule pendant le placement. */
    record FighterPlaced(long fighterId, int cellId) implements FightNotification {
    }

    /** Un combattant se déclare prêt, ou ne l'est plus. */
    record FighterReadinessChanged(long fighterId, boolean ready) implements FightNotification {
    }

    /** Fin du placement : les combattants sur leurs cellules, puis l'ordre de jeu. */
    record FightStarted(List<Fighter> fighters, List<Long> order) implements FightNotification {
        public FightStarted {
            fighters = List.copyOf(fighters);
            order = List.copyOf(order);
        }
    }

    /** Le tour d'un combattant commence, dans ce tour de table ; il a tant de temps pour jouer. */
    record TurnStarted(long fighterId, int turnMillis, int round) implements FightNotification {
    }

    /** Le tour d'un combattant s'achève : l'état de chacun suit. */
    record TurnEnded(long fighterId, List<Fighter> fighters) implements FightNotification {
        public TurnEnded {
            fighters = List.copyOf(fighters);
        }
    }

    /** Un combattant se déplace pendant son tour. */
    record FighterMoving(long fighterId, MovementPath path) implements FightNotification {
        public FighterMoving {
            Objects.requireNonNull(path, "path");
        }
    }

    /** Le déplacement est terminé : il a coûté ces PM. */
    record FighterMoved(long fighterId, int movementPointsUsed) implements FightNotification {
    }

    /**
     * Un sort est parti : son animation, puis ce qu'il a fait, dans l'ordre.
     *
     * @param actionPoints PA dépensés par le lanceur
     */
    record SpellCast(long casterId, int spellId, int spellLevel, int cellId, SpellCasting.Kind kind,
                     int actionPoints, List<SpellCasting.Event> events, SpellAnimation animation)
            implements FightNotification {
        public SpellCast {
            Objects.requireNonNull(kind, "kind");
            Objects.requireNonNull(animation, "animation");
            events = List.copyOf(events);
        }
    }

    /** Début ou fin de son tour : ses poisons (ou soins qui durent, poisons de PA) agissent, dans l'ordre. */
    record LastingEffectsTriggered(long fighterId, List<SpellCasting.Event> events) implements FightNotification {
        public LastingEffectsTriggered {
            events = List.copyOf(events);
        }
    }

    /** Un combattant est entré dans un piège : le piège disparaît et lance son sort. */
    record TrapTriggered(SpellCasting.TrapTriggered trap) implements FightNotification {
        public TrapTriggered {
            Objects.requireNonNull(trap, "trap");
        }
    }

    /**
     * Des effets qui duraient s'en vont, au bout de leur durée ou à la mort de leur lanceur : états,
     * invisibilité et apparence se retirent de l'écran.
     *
     * @param buffs les effets partis, dans l'ordre
     */
    record BuffsEnded(List<Fight.EndedBuff> buffs) implements FightNotification {
        public BuffsEnded {
            buffs = List.copyOf(buffs);
        }
    }

    /**
     * Retour en plein combat : les effets qui durent encore, pour les remettre dans la liste de chaque combattant
     * (leurs bonus sont déjà comptés dans ce qu'il voit des combattants).
     */
    record BuffsShown(Map<Long, List<Buff>> buffs) implements FightNotification {
        public BuffsShown {
            buffs = Map.copyOf(buffs);
        }
    }

    /** Retour en plein combat : les glyphes et les pièges déjà au sol ; chacun n'en voit que ce que son camp voit. */
    record MarksShown(List<Mark> marks) implements FightNotification {
        public MarksShown {
            marks = List.copyOf(marks);
        }
    }

    /** Des glyphes arrivés au bout de leur durée s'en vont. */
    record MarksRemoved(List<Mark> marks) implements FightNotification {
        public MarksRemoved {
            marks = List.copyOf(marks);
        }
    }

    /** Un joueur a quitté le jeu en plein combat : ses tours passent tant qu'il n'est pas revenu. */
    record FighterDisconnected(long fighterId, String name, int turnsToComeBack) implements FightNotification {
        public FighterDisconnected {
            Objects.requireNonNull(name, "name");
        }
    }

    /** La cible d'un chasseur de tête l'a battu. */
    record HunterSurvived(String hunterName) implements FightNotification {
        public HunterSurvived {
            Objects.requireNonNull(hunterName, "hunterName");
        }
    }

    /** On ne ressuscite pas un joueur de la cité ennemie. */
    record EnemyRevivalRefused() implements FightNotification {
    }

    /** Le tour d'un joueur déconnecté passe sans lui. */
    record FighterStillAway(String name, int turnsToComeBack) implements FightNotification {
        public FighterStillAway {
            Objects.requireNonNull(name, "name");
        }
    }

    /** Un joueur déconnecté est revenu dans le combat. */
    record FighterBack(String name) implements FightNotification {
        public FighterBack {
            Objects.requireNonNull(name, "name");
        }
    }

    /** Un joueur déconnecté n'est pas revenu à temps : il est hors de combat. */
    record FighterAbandoned(long fighterId, String name) implements FightNotification {
        public FighterAbandoned {
            Objects.requireNonNull(name, "name");
        }
    }

    /** Taclé en voulant quitter le contact d'un ennemi : il perd ses PM restants. */
    record FighterTackled(long fighterId, int movementPointsLost) implements FightNotification {
    }

    /**
     * Fin du combat : le tableau des résultats.
     *
     * @param initiatorId celui qui a lancé le combat
     * @param starBonus   bonus en pour cent des étoiles du groupe vaincu (0 sans étoile)
     * @param rounds      nombre de tours joués
     * @param harvest     ce qu'a récolté le percepteur de la carte ; vide sans percepteur
     * @param rewarded    faux si ce combat ne devait rapporter ni expérience ni kamas
     */
    record FightEnded(long durationMillis, int starBonus, int rounds, long initiatorId, FightType type,
                      List<FightResult> results, Optional<FightResult> harvest, boolean rewarded) implements FightNotification {
        public FightEnded {
            Objects.requireNonNull(type, "type");
            results = List.copyOf(results);
            Objects.requireNonNull(harvest, "harvest");
        }
    }

    /** Un challenge du combat, montré au début : son numéro, sa cible éventuelle, son bonus. */
    record ChallengeShown(Challenge challenge) implements FightNotification {
        public ChallengeShown {
            Objects.requireNonNull(challenge, "challenge");
        }
    }

    /**
     * Un challenge à réussir contre un gardien de donjon pour obtenir un succès.
     *
     * @param challengeId numéro du challenge dans le client
     */
    record TrialShown(int challengeId, OptionalLong target, int achievementId) implements FightNotification {
        public TrialShown {
            Objects.requireNonNull(target, "target");
        }
    }

    /** La cible d'un challenge, marquée sur sa cellule. */
    record ChallengeTargetShown(long fighterId, int cellId) implements FightNotification {
    }

    /** Un challenge vient d'être réussi ou raté. */
    record ChallengeResolved(int challengeId, boolean succeeded) implements FightNotification {
    }

    /**
     * Une ligne du tableau de fin de combat.
     *
     * @param experienceFloor   pour un joueur, expérience du début de son niveau (0 pour un monstre)
     * @param experienceCeiling pour un joueur, expérience du niveau suivant (0 pour un monstre)
     * @param experienceLocked  vrai pour un joueur qui a verrouillé son expérience
     * @param reward            ce qu'il a gagné (rien pour un perdant ou un monstre)
     * @param honour            dans une agression, ce qu'elle change à son honneur
     */
    record FightResult(Fighter fighter, boolean winner, long experienceFloor, long experience,
                       long experienceCeiling, boolean experienceLocked, FightRewards.Reward reward,
                       Optional<HonourResult> honour) {

        public FightResult {
            Objects.requireNonNull(fighter, "fighter");
            Objects.requireNonNull(reward, "reward");
            Objects.requireNonNull(honour, "honour");
        }
    }

    /**
     * Honneur et déshonneur d'un joueur après une agression.
     *
     * @param honourWon   honneur gagné, négatif s'il en a perdu
     * @param disgraceWon déshonneur gagné, négatif s'il en a racheté
     */
    record HonourResult(Allegiance after, int honourWon, int disgraceWon) {
        public HonourResult {
            Objects.requireNonNull(after, "after");
        }
    }

    /** Le joueur quitte le combat sans attendre sa fin (fuite). */
    record FightLeft() implements FightNotification {
    }

    /** Le joueur commence à regarder un combat, sans y prendre part. */
    record FightWatched(FightType type) implements FightNotification {
        public FightWatched {
            Objects.requireNonNull(type, "type");
        }
    }

    /** Un spectateur arrive dans le combat. */
    record SpectatorArrived(String name) implements FightNotification {
        public SpectatorArrived {
            Objects.requireNonNull(name, "name");
        }
    }

    /** Le combat est ouvert ou fermé aux spectateurs. */
    record SpectatorsAllowed(boolean allowed) implements FightNotification {
    }

    /** Le meneur de l'équipe a changé une option ; seule son équipe reçoit ce message. */
    record TeamOptionChanged(TeamOption option, boolean enabled) implements FightNotification {
        public TeamOptionChanged {
            Objects.requireNonNull(option, "option");
        }
    }

    /** Un combattant montre une case à son équipe. */
    record CellPointed(long fighterId, int cellId) implements FightNotification {
    }

    /** Un joueur abandonne le combat en cours : il tombe et quitte le combat. */
    record FighterFled(long fighterId, String name) implements FightNotification {
    }
}
