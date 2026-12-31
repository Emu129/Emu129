package fr.emu129.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.sqlite.SQLiteConfig;
import org.sqlite.SQLiteDataSource;

import fr.emu129.application.port.out.WebSessionStore;
import fr.emu129.domain.account.Account;
import fr.emu129.domain.account.AccountConnection;
import fr.emu129.domain.account.AccountDraft;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.account.PasswordHash;
import fr.emu129.domain.account.SecretChallenge;
import fr.emu129.domain.account.Username;
import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.alignment.Allegiance;
import fr.emu129.domain.character.BaseCharacteristics;
import fr.emu129.domain.character.BoostCosts;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterDraft;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Characteristic;
import fr.emu129.domain.character.Color;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Energy;
import fr.emu129.domain.character.ExperienceTable;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.LevelGains;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.character.SpellSlot;
import fr.emu129.domain.character.Spellbook;
import fr.emu129.domain.guild.Guild;
import fr.emu129.domain.guild.GuildCharacteristic;
import fr.emu129.domain.guild.GuildEmblem;
import fr.emu129.domain.guild.GuildMember;
import fr.emu129.domain.guild.GuildName;
import fr.emu129.domain.guild.GuildRights;
import fr.emu129.domain.guild.GuildText;
import fr.emu129.domain.social.ContactKind;
import fr.emu129.domain.social.ContactNote;
import fr.emu129.domain.world.MapPosition;

/** Vérifie les requêtes et les migrations sur une vraie base SQLite. */
class JdbcRepositoriesTest {

    @TempDir
    Path directory;

    private JdbcIntroductionRepository introductions;
    private JdbcAccountRepository accounts;
    private JdbcCharacterRepository characters;
    private JdbcContactRepository contacts;
    private JdbcSpellbookRepository spellbooks;
    private JdbcRememberedLoginStore rememberedLogins;
    private JdbcWebSessionStore webSessions;
    private JdbcCharacterCountStore characterCounts;
    private JdbcAccountConnectionStore accountConnections;
    private JdbcVipMembershipStore vipMemberships;
    private JdbcClient jdbc;
    private JdbcGuildRepository guilds;
    private JdbcKnownZaapRepository knownZaaps;
    private JdbcModuleDataRepository modules;

    @BeforeEach
    void migrateDatabase() {
        SQLiteConfig config = new SQLiteConfig();
        config.enforceForeignKeys(true);
        SQLiteDataSource dataSource = new SQLiteDataSource(config);
        dataSource.setUrl("jdbc:sqlite:" + directory.resolve("test.db"));
        TestSave.create(dataSource);
        jdbc = JdbcClient.create(dataSource);
        introductions = new JdbcIntroductionRepository(jdbc);
        accounts = new JdbcAccountRepository(jdbc);
        characters = new JdbcCharacterRepository(jdbc);
        contacts = new JdbcContactRepository(jdbc);
        spellbooks = new JdbcSpellbookRepository(jdbc);
        rememberedLogins = new JdbcRememberedLoginStore(jdbc);
        webSessions = new JdbcWebSessionStore(jdbc);
        characterCounts = new JdbcCharacterCountStore(jdbc);
        accountConnections = new JdbcAccountConnectionStore(jdbc);
        vipMemberships = new JdbcVipMembershipStore(jdbc);
        guilds = new JdbcGuildRepository(jdbc);
        knownZaaps = new JdbcKnownZaapRepository(jdbc);
        modules = new JdbcModuleDataRepository(jdbc);
    }

    private Account anAccount() {
        return accounts.add(new AccountDraft(new Username("admin"), new PasswordHash("hash"), "Admin",
                new SecretChallenge("Q ?", "A"), 0));
    }

    private CharacterDraft aCharacter(Account owner, String name) {
        return new CharacterDraft(owner.id(), new CharacterName(name), Breed.SADIDA, Gender.FEMALE, new Level(12),
                new Progress(1234, 55, 11),
                new Colors(Color.of(0x123456), Color.DEFAULT, Color.of(0)), new Kamas(99), new MapPosition(7411, 311));
    }

    @Test
    void findsTheVipAccounts() {
        AccountId account = anAccount().id();
        Instant expiry = Instant.parse("2027-01-29T14:00:00Z");
        assertThat(vipMemberships.findExpiry(account)).isEmpty();

        jdbc.sql("INSERT INTO account_vip (account_id, expires_at) VALUES (?, ?)")
                .params(account.value(), expiry.toEpochMilli()).update();

        assertThat(vipMemberships.findExpiry(account)).contains(expiry);
    }

