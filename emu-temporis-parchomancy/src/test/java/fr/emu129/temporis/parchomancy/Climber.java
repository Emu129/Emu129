package fr.emu129.temporis.parchomancy;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import fr.emu129.domain.alignment.Allegiance;
import fr.emu129.domain.alignment.AllegianceView;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.Stats;
import fr.emu129.domain.item.ConditionSubject;
import fr.emu129.domain.item.EquipmentSlot;
import fr.emu129.domain.item.ItemConditions;
import fr.emu129.plugin.api.PluginPlayers;

/** Une joueuse seule : retient ce qui lui arrive. */
final class Climber implements PluginPlayers {

    final List<Integer> started = new ArrayList<>();
    final List<Integer> completed = new ArrayList<>();
    final List<Integer> learned = new ArrayList<>();
    final List<String> told = new ArrayList<>();
    final Map<Integer, Integer> bag = new HashMap<>();
    final Map<EquipmentSlot, Integer> worn = new EnumMap<>(EquipmentSlot.class);
    Stats stats = Stats.NONE;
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
        return bag.getOrDefault(itemTemplateId, 0);
    }

    @Override
    public Map<EquipmentSlot, Integer> equipped(CharacterId character) {
        return worn;
    }

    @Override
    public int level(CharacterId character) {
        return 1;
    }

    @Override
    public int jobLevels(CharacterId character) {
        return 0;
    }

    @Override
    public boolean meets(CharacterId character, ItemConditions conditions) {
        return conditions.isMetBy(new ConditionSubject(1, 1, 1, 0, "Anna", stats, stats, bag.keySet(), Set.copyOf(started),
                Set.copyOf(completed), finished, Set.of(), Map.of(), AllegianceView.of(Allegiance.NEUTRAL)));
    }

    @Override
    public void give(CharacterId character, int itemTemplateId, int quantity) {
        bag.merge(itemTemplateId, quantity, Integer::sum);
    }

    @Override
    public void take(CharacterId character, int itemTemplateId, int quantity) {
        bag.merge(itemTemplateId, -quantity, Integer::sum);
    }

    @Override
    public String nameOf(CharacterId character) {
        return "Anna";
    }

    @Override
    public void teach(CharacterId character, int spellId) {
        learned.add(spellId);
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
