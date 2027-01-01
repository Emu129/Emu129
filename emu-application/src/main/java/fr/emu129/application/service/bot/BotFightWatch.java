package fr.emu129.application.service.bot;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;

import fr.emu129.application.port.out.FightNotification;
import fr.emu129.domain.bot.BotAction;
import fr.emu129.domain.bot.BotAnomaly;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.fight.Combatant;
import fr.emu129.domain.fight.FightType;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.fight.SpellCasting;

/** Le combat d'un bot, tel que son client le verrait : ce qui s'y passe est noté, et un combat qui n'avance plus se voit. */
final class BotFightWatch {

    /** Bien plus que le placement, ou que le tour d'un joueur. */
    static final Duration LONGEST_SILENCE = Duration.ofMinutes(3);
    static final int ENDLESS_ROUNDS = 100;

    private final BotWatchman watchman;
    private final CharacterId bot;
    private Instant lastNews = Instant.MAX;
    private String monsters = "";
    private boolean reportedFrozen;
    private boolean reportedEndless;

    BotFightWatch(BotWatchman watchman, CharacterId bot) {
        this.watchman = watchman;
        this.bot = bot;
    }

    synchronized void hear(FightNotification news, Instant now) {
        lastNews = now;
        switch (news) {
            case FightNotification.FightJoined joined -> {
                monsters = "";
                reportedFrozen = false;
                reportedEndless = false;
                note(BotAction.Kind.FIGHT, joined.type().name(), "placement");
            }
            case FightNotification.FightStarted started -> {
                monsters = speciesOf(started.fighters());
                note(BotAction.Kind.FIGHT, monsters, "début, " + started.fighters().size() + " combattants");
            }
            case FightNotification.TurnStarted turn -> startTurn(turn);
            case FightNotification.SpellCast cast -> hear(cast);
            case FightNotification.FightEnded ended -> {
                lastNews = Instant.MAX;
                end(ended);
            }
            case FightNotification.FightLeft _ -> {
                lastNews = Instant.MAX;
                note(BotAction.Kind.FIGHT, monsters, "abandon");
            }
            default -> {
                // Le reste ne dit rien d'utile à qui relit le journal.
            }
        }
    }

    private void note(BotAction.Kind kind, String target, String result) {
        watchman.note(bot, kind, target, result);
    }

    private void startTurn(FightNotification.TurnStarted turn) {
        if (turn.fighterId() == bot.value()) {
            note(BotAction.Kind.TURN, String.valueOf(turn.round()), "à lui de jouer");
        }
        if (turn.round() >= ENDLESS_ROUNDS && !reportedEndless) {
            reportedEndless = true;
            watchman.report(bot, BotAnomaly.Kind.ENDLESS_FIGHT, "monsters:" + monsters,
                    "Un combat contre " + monsters + " dure depuis " + turn.round() + " tours");
        }
    }

    private void hear(FightNotification.SpellCast cast) {
        if (cast.casterId() == bot.value()) {
            note(BotAction.Kind.SPELL, cast.spellId() + " niveau " + cast.spellLevel() + " sur la cellule " + cast.cellId(),
                    cast.kind() + ", " + cast.events().size() + " effets");
        }
        if (cast.kind() != SpellCasting.Kind.CRITICAL_FAILURE) {
            watchman.castSeen(bot, cast.spellId(), cast.spellLevel(), !cast.events().isEmpty());
        }
    }

    private void end(FightNotification.FightEnded ended) {
        ended.results().stream().filter(result -> result.fighter().id() == bot.value()).findFirst().ifPresent(own -> {
            note(BotAction.Kind.FIGHT, monsters, (own.winner() ? "victoire, " : "défaite, ")
                    + BotGains.describe(own.reward()));
            if (ended.type() == FightType.PVM) {
                BotGains.problemWith(own, ended.results()).ifPresent(problem -> watchman.report(bot,
                        BotAnomaly.Kind.INCOHERENT_GAINS, "monsters:" + monsters, "Contre " + monsters + ", " + problem));
                watchman.lessonSeen(bot, monsters, ended.rewarded() && BotGains.lacksExperience(own, ended.results())
                        && ended.results().stream().map(result -> result.fighter().combatant())
                                .filter(Combatant.Monster.class::isInstance).map(Combatant.Monster.class::cast)
                                .anyMatch(watchman::givesExperience));
            }
        });
    }

    /** Il se bat toujours : s'est-il passé quelque chose récemment ? */
    synchronized void check(int mapId, Instant now) {
        if (!reportedFrozen && lastNews.isBefore(now.minus(LONGEST_SILENCE))) {
            reportedFrozen = true;
            watchman.report(bot, BotAnomaly.Kind.FROZEN_FIGHT, "map:" + mapId, "Sur la carte " + mapId
                    + ", un combat " + (monsters.isEmpty() ? "en placement" : "contre " + monsters)
                    + " n'avance plus depuis " + LONGEST_SILENCE.toMinutes() + " minutes");
        }
    }

    /** « Bouftou (101), Boufton blanc (134) », toujours dans le même ordre. */
    private static String speciesOf(List<Fighter> fighters) {
        return fighters.stream().map(Fighter::combatant).filter(Combatant.Monster.class::isInstance)
                .map(Combatant.Monster.class::cast).map(own -> own.monster().name() + " (" + own.monster().id() + ")")
                .distinct().sorted().collect(Collectors.joining(", "));
    }
}
