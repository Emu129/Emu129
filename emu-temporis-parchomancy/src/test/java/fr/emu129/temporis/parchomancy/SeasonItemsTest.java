package fr.emu129.temporis.parchomancy;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.bot.BotTower;
import fr.emu129.domain.fight.AddedMap;
import fr.emu129.domain.fight.ArrangedFight;
import fr.emu129.domain.fight.MonsterScript;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.item.ItemUse;
import fr.emu129.domain.item.UseAction;
import fr.emu129.domain.item.UseRule;
import fr.emu129.domain.monster.DropCondition;
import fr.emu129.domain.monster.MonsterGradeStats;
import fr.emu129.domain.monster.MonsterLoot;
import fr.emu129.domain.monster.MonsterTemplate;
import fr.emu129.domain.npc.NpcAnswer;
import fr.emu129.domain.npc.NpcBarter;
import fr.emu129.domain.npc.NpcQuestion;
import fr.emu129.domain.npc.NpcSpawn;
import fr.emu129.domain.npc.NpcTemplate;
import fr.emu129.domain.npc.NpcTokenSale;
import fr.emu129.domain.quest.Quest;
import fr.emu129.domain.scene.ExitGuard;
import fr.emu129.domain.scene.NpcVeil;
import fr.emu129.domain.scene.StepWatcher;
import fr.emu129.domain.scene.Teleporter;
import fr.emu129.domain.scene.TouchWatcher;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.plugin.api.PluginMonsters;
import fr.emu129.plugin.api.PluginSettings;
import fr.emu129.plugin.api.PluginWorld;

/** Ce que font les objets de la saison qu'on utilise, et d'où ils viennent. */
class SeasonItemsTest {

    private static final int COOKIE = 20513;
    private static final int HORN = 20514;

    private final SeasonItems items = SeasonItems.read(TowerFloor.readAll());
    private final Map<Integer, ItemTemplate> templates = new HashMap<>();
    private final Map<Integer, ItemUse> uses = new HashMap<>();

    SeasonItemsTest() {
        items.install(new Items());
    }

    @Test
    void aCookieGivesLifeBackToItsOwnerOnly() {
        assertThat(uses.get(COOKIE).actions()).containsExactly(new UseAction.RestoreLife(50, 50));
        assertThat(templates.get(COOKIE).effects()).contains(ItemEffect.fixed(ItemEffect.BOUND, 0));
    }

    @Test
    void aHornCallsThePartyFromNearbyEveryFiveMinutes() {
        assertThat(uses.get(HORN).actions()).containsExactly(new UseAction.RallyParty(50, 300));
        assertThat(templates.get(HORN).effects()).containsExactly(ItemEffect.fixed(ItemEffect.BOUND, 0));
    }

    @Test
    void whoeverHasNoCookieAlwaysReceivesOne() {
        assertThat(dropsWith(Map.of())).containsExactly(
                new MonsterLoot.Drop(COOKIE, 100, 0, 0, new DropCondition.FirstCopy(), Set.of()));
        assertThat(dropsWith(Map.of("cookie-drop", "50"))).extracting(MonsterLoot.Drop::percent).containsExactly(50.0);
    }

    @Test
    void aPageGivesAScrollOfItsRarity() {
        assertThat(uses.get(20503).actions()).containsExactly(new UseAction.GiveOneOf(SpellScrolls.read()
                .hiddenInPages("legendary").stream().collect(Collectors.toMap(scroll -> scroll, scroll -> 1))));
    }

    @Test
    void theClientOffersToUseThem() {
        assertThat(items.texts().lines()).filteredOn(line -> line.contains("u: true"))
                .extracting(line -> line.substring(4, 9)).containsExactly("20500", "20501", "20502", "20503",
                "20506", "20513", "20514", "20526", "20527", "20528", "20577");
    }

    private List<MonsterLoot.Drop> dropsWith(Map<String, String> settings) {
        List<MonsterLoot.Drop> drops = new ArrayList<>();
        items.drop(new PluginMonsters() {
            @Override
            public void add(MonsterTemplate monster, List<MonsterGradeStats> grades) {
                throw new UnsupportedOperationException();
            }

            @Override
            public void place(MapPosition position, ArrangedFight fight) {
                throw new UnsupportedOperationException();
            }

            @Override
            public void script(int monsterId, MonsterScript script) {
                throw new UnsupportedOperationException();
            }

            @Override
            public void addDrop(int monsterId, MonsterLoot.Drop drop) {
                throw new AssertionError("unexpected drop of " + monsterId);
            }

            @Override
            public void removeDrops(Collection<Integer> itemTemplateIds) {
                throw new UnsupportedOperationException();
            }

            @Override
            public void addDropToAll(MonsterLoot.Drop drop) {
                drops.add(drop);
            }
        }, new PluginSettings(settings));
        return drops;
    }

    /** N'accepte que des objets. */
    private final class Items implements PluginWorld {

        @Override
        public void openToBots(BotTower tower) {
            throw new UnsupportedOperationException();
        }
        @Override
        public void addItem(ItemTemplate item, List<UseAction> useActions) {
            templates.put(item.id(), item);
            uses.put(item.id(), ItemUse.of(item, item.effects(), useActions));
        }

        @Override
        public void addWorth(int itemId, long kamas) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void addUseRule(int itemId, UseRule rule) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void addNpc(NpcTemplate npc) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void removeNpc(MapPosition position) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void placeNpc(NpcSpawn spawn) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void addBarters(int npcTemplateId, List<NpcBarter> barters) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void addTokenSales(int npcTemplateId, List<NpcTokenSale> sales) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void addQuestion(NpcQuestion question) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void addQuestion(int id, Supplier<NpcQuestion> question) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void addAnswer(NpcAnswer answer) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void addQuest(Quest quest) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void addExit(Teleporter exit) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void guardExit(MapPosition location, ExitGuard guard) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void watchSteps(int mapId, StepWatcher watcher) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void watchTouch(MapPosition object, TouchWatcher watcher) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void veilNpc(int npcTemplateId, NpcVeil veil) {
            // Sans objet ici.
        }

        @Override
        public void addMap(AddedMap map) {
            throw new UnsupportedOperationException();
        }
    }
}