    @Test
    void addsTimeToARunningSubscriptionAndStartsAfreshOtherwise() {
        AccountId account = anAccount().id();
        Instant now = Instant.parse("2027-01-01T00:00:00Z");
        Duration week = Duration.ofDays(7);

        assertThat(vipMemberships.extend(account, now, week)).isEqualTo(now.plus(week));
        assertThat(vipMemberships.extend(account, now, week)).isEqualTo(now.plus(week).plus(week));

        Instant later = now.plus(Duration.ofDays(60));
        assertThat(vipMemberships.extend(account, later, week)).isEqualTo(later.plus(week));
        assertThat(vipMemberships.findExpiry(account)).contains(later.plus(week));
    }

    @Test
    void remembersOnlyTheLastConnectionOfEachAccount() {
        AccountId account = anAccount().id();
        AccountConnection first = new AccountConnection(Instant.ofEpochMilli(1_000), "***.***.***.1");
        AccountConnection second = new AccountConnection(Instant.ofEpochMilli(2_000), "***.***.***.2");
        assertThat(accountConnections.findLast(account)).isEmpty();

        accountConnections.saveLast(account, first);
        assertThat(accountConnections.findLast(account)).contains(first);
        accountConnections.saveLast(account, second);

        assertThat(accountConnections.findLast(account)).contains(second);
        assertThat(accountConnections.findLast(new AccountId(account.value() + 1))).isEmpty();
    }

    @Test
    void remembersTheZaapsOfEachCharacter() {
        Account owner = anAccount();
        CharacterId traveller = characters.add(aCharacter(owner, "Voyageuse")).id();
        CharacterId other = characters.add(aCharacter(owner, "Voisine")).id();
        assertThat(knownZaaps.findKnown(traveller)).isEmpty();

        knownZaaps.add(traveller, 7411);
        knownZaaps.add(traveller, 951);
        knownZaaps.add(traveller, 951);

        assertThat(knownZaaps.findKnown(traveller)).containsExactlyInAnyOrder(7411, 951);
        assertThat(knownZaaps.findKnown(other)).isEmpty();
        characters.remove(traveller);
        assertThat(knownZaaps.findKnown(traveller)).isEmpty();
    }

    @Test
    void storesAndReadsAccounts() {
        Account created = anAccount();
        assertThat(accounts.count()).isEqualTo(1);
        assertThat(accounts.findByUsername(new Username("ADMIN"))).contains(created);
        assertThat(accounts.findById(created.id())).contains(created);
    }

    @Test
    void countsTheCharactersOfEachAccountOnEachServer() {
        Account owner = anAccount();
        AccountId stranger = new AccountId(owner.id().value() + 1);
        CharacterId first = characters.add(aCharacter(owner, "Premiere")).id();
        characters.add(aCharacter(owner, "Seconde"));
        assertThat(characters.countByAccounts()).isEqualTo(Map.of(owner.id(), 2));

        characterCounts.update(1, stranger, 1);
        characterCounts.update(2, owner.id(), 4);
        characterCounts.replaceAll(1, characters.countByAccounts());
        assertThat(characterCounts.findByAccount(owner.id())).isEqualTo(Map.of(1, 2, 2, 4));
        assertThat(characterCounts.findByAccount(stranger)).isEmpty();

        characters.remove(first);
        characterCounts.replaceAll(1, characters.countByAccounts());
        characterCounts.update(2, owner.id(), 0);
        assertThat(characterCounts.findByAccount(owner.id())).isEqualTo(Map.of(1, 1));
    }

    @Test
    void keepsRememberedLoginsUntilTheyExpireOrAreRemoved() {
        Account account = anAccount();
        Instant now = Instant.parse("2026-12-25T12:00:00Z");
        rememberedLogins.add(account.id(), "first", now.plusSeconds(60));
        rememberedLogins.add(account.id(), "second", now.plusSeconds(60));
        assertThat(rememberedLogins.find("first", now)).contains(account.id());
        assertThat(rememberedLogins.find("unknown", now)).isEmpty();

        rememberedLogins.extend("first", now.plusSeconds(120));
        rememberedLogins.removeExpired(now.plusSeconds(60));
        assertThat(rememberedLogins.find("first", now.plusSeconds(60))).contains(account.id());
        assertThat(rememberedLogins.find("second", now)).isEmpty();
        assertThat(rememberedLogins.find("first", now.plusSeconds(120))).isEmpty();

        rememberedLogins.remove("first");
        assertThat(rememberedLogins.find("first", now)).isEmpty();
        rememberedLogins.add(account.id(), "third", now.plusSeconds(60));
        rememberedLogins.removeAll(account.id());
        assertThat(rememberedLogins.find("third", now)).isEmpty();
    }

