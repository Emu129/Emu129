package fr.emu129.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Proxy;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.sqlite.SQLiteDataSource;

import fr.emu129.application.port.out.ItemTemplateRepository;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.bot.BotProfile;
import fr.emu129.domain.character.BaseCharacteristics;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Characteristic;
import fr.emu129.domain.character.Color;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.character.SpellSlot;
import fr.emu129.domain.character.Spellbook;
import fr.emu129.domain.item.EquipmentSlot;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemId;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.job.CharacterJob;
import fr.emu129.domain.job.CharacterJobs;
import fr.emu129.domain.quest.QuestProgress;
import fr.emu129.domain.world.MapPosition;

class JdbcBotRepositoryTest {

    private static final CharacterId BOT = new CharacterId(CharacterId.FIRST_BOT);
    private static final ItemTemplate HAT = new ItemTemplate(10, "Coiffe", 16, ItemSuperType.HAT, 1, 1, 1, List.of());
    private static final Item WORN = new Item(new ItemId(CharacterId.FIRST_BOT), HAT, 1, Optional.of(EquipmentSlot.HAT),
            List.of(ItemEffect.fixed(125, 12), ItemEffect.signature(ItemEffect.CRAFTED_BY, "Un, deux")));

    @TempDir
    Path directory;

    private JdbcClient jdbc;
    private JdbcBotRepository bots;

    @BeforeEach
    void migrateDatabase() {
        SQLiteDataSource dataSource = new SQLiteDataSource();
        dataSource.setUrl("jdbc:sqlite:" + directory.resolve("save.db"));
        TestSave.create(dataSource);
        jdbc = JdbcClient.create(dataSource);
        // Il ne demande aux modèles que ceux qu'il a trouvés : inutile de créer tout un monde.
        ItemTemplateRepository templates = (ItemTemplateRepository) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[] {ItemTemplateRepository.class}, (proxy, method, arguments) -> Map.of(HAT.id(), HAT));
        bots = new JdbcBotRepository(jdbc, templates);
    }

    private static BotProfile profile() {
        return new BotProfile(new PlayerCharacter(BOT, new AccountId(BOT.value()), new CharacterName("Automate"), Breed.CRA,
                Gender.FEMALE, new Level(30), new Progress(1234, 5, 6),
                new Colors(Color.of(0xFF0000), Color.DEFAULT, Color.of(3)), Kamas.ZERO, new MapPosition(7411, 311),
                BaseCharacteristics.of(Map.of(Characteristic.AGILITY, 90, Characteristic.VITALITY, 60))),
                new Inventory(List.of(WORN)), new Spellbook(List.of(new SpellSlot(161, 5, 1), new SpellSlot(169, 1, 2))),
                new CharacterJobs(List.of(CharacterJob.learned(28), CharacterJob.learned(2).at(30, 9_000))));
    }

    @Test
    void everythingComesBackAsItWasLeft() {
        bots.add(profile());
        assertThat(bots.findAll()).singleElement().usingRecursiveComparison().isEqualTo(profile());
    }

    @Test
    void whatTheyGainAndLoseIsKept() {
        bots.add(profile());
        PlayerCharacter richer = profile().character().withKamas(new Kamas(900)).movedTo(new MapPosition(1, 2))
                .withLifeLost(3);
        bots.updateCharacter(richer);
        bots.updateSpellbook(BOT, new Spellbook(List.of(new SpellSlot(161, 6, 1))));
        Item loot = new Item(new ItemId(CharacterId.FIRST_BOT + 1), HAT, 4, Optional.empty(), List.of());
        bots.saveItem(BOT, loot);
        bots.saveItem(BOT, new Item(loot.id(), HAT, 3, Optional.empty(), List.of()));
        bots.deleteItem(WORN.id());
        bots.saveJob(BOT, CharacterJob.learned(28).at(2, 60), 0);

        BotProfile saved = bots.findAll().getFirst();
        assertThat(saved.character()).isEqualTo(richer);
        assertThat(saved.spellbook().slots()).containsExactly(new SpellSlot(161, 6, 1));
        assertThat(saved.jobs().all()).containsExactly(CharacterJob.learned(28).at(2, 60),
                CharacterJob.learned(2).at(30, 9_000));
        assertThat(saved.inventory().items()).singleElement().extracting(Item::quantity).isEqualTo(3);
    }

    @Test
    void theirQuestsAreKeptApartAndLeaveWithThem() {
        JdbcCharacterQuestRepository quests = JdbcCharacterQuestRepository.ofBots(jdbc);
        QuestProgress started = new QuestProgress(20531, 205201, Set.of(), false);
        bots.add(profile());
        quests.save(BOT, started);
        QuestProgress finished = started.finishedOn(Instant.ofEpochMilli(5_000));
        quests.save(BOT, finished);
        assertThat(quests.load(BOT)).containsExactly(finished);
        assertThat(new JdbcCharacterQuestRepository(jdbc).load(BOT)).isEmpty();
        assertThat(quests.forget(BOT, 20531)).isTrue();
        quests.save(BOT, started);
        bots.removeAll();
        assertThat(quests.load(BOT)).isEmpty();
    }

    @Test
    void theWholePopulationCanBeForgotten() {
        bots.add(profile());
        bots.removeAll();
        assertThat(bots.findAll()).isEmpty();
        assertThat(jdbc.sql("SELECT COUNT(*) FROM bot_items").query(Integer.class).single()).isZero();
    }

    @Test
    void anItemMissingFromTheWorldDoesNotLoseTheBot() {
        bots.add(profile());
        jdbc.sql("UPDATE bot_items SET template_id = 99").update();
        assertThat(bots.findAll()).singleElement().satisfies(bot ->
                assertThat(bot.inventory().items()).isEmpty());
    }
}
