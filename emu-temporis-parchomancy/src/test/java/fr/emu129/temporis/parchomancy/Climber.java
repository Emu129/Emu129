package fr.emu129.temporis.parchomancy;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.plugin.api.PluginPlayers;

/** Une joueuse seule : retient ce qui lui arrive. */
final class Climber implements PluginPlayers {

    final List<Integer> started = new ArrayList<>();
    final List<Integer> completed = new ArrayList<>();
    final List<String> told = new ArrayList<>();
    Set<Integer> finished = Set.of();
    int lifePercent = 100;

    @Override
    public Set<Integer> startedQuests(CharacterId character) {
        return Set.copyOf(started);
    }

    @Override
    public Set<Integer> finishedQuests(CharacterId character) {
        return finished;
    }

    @Override
    public int carried(CharacterId character, int itemTemplateId) {
        return 0;
    }

    @Override
    public String nameOf(CharacterId character) {
        return "Anna";
    }

    @Override
    public void startQuest(CharacterId character, int questId) {
        started.add(questId);
    }

    @Override
    public void completeObjective(CharacterId character, int objectiveId) {
        completed.add(objectiveId);
    }

    @Override
    public boolean hurt(CharacterId character, int percent) {
        lifePercent = Math.max(1, lifePercent - percent);
        return lifePercent > 1;
    }

    @Override
    public void tell(CharacterId character, String text) {
        told.add(text);
    }

    @Override
    public void announce(String text) {
        throw new UnsupportedOperationException();
    }
}