    @Test
    void keepsWebSessionsUntilTheyExpireOrAreClosed() {
        Account account = anAccount();
        Instant now = Instant.parse("2026-12-29T12:00:00Z");
        webSessions.add(account.id(), "first", now.plusSeconds(60));
        webSessions.add(account.id(), "second", now.plusSeconds(60));
        assertThat(webSessions.find("first", now))
                .contains(new WebSessionStore.StoredSession(account.id(), now.plusSeconds(60)));
        assertThat(webSessions.find("unknown", now)).isEmpty();
        assertThat(webSessions.find("first", now.plusSeconds(60))).isEmpty();

        webSessions.extend("first", now.plusSeconds(120));
        webSessions.removeExpired(now.plusSeconds(60));
        assertThat(webSessions.find("first", now.plusSeconds(60))).isPresent();
        assertThat(webSessions.find("second", now)).isEmpty();

        webSessions.add(account.id(), "third", now.plusSeconds(60));
        webSessions.removeAllExcept(account.id(), "third");
        assertThat(webSessions.find("first", now)).isEmpty();
        assertThat(webSessions.find("third", now)).isPresent();
        webSessions.remove("third");
        assertThat(webSessions.find("third", now)).isEmpty();
    }

    @Test
    void showsTheIntroductionOncePerCharacter() {
        Account owner = anAccount();
        CharacterId newcomer = characters.add(aCharacter(owner, "Nouvelle")).id();
        CharacterId other = characters.add(aCharacter(owner, "Voisine")).id();

        assertThat(introductions.markShown(newcomer)).isTrue();
        assertThat(introductions.markShown(newcomer)).isFalse();
        assertThat(introductions.markShown(other)).isTrue();
    }

    @Test
    void findsAccountsByNicknameAndCharactersByName() {
        Account created = anAccount();
        characters.add(aCharacter(created, "Sadi"));

        assertThat(accounts.findByNickname("admin")).contains(created);
        assertThat(accounts.findByNickname("personne")).isEmpty();
        assertThat(characters.findByName("SADI")).hasValueSatisfying(
                character -> assertThat(character.accountId()).isEqualTo(created.id()));
    }

    @Test
    void storesFriendsAndEnemiesPerAccount() {
        Account admin = anAccount();
        Account other = accounts.add(new AccountDraft(new Username("autre"), new PasswordHash("hash"), "Autre",
                new SecretChallenge("Q ?", "A"), 0));

        contacts.add(admin.id(), other.id(), ContactKind.FRIEND);

        assertThat(contacts.findContacts(admin.id(), ContactKind.FRIEND)).containsExactly(other.id());
        assertThat(contacts.findContacts(admin.id(), ContactKind.ENEMY)).isEmpty();
        assertThat(contacts.isContact(admin.id(), other.id(), ContactKind.FRIEND)).isTrue();
        assertThat(contacts.isContact(other.id(), admin.id(), ContactKind.FRIEND)).isFalse();
        assertThat(contacts.wantsFriendAlerts(admin.id())).as("by default").isTrue();
        contacts.changeFriendAlerts(admin.id(), false);
        contacts.changeFriendAlerts(admin.id(), false);
        assertThat(contacts.wantsFriendAlerts(admin.id())).isFalse();
        contacts.changeFriendAlerts(admin.id(), true);
        assertThat(contacts.wantsFriendAlerts(admin.id())).isTrue();
        assertThat(contacts.noteOf(admin.id(), other.id(), ContactKind.FRIEND)).isEqualTo(ContactNote.NONE);
        assertThat(contacts.changeNote(admin.id(), other.id(), ContactKind.FRIEND, new ContactNote("mon ami"))).isTrue();
        assertThat(contacts.changeNote(admin.id(), other.id(), ContactKind.ENEMY, new ContactNote("non"))).isFalse();
        assertThat(contacts.noteOf(admin.id(), other.id(), ContactKind.FRIEND)).isEqualTo(new ContactNote("mon ami"));
        assertThat(contacts.noteOf(admin.id(), other.id(), ContactKind.ENEMY)).isEqualTo(ContactNote.NONE);
        assertThat(contacts.remove(admin.id(), other.id(), ContactKind.FRIEND)).isTrue();
        assertThat(contacts.remove(admin.id(), other.id(), ContactKind.FRIEND)).isFalse();
    }

