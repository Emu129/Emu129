package fr.emu129.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import javax.sql.DataSource;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.sqlite.SQLiteConfig;
import org.sqlite.SQLiteDataSource;

import fr.emu129.domain.account.Account;
import fr.emu129.domain.account.AccountDraft;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.account.PasswordHash;
import fr.emu129.domain.account.SecretChallenge;
import fr.emu129.domain.account.Username;
import fr.emu129.domain.bank.Bank;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterDraft;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.item.EquipmentSlot;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemDraft;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.mount.MountId;
import fr.emu129.domain.npc.AnswerAction;

/** Modèles d'objets de la base monde et objets des personnages dans la sauvegarde, sur de vraies bases SQLite. */
class JdbcInventoryRepositoryTest {

    /** Identifiants hors de ceux du client, pour ne pas croiser le contenu des migrations. */
    private static final int HAT = 990_001;
    private static final int BREAD = 990_002;
    private static final int TYPE_HAT = 9901;
    private static final int TYPE_BREAD = 9902;

    @TempDir
    static Path worldDirectory;

    @TempDir
    Path saveDirectory;

    private static JdbcTemplate world;
    private static JdbcItemTemplateRepository templates;
    private JdbcInventoryRepository inventories;
    private JdbcCharacterRepository characters;
    private JdbcBankRepository banks;
    private JdbcMountBagRepository mountBags;
    private JdbcClient saveJdbc;
    private JdbcAccountRepository accounts;
    private PlayerCharacter owner;

    private static DataSource sqlite(Path file) {
        SQLiteConfig config = new SQLiteConfig();
        config.enforceForeignKeys(true);
        SQLiteDataSource dataSource = new SQLiteDataSource(config);
        dataSource.setUrl("jdbc:sqlite:" + file);
        return dataSource;
    }

    @BeforeAll
    static void migrateWorld() {
        DataSource dataSource = sqlite(worldDirectory.resolve("world.db"));
        Flyway.configure().dataSource(dataSource).locations("classpath:db/world").load().migrate();
        world = new JdbcTemplate(dataSource);
        world.update("INSERT INTO item_types (id, super_type_id, name) VALUES (?, 10, 'Chapeau test'), "
                + "(?, 16, 'Pain test')", TYPE_HAT, TYPE_BREAD);
        world.update("INSERT INTO item_templates (id, type_id, name, level, weight, price) VALUES "
                + "(?, ?, 'Coiffe d''essai', 12, 5, 100), (?, ?, 'Pain d''essai', 1, 1, 2)",
                HAT, TYPE_HAT, BREAD, TYPE_BREAD);
        world.update("INSERT INTO item_template_effects (template_id, position, effect_id, min_value, max_value) "
                + "VALUES (?, 0, 125, 10, 20), (?, 1, 118, 1, 5)", HAT, HAT);
        int answer = world.queryForObject("SELECT MIN(id) FROM dialog_answers", Integer.class);
        world.update("INSERT INTO dialog_answer_rewards (answer_id, position, item_template_id, quantity, kamas) "
                + "VALUES (?, 0, ?, 3, NULL), (?, 1, NULL, NULL, 500)", answer, BREAD, answer);
        templates = new JdbcItemTemplateRepository(world);
    }

    @BeforeEach
    void migrateSave() {
        DataSource dataSource = sqlite(saveDirectory.resolve("save.db"));
        Flyway.configure().dataSource(dataSource).locations("classpath:db/save/sqlite").load().migrate();
        JdbcClient jdbc = JdbcClient.create(dataSource);
        inventories = new JdbcInventoryRepository(jdbc, templates);
        characters = new JdbcCharacterRepository(jdbc);
        banks = new JdbcBankRepository(jdbc, templates);
        mountBags = new JdbcMountBagRepository(jdbc, templates);
        saveJdbc = jdbc;
        accounts = new JdbcAccountRepository(jdbc);
        Account account = accounts.add(new AccountDraft(new Username("admin"),
                new PasswordHash("hash"), "Admin", new SecretChallenge("Q ?", "A"), 0));
        owner = characters.add(new CharacterDraft(account.id(), new CharacterName("Porteur"), Breed.IOP, Gender.MALE,
                new Level(20), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO, new MapPosition(7411, 311)));
    }

