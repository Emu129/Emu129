package fr.emu129.application.service.bot;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.fight.ArrangedFight;
import fr.emu129.domain.monster.MonsterGroup;

/** Retient ce que les bots demandent ; les combats commencent et finissent quand le test le dit. */
final class ScriptedCombats implements BotCombats {

    final List<CharacterId> engaged = new ArrayList<>();
    final List<CharacterId> challenged = new ArrayList<>();
    int championsLevel;
    final List<CharacterId> ready = new ArrayList<>();
    final List<CharacterId> abandoned = new ArrayList<>();
    final List<CharacterId> joined = new ArrayList<>();
    final List<CharacterId> recovered = new ArrayList<>();
    final List<Plea> pleas = new ArrayList<>();
    final List<Call> calls = new ArrayList<>();
    final Map<CharacterId, Integer> health = new HashMap<>();
    final Set<Integer> coveted = new HashSet<>();
    Consumer<CharacterId> onFight = bot -> {
    };

    @Override
    public boolean engage(CharacterId bot) {
        engaged.add(bot);
        onFight.accept(bot);
        return true;
    }

    @Override
    public boolean challenge(CharacterId bot, ArrangedFight fight) {
        challenged.add(bot);
        onFight.accept(bot);
        return true;
    }

    @Override
    public int levelOf(ArrangedFight fight) {
        return championsLevel;
    }

    @Override
    public void ready(CharacterId bot) {
        ready.add(bot);
    }

    @Override
    public void abandon(CharacterId bot) {
        abandoned.add(bot);
    }

    @Override
    public List<Call> callsOn(int mapId) {
        return List.copyOf(calls);
    }

    @Override
    public List<Plea> pleas() {
        return List.copyOf(pleas);
    }

    @Override
    public boolean join(CharacterId bot, Call call) {
        joined.add(bot);
        onFight.accept(bot);
        return true;
    }

    @Override
    public Optional<Call> callOf(CharacterId player) {
        return calls.stream().filter(call -> call.leaderId() == player.value()).findFirst();
    }

    @Override
    public boolean accompany(CharacterId bot, Call call) {
        return join(bot, call);
    }

    @Override
    public int healthOf(CharacterId bot) {
        return health.getOrDefault(bot, 100);
    }

    @Override
    public void recover(CharacterId bot) {
        recovered.add(bot);
        health.remove(bot);
    }

    @Override
    public boolean isCoveted(int mapId, MonsterGroup group) {
        return coveted.contains(group.members().getFirst().monster().id());
    }
}
