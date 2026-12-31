package fr.emu129.temporis.parchomancy;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import fr.emu129.domain.fight.ArrangedFight;
import fr.emu129.domain.fight.MonsterScript;
import fr.emu129.domain.monster.MonsterGradeStats;
import fr.emu129.domain.monster.MonsterLoot;
import fr.emu129.domain.monster.MonsterTemplate;
import fr.emu129.domain.npc.AnswerAction;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.plugin.api.PluginMonsters;
import fr.emu129.plugin.api.PluginSettings;
import fr.emu129.plugin.api.PluginWorld;

/** Les pages tombent aux taux du serveur, et chacune cache un sort de sa rareté. */
class LostPagesTest {

    private static final int COMMON_PAGE = 20500;

    private final SpellScrolls scrolls = SpellScrolls.read();
    private final LostPages pages = new LostPages(scrolls);

    private List<MonsterLoot.Drop> dropsWith(Map<String, String> settings) {
        List<MonsterLoot.Drop> drops = new ArrayList<>();
        pages.install(new PluginMonsters() {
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

    @Test
    void theServerChoosesHowOftenPagesFall() {
        assertThat(dropsWith(Map.of())).containsExactly(new MonsterLoot.Drop(COMMON_PAGE, 4, 0, 0),
                new MonsterLoot.Drop(20501, 1.5, 0, 0), new MonsterLoot.Drop(20502, 0.5, 0, 0),
                new MonsterLoot.Drop(20503, 0.05, 0, 0));
        assertThat(dropsWith(Map.of("page-drop-legendary", "2.5"))).last()
                .isEqualTo(new MonsterLoot.Drop(20503, 2.5, 0, 0));
    }

    private Map<Integer, Long> worthsWith(Map<String, String> settings) {
        Map<Integer, Long> worths = new HashMap<>();
        pages.price((PluginWorld) Proxy.newProxyInstance(PluginWorld.class.getClassLoader(),
                new Class<?>[] {PluginWorld.class}, (world, method, arguments) -> {
                    assertThat(method.getName()).isEqualTo("addWorth");
                    return worths.put((Integer) arguments[0], (Long) arguments[1]) == null ? null : worths;
                }), new PluginSettings(settings));
        return worths;
    }

    @Test
    void theRarerThePageTheMoreItIsWorthAndAScrollIsWorthTwiceItsPage() {
        assertThat(worthsWith(Map.of())).hasSize(4 + 83).containsEntry(COMMON_PAGE, 500L)
                .containsEntry(20501, 1_500L).containsEntry(20502, 5_000L).containsEntry(20503, 50_000L)
                .containsEntry(20600, 1_000L);
        assertThat(worthsWith(Map.of("page-worth-common", "800"))).containsEntry(COMMON_PAGE, 800L)
                .containsEntry(20600, 1_600L);
    }

    @Test
    void mordTakesThePageAndDrawsAScrollOfItsRarity() {
        List<AnswerAction> identified = pages.identify("common");

        assertThat(identified).hasSize(2);
        assertThat(((AnswerAction.Pay) identified.getFirst()).items()).singleElement().satisfies(price -> {
            assertThat(price.templateId()).isEqualTo(COMMON_PAGE);
            assertThat(price.consumed()).isTrue();
        });
        assertThat(((AnswerAction.GiveOneOf) identified.getLast()).lots())
                .extracting(AnswerAction.GiveItem::templateId).hasSize(44).contains(20600, 20611, 20643).doesNotContain(20612);
    }

    @Test
    void everyScrollOfThePagesComesFromOneRarity() {
        assertThat(List.of("common", "rare", "epic", "legendary")).flatExtracting(scrolls::hiddenInPages).hasSize(80)
                .doesNotHaveDuplicates().doesNotContain(20631, 20632, 20633);
        assertThatIllegalArgumentException().isThrownBy(() -> pages.identify("mythic")).withMessageContaining("mythic");
    }
}
