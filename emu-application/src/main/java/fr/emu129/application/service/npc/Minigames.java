package fr.emu129.application.service.npc;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.concurrent.ConcurrentHashMap;

import fr.emu129.application.port.in.game.TeleportResult;
import fr.emu129.application.port.in.game.TeleportUseCase;
import fr.emu129.application.port.in.npc.DialogStep;
import fr.emu129.application.port.out.JackpotRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.item.Gifts;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.npc.Jackpot;
import fr.emu129.domain.npc.Minigame;

/**
 * Parties en cours à la foire du Trool. Le client joue le scénario et annonce son résultat : seul celui d'une partie
 * payée, encore en cours, sur la carte où elle se joue, rapporte un lot. La roue à cagnotte est tirée ici.
 */
public final class Minigames {

    private final PresenceRegistry presence;
    private final TeleportUseCase teleport;
    private final Gifts gifts;
    private final JackpotRepository jackpots;
    private final Map<CharacterId, Round> rounds = new ConcurrentHashMap<>();

    public Minigames(PresenceRegistry presence, TeleportUseCase teleport, Gifts gifts, JackpotRepository jackpots) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.teleport = Objects.requireNonNull(teleport, "teleport");
        this.gifts = Objects.requireNonNull(gifts, "gifts");
        this.jackpots = Objects.requireNonNull(jackpots, "jackpots");
    }

    /** Emmène le joueur là où se joue la partie, s'il le faut, et la commence. */
    DialogStep start(CharacterId characterId, Minigame game) {
        leave(characterId);
        Optional<TeleportResult.Teleported> arrival = game.arena().flatMap(arena -> goTo(characterId, arena));
        return begin(characterId, game, 0, OptionalInt.empty(), arrival);
    }

    /**
     * Fait tourner la roue. Une partie perdue grossit la cagnotte ; une partie gagnée la vide, et le joueur la reçoit
     * quand la roue s'arrête.
     *
     * @param won ce qu'a décidé le tirage
     */
    DialogStep spin(CharacterId characterId, Jackpot jackpot, boolean won) {
        leave(characterId);
        long prize = 0;
        synchronized (jackpots) {
            long kamas = amountOf(jackpot);
            if (won) {
                prize = kamas;
            }
            jackpots.save(jackpot.answerId(), won ? jackpot.startKamas() : kamas + jackpot.increase());
        }
        Minigame wheel = new Minigame(won ? jackpot.wonScenarioId() : jackpot.lostScenarioId(), Optional.empty(),
                Optional.empty(), List.of());
        return begin(characterId, wheel, prize, OptionalInt.of(jackpot.finalCellId()), Optional.empty());
    }

    private DialogStep begin(CharacterId characterId, Minigame game, long kamasWon, OptionalInt finalCell,
                             Optional<TeleportResult.Teleported> arrival) {
        return presence.find(characterId).<DialogStep>map(player -> {
            rounds.put(characterId, new Round(game, player.mapId(), kamasWon, finalCell));
            return new DialogStep.ScenarioRequested(game.scenarioId(), arrival);
        }).orElseGet(DialogStep.Ended::new);
    }

    /** Ce que contient la cagnotte en ce moment. */
    long amountOf(Jackpot jackpot) {
        return jackpots.find(jackpot.answerId()).orElse(jackpot.startKamas());
    }

    /**
     * Le scénario est terminé.
     *
     * @param outcome résultat annoncé par le client
     * @return la carte où revient le joueur ; vide s'il reste là où il est
     */
    Optional<TeleportResult.Teleported> finish(CharacterId characterId, int outcome) {
        Round round = rounds.remove(characterId);
        if (round == null) {
            return Optional.empty();
        }
        payJackpot(characterId, round);
        Optional<OnlinePlayer> player = presence.find(characterId).filter(found -> found.mapId() == round.mapId());
        if (player.isEmpty()) {
            return Optional.empty();
        }
        round.game().prizesFor(outcome).forEach(prize ->
                gifts.giveItem(characterId, prize.itemTemplateId(), prize.quantity(), false));
        round.finalCell().ifPresent(cell -> presence.place(player.get().standingAt(
                new MapPosition(round.mapId(), cell), player.get().orientation())));
        return round.game().exit().flatMap(exit -> goTo(characterId, exit));
    }

    /** Le joueur s'en va sans finir : il ne doit pas rester dans l'arène, et la cagnotte gagnée lui revient. */
    void leave(CharacterId characterId) {
        Round round = rounds.remove(characterId);
        if (round != null) {
            payJackpot(characterId, round);
            presence.find(characterId).filter(player -> player.mapId() == round.mapId())
                    .flatMap(player -> round.game().exit())
                    .ifPresent(exit -> goTo(characterId, exit));
        }
    }

    private void payJackpot(CharacterId characterId, Round round) {
        if (round.kamasWon() > 0) {
            gifts.giveKamas(characterId, round.kamasWon());
        }
    }

    private Optional<TeleportResult.Teleported> goTo(CharacterId characterId, MapPosition position) {
        return teleport.teleport(characterId, position.mapId(), OptionalInt.of(position.cellId()))
                instanceof TeleportResult.Teleported teleported ? Optional.of(teleported) : Optional.empty();
    }

    /** @param mapId carte où se joue la partie */
    private record Round(Minigame game, int mapId, long kamasWon, OptionalInt finalCell) {
    }
}