    @Test
    void storesReadsAndRemovesCharacters() {
        Account owner = anAccount();
        PlayerCharacter created = characters.add(aCharacter(owner, "Sadi"));

        assertThat(characters.findById(created.id())).contains(created);
        assertThat(characters.findByAccount(owner.id())).containsExactly(created);
        assertThat(characters.countByAccount(owner.id())).isEqualTo(1);
        assertThat(characters.existsByName(new CharacterName("SADI"))).isTrue();

        characters.updatePosition(created.id(), new MapPosition(7412, 36));
        assertThat(characters.findById(created.id()).orElseThrow().position()).isEqualTo(new MapPosition(7412, 36));

        characters.remove(created.id());
        assertThat(characters.findById(created.id())).isEmpty();
    }

    @Test
    void storesProgressionAndSpells() {
        PlayerCharacter created = characters.add(aCharacter(anAccount(), "Sadi"));
        assertThat(created.baseCharacteristics()).isEqualTo(BaseCharacteristics.NONE);

        PlayerCharacter progressed = created.atLevel(new Level(20), ExperienceTable.empty(), LevelGains.CLASSIC)
                .boost(Characteristic.CHANCE, BoostCosts.DEFAULT).orElseThrow()
                .boost(Characteristic.CHANCE, BoostCosts.DEFAULT).orElseThrow()
                .boost(Characteristic.WISDOM, BoostCosts.DEFAULT).orElseThrow()
                .gainingCharacteristic(Characteristic.WISDOM, 5);
        characters.updateProgression(progressed);
        PlayerCharacter read = characters.findById(created.id()).orElseThrow();
        assertThat(read).isEqualTo(progressed);
        assertThat(read.baseCharacteristics().get(Characteristic.CHANCE)).isEqualTo(2);
        assertThat(read.baseCharacteristics().scrolled(Characteristic.WISDOM)).isEqualTo(5);

        Spellbook spellbook = new Spellbook(List.of(new SpellSlot(183, 3, 1), new SpellSlot(200, 1, 0)));
        spellbooks.save(created.id(), spellbook);
        assertThat(spellbooks.load(created.id())).isEqualTo(spellbook);
        spellbooks.save(created.id(), Spellbook.EMPTY);
        assertThat(spellbooks.load(created.id())).isEqualTo(Spellbook.EMPTY);
    }

    @Test
    void storesTheSavePoint() {
        PlayerCharacter created = characters.add(aCharacter(anAccount(), "Voyageur"));
        assertThat(characters.findSavePoint(created.id())).isEmpty();

        characters.updateSavePoint(created.id(), new MapPosition(7411, 268));

        assertThat(characters.findSavePoint(created.id())).contains(new MapPosition(7411, 268));
    }

    @Test
    void storesWhenTheRestOutOfTheGameBegan() {
        PlayerCharacter created = characters.add(aCharacter(anAccount(), "Dormeur"));
        assertThat(characters.findRestStart(created.id())).isEmpty();

        Instant since = Instant.parse("2026-12-25T10:00:00.250Z");
        characters.updateRestStart(created.id(), Optional.of(since));
        assertThat(characters.findRestStart(created.id())).contains(since);

        characters.updateRestStart(created.id(), Optional.empty());
        assertThat(characters.findRestStart(created.id())).isEmpty();
    }

    @Test
    void storesTheExperienceLock() {
        PlayerCharacter created = characters.add(aCharacter(anAccount(), "Verrou"));
        assertThat(characters.isExperienceLocked(created.id())).isFalse();

        characters.updateExperienceLock(created.id(), true);
        assertThat(characters.isExperienceLocked(created.id())).isTrue();

        characters.updateExperienceLock(created.id(), false);
        assertThat(characters.isExperienceLocked(created.id())).isFalse();
    }

    @Test
    void storesTheAllegianceAndCountsTheCitizens() {
        PlayerCharacter created = characters.add(aCharacter(anAccount(), "Milicien"));
        assertThat(created.allegiance()).isEqualTo(Allegiance.NEUTRAL);
        assertThat(characters.findAlignmentChange(created.id())).isEmpty();
        int citizens = characters.countByAlignment(Alignment.BRAKMAR);

        Allegiance allegiance = new Allegiance(Alignment.BRAKMAR, 21, 1600, 2, true, 19);
        Instant since = Instant.parse("2026-12-27T10:00:00Z");
        characters.updateAllegiance(created.id(), allegiance);
        characters.updateAlignmentChange(created.id(), since);

        assertThat(characters.findById(created.id()).orElseThrow().allegiance()).isEqualTo(allegiance);
        assertThat(characters.findAlignmentChange(created.id())).contains(since);
        assertThat(characters.countByAlignment(Alignment.BRAKMAR)).isEqualTo(citizens + 1);
    }