    @Test
    void readsTemplatesWithTheirFamilyAndEffects() {
        ItemTemplate hat = templates.findById(HAT).orElseThrow();

        assertThat(hat).isEqualTo(new ItemTemplate(HAT, "Coiffe d'essai", TYPE_HAT, ItemSuperType.HAT, 12, 5, 100,
                List.of(new ItemEffect(125, 10, 20), new ItemEffect(118, 1, 5))));
        assertThat(templates.findById(BREAD).orElseThrow().superType()).isEqualTo(ItemSuperType.FOOD);
        assertThat(templates.findById(1_234_567)).isEmpty();
    }

    @Test
    void merchantsSellTheirStallInOrder() {
        world.update("INSERT INTO npc_sales (npc_template_id, position, item_template_id) "
                + "SELECT MIN(id), 1000, ? FROM npc_templates", BREAD);
        world.update("INSERT INTO npc_sales (npc_template_id, position, item_template_id) "
                + "SELECT MIN(id), 1001, ? FROM npc_templates", HAT);
        int npc = world.queryForObject("SELECT MIN(id) FROM npc_templates", Integer.class);

        assertThat(templates.findSoldBy(npc)).extracting(ItemTemplate::id).endsWith(BREAD, HAT);
        assertThat(templates.findSoldBy(npc).getLast().price()).isEqualTo(100);
        assertThat(templates.findSoldBy(-5)).isEmpty();
        Integer merchants = world.queryForObject("SELECT COUNT(DISTINCT npc_template_id) FROM npc_sales "
                + "WHERE position < 1000", Integer.class);
        assertThat(merchants).isGreaterThan(20);
    }

    @Test
    void storesItemsAndTheirChanges() {
        ItemTemplate hat = templates.findById(HAT).orElseThrow();
        Item worn = inventories.add(owner.id(), new ItemDraft(hat, 1, Optional.of(EquipmentSlot.HAT),
                List.of(ItemEffect.fixed(125, 17), ItemEffect.fixed(118, 3))));
        Item bread = inventories.add(owner.id(), new ItemDraft(templates.findById(BREAD).orElseThrow(), 4,
                Optional.empty(), List.of()));

        assertThat(inventories.load(owner.id()).items()).containsExactly(worn, bread);

        inventories.updateQuantity(bread.id(), 9);
        inventories.move(worn.id(), Optional.empty());
        assertThat(inventories.load(owner.id()).items()).extracting(Item::quantity, Item::slot)
                .containsExactly(tuple(1, Optional.empty()),
                        tuple(9, Optional.empty()));

        inventories.delete(worn.id());
        assertThat(inventories.load(owner.id()).items()).containsExactly(
                new Item(bread.id(), bread.template(), 9, Optional.empty(), List.of()));
    }

    @Test
    void replacesTheEffectsOfAnItem() {
        Item worn = inventories.add(owner.id(), new ItemDraft(templates.findById(HAT).orElseThrow(), 1,
                Optional.of(EquipmentSlot.HAT), List.of(ItemEffect.fixed(125, 17), ItemEffect.fixed(118, 3))));
        List<ItemEffect> alive = List.of(ItemEffect.fixed(125, 17), ItemEffect.fixed(970, 9234),
                ItemEffect.fixed(971, 0), ItemEffect.fixed(808, 29_000_000));

        inventories.updateEffects(worn.id(), alive);

        assertThat(inventories.load(owner.id()).find(worn.id()).orElseThrow().effects()).isEqualTo(alive);
    }

    @Test
    void obvijevanTemplatesNameTheItemTypeTheyLike() {
        assertThat(templates.findById(9234).orElseThrow().effects()).contains(ItemEffect.fixed(973, 16));
        assertThat(templates.findById(9233).orElseThrow().effects()).contains(ItemEffect.fixed(973, 17));
        assertThat(templates.findById(9256).orElseThrow().effects()).contains(ItemEffect.fixed(973, 9));
    }