    @Test
    void storesTheLifeThatIsMissing() {
        PlayerCharacter created = characters.add(aCharacter(anAccount(), "Blesse"));
        assertThat(created.lifeLost()).isZero();

        characters.updateLifeLost(created.id(), 37);
        assertThat(characters.findById(created.id()).orElseThrow().energy()).isEqualTo(Energy.FULL);
        Energy ghost = Energy.of(0).released();
        characters.updateEnergy(created.id(), ghost);
        assertThat(characters.findById(created.id()).orElseThrow().energy()).isEqualTo(ghost);
        assertThat(characters.findById(created.id())).hasValueSatisfying(read ->
                assertThat(read.lifeLost()).isEqualTo(37));

        characters.updateProgression(created.withLifeLost(0));
        assertThat(characters.findById(created.id())).hasValueSatisfying(read ->
                assertThat(read.lifeLost()).isZero());
    }

    @Test
    void storesGuildsAndTheirMembers() {
        Account account = anAccount();
        CharacterId leader = characters.add(aCharacter(account, "Meneur")).id();
        CharacterId other = characters.add(aCharacter(account, "Compere")).id();
        GuildEmblem emblem = new GuildEmblem(9, 255, 36, 0);
        Guild founded = guilds.add(new GuildName("Les Bouftous"), emblem);
        guilds.addMember(founded.id(), GuildMember.leader(leader));
        guilds.addMember(founded.id(), GuildMember.newcomer(other));

        assertThat(founded.boosts().spent()).isZero();
        assertThat(guilds.findByName("les BOUFTOUS")).contains(founded);
        assertThat(guilds.isEmblemUsed(emblem)).isTrue();
        assertThat(guilds.isEmblemUsed(new GuildEmblem(9, 254, 36, 0))).isFalse();
        assertThat(guilds.guildOf(other)).contains(founded.id());

        Guild changed = founded.withExperience(5_000_000_000L).withSizeWaived(true)
                .withBoosts(founded.boosts().improveSpell(451, 5).orElseThrow()
                        .improve(GuildCharacteristic.PODS, 1).orElseThrow())
                .withNote(new GuildText("Bonjour", "Meneur", Instant.ofEpochMilli(5)))
                .withRankNames(Map.of(2, "Chevalier", 3, "Banquier"));
        guilds.update(changed);
        assertThat(guilds.find(founded.id())).contains(changed);
        Guild renamed = changed.withRankNames(Map.of(2, "", 3, "Coffre"));
        guilds.update(renamed);
        assertThat(guilds.find(founded.id())).contains(renamed);

        GuildMember promoted = new GuildMember(other, 2, GuildRights.EVERYTHING, 50, 1200);
        guilds.updateMember(promoted);
        assertThat(guilds.members(founded.id())).containsExactly(GuildMember.leader(leader), promoted);

        guilds.removeMember(other);
        guilds.removeEmpty();
        assertThat(guilds.find(founded.id())).isPresent();
        characters.remove(leader);
        assertThat(guilds.members(founded.id())).as("a deleted character leaves his guild").isEmpty();
        guilds.removeEmpty();
        assertThat(guilds.find(founded.id())).isEmpty();
    }

    @Test
    void eachModuleKeepsItsOwnValuesOfACharacter() {
        CharacterId owner = characters.add(aCharacter(anAccount(), "Module")).id();
        assertThat(modules.find(owner, "season")).isEmpty();

        modules.saveShared("season", "finder.1", "Ana");
        modules.saveShared("season", "finder.1", "Bob");
        assertThat(modules.findShared("season")).containsExactly(Map.entry("finder.1", "Bob"));
        assertThat(modules.findShared("other")).isEmpty();
        assertThat(modules.find(owner, "season")).isEmpty();
        modules.save(owner, "season", "deck.0.name", "Feu");
        modules.save(owner, "season", "deck.0.name", "Glace");
        modules.save(owner, "season", "deck.1.name", "Terre");
        modules.save(owner, "other", "deck.0.name", "Ailleurs");
        assertThat(modules.find(owner, "season")).isEqualTo(Map.of("deck.0.name", "Glace", "deck.1.name", "Terre"));

        modules.delete(owner, "season", "deck.1.name");
        assertThat(modules.find(owner, "season")).containsOnlyKeys("deck.0.name");
        assertThat(modules.find(owner, "other")).containsEntry("deck.0.name", "Ailleurs");
    }
}