    @Test
    void deletingTheCharacterDeletesItsItems() {
        inventories.add(owner.id(), new ItemDraft(templates.findById(HAT).orElseThrow(), 1, Optional.empty(),
                List.of(ItemEffect.fixed(125, 10))));

        characters.remove(owner.id());

        assertThat(inventories.load(owner.id()).items()).isEmpty();
    }

    @Test
    void keepsKamas() {
        characters.updateKamas(owner.id(), new Kamas(12_345));

        assertThat(characters.findById(owner.id()).orElseThrow().kamas()).isEqualTo(new Kamas(12_345));
    }

    @Test
    void dialogRewardsComeBeforeTheOtherEffects() {
        int answer = world.queryForObject("SELECT MIN(id) FROM dialog_answers", Integer.class);

        assertThat(new JdbcNpcRepository(world).findAnswer(answer).orElseThrow().actions())
                .startsWith(new AnswerAction.GiveItem(BREAD, 3), new AnswerAction.GiveKamas(500));
    }

    @Test
    void storesWhatEachMountCarries() {
        saveJdbc.sql("""
                INSERT INTO mounts (id, character_id, model_id, name, gender, level, place)
                VALUES (1, ?, 3, 'Fulgur', 0, 1, 'EQUIPPED'), (2, ?, 3, 'Foudre', 0, 1, 'CERTIFICATE')""")
                .params(owner.id().value(), owner.id().value()).update();
        ItemTemplate hat = templates.findById(HAT).orElseThrow();
        ItemTemplate bread = templates.findById(BREAD).orElseThrow();

        Item storedHat = mountBags.add(new MountId(1), new ItemDraft(hat, 1, Optional.empty(),
                List.of(new ItemEffect(125, 15, 15, "Artisan"))));
        Item storedBread = mountBags.add(new MountId(1), new ItemDraft(bread, 30, Optional.empty(), List.of()));
        mountBags.updateQuantity(storedBread.id(), 12);

        assertThat(mountBags.load(new MountId(1)).items()).extracting(Item::id, Item::quantity)
                .containsExactly(tuple(storedHat.id(), 1), tuple(storedBread.id(), 12));
        assertThat(mountBags.load(new MountId(1)).find(storedHat.id())).contains(storedHat);
        assertThat(mountBags.load(new MountId(2)).items()).isEmpty();
        mountBags.delete(storedHat.id());
        assertThat(mountBags.load(new MountId(1)).items()).hasSize(1);
    }

    @Test
    void storesEachAccountsBankApartFromTheBags() {
        ItemTemplate hat = templates.findById(HAT).orElseThrow();
        ItemTemplate bread = templates.findById(BREAD).orElseThrow();
        AccountId other = accounts.add(new AccountDraft(new Username("autre"), new PasswordHash("hash"), "Autre",
                new SecretChallenge("Q ?", "A"), 0)).id();
        assertThat(banks.load(owner.accountId())).satisfies(empty -> {
            assertThat(empty.items().items()).isEmpty();
            assertThat(empty.kamas()).isEqualTo(Kamas.ZERO);
        });

        Item storedHat = banks.add(owner.accountId(), new ItemDraft(hat, 1, Optional.empty(),
                List.of(ItemEffect.fixed(125, 17))));
        Item storedBread = banks.add(owner.accountId(), new ItemDraft(bread, 30, Optional.empty(), List.of()));
        banks.add(other, new ItemDraft(bread, 2, Optional.empty(), List.of()));
        banks.updateQuantity(storedBread.id(), 12);
        banks.updateKamas(owner.accountId(), new Kamas(4_000));

        Bank bank = banks.load(owner.accountId());
        assertThat(bank.items().items()).extracting(Item::id, Item::quantity, Item::effects).containsExactly(
                tuple(storedHat.id(), 1, List.of(ItemEffect.fixed(125, 17))), tuple(storedBread.id(), 12, List.of()));
        assertThat(bank.kamas()).isEqualTo(new Kamas(4_000));
        assertThat(bank.openingCost()).isEqualTo(2);
        assertThat(inventories.load(owner.id()).items()).isEmpty();

        banks.delete(storedHat.id());
        assertThat(banks.load(owner.accountId()).items().items()).extracting(Item::id).containsExactly(storedBread.id());
        assertThat(banks.load(other).items().items()).singleElement().extracting(Item::quantity).isEqualTo(2);
        assertThat(banks.load(other).kamas()).isEqualTo(Kamas.ZERO);
    }

    @Test
    void aRunningCandyIsKept() {
        ItemTemplate bread = templates.findById(BREAD).orElseThrow();
        List<ItemEffect> effects = List.of(ItemEffect.fixed(811, 30));

        inventories.add(owner.id(), new ItemDraft(bread, 1, Optional.of(EquipmentSlot.BOOST), effects));

        assertThat(inventories.load(owner.id()).equippedIn(EquipmentSlot.BOOST).orElseThrow().effects())
                .isEqualTo(effects);
    }

    /** Recopier la table des objets ne doit faire perdre ni objet, ni effet, ni reprendre un ancien identifiant. */
    @Test
    void allowingCandiesKeepsEveryItemOfOlderSaves() {
        DataSource dataSource = sqlite(saveDirectory.resolve("old.db"));
        Flyway.configure().dataSource(dataSource).locations("classpath:db/save/sqlite").target("15").load().migrate();
        JdbcTemplate old = new JdbcTemplate(dataSource);
        old.update("INSERT INTO accounts (id, username, password_hash, nickname) VALUES (1, 'old', 'hash', 'Old')");
        old.update("INSERT INTO characters (id, account_id, name, breed, gender, level, map_id, cell_id) "
                + "VALUES (4, 1, 'Ancien', 8, 0, 1, 7411, 311)");
        old.update("INSERT INTO character_items (id, character_id, template_id, quantity, position) "
                + "VALUES (7, 4, ?, 1, 6), (9, 4, ?, 12, NULL), (15, 4, ?, 1, NULL)", HAT, BREAD, BREAD);
        old.update("INSERT INTO character_item_effects (item_id, position, effect_id, min_value, max_value) "
                + "VALUES (7, 0, 125, 15, 15), (7, 1, 118, 3, 3)");
        old.update("DELETE FROM character_items WHERE id = 15");
        SQLiteDataSource unchecked = new SQLiteDataSource();
        unchecked.setUrl("jdbc:sqlite:" + saveDirectory.resolve("old.db"));
        JdbcTemplate byHand = new JdbcTemplate(unchecked);
        byHand.update("INSERT INTO character_items (id, character_id, template_id, quantity) VALUES (12, 99, ?, 1)", HAT);
        byHand.update("INSERT INTO character_item_effects (item_id, position, effect_id, min_value, max_value) "
                + "VALUES (12, 0, 125, 1, 1), (13, 0, 125, 1, 1)");

        Flyway.configure().dataSource(dataSource).locations("classpath:db/save/sqlite").load().migrate();

        JdbcInventoryRepository migrated = new JdbcInventoryRepository(JdbcClient.create(dataSource), templates);
        CharacterId id = new CharacterId(4);
        assertThat(migrated.load(id).items()).extracting(item -> item.id().value(), Item::quantity, Item::slot,
                Item::effects).containsExactlyInAnyOrder(
                tuple(7L, 1, Optional.of(EquipmentSlot.HAT),
                        List.of(ItemEffect.fixed(125, 15), ItemEffect.fixed(118, 3))),
                tuple(9L, 12, Optional.empty(), List.of()));
        assertThat(migrated.add(id, new ItemDraft(templates.findById(BREAD).orElseThrow(), 1, Optional.empty(),
                List.of(ItemEffect.fixed(110, 5)))).id().value()).isEqualTo(16);
        old.update("DELETE FROM character_items WHERE id = 7");
        assertThat(old.queryForList("SELECT item_id FROM character_item_effects", Long.class)).containsExactly(16L);
    }
}
