package fr.emu129.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.file.Path;
import java.time.Instant;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.SplittableRandom;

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
import fr.emu129.domain.account.PasswordHash;
import fr.emu129.domain.account.SecretChallenge;
import fr.emu129.domain.account.Username;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterDraft;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.Stat;
import fr.emu129.domain.mount.Ancestry;
import fr.emu129.domain.mount.Breeding;
import fr.emu129.domain.mount.BreedingItem;
import fr.emu129.domain.mount.BreedingItemKind;
import fr.emu129.domain.mount.ExperienceShare;
import fr.emu129.domain.mount.LaidObject;
import fr.emu129.domain.mount.Mount;
import fr.emu129.domain.mount.MountAbility;
import fr.emu129.domain.mount.MountGauges;
import fr.emu129.domain.mount.MountModel;
import fr.emu129.domain.mount.MountParent;
import fr.emu129.domain.mount.MountPark;
import fr.emu129.domain.mount.MountPlace;
import fr.emu129.domain.mount.Pregnancy;

/** Races et enclos de la base monde migrée, dragodindes des personnages dans la sauvegarde SQLite. */
class JdbcMountRepositoryTest {

    private static final int EBONY = 3;
    private static final int BONTA_PARK = 8743;
    private static final int GUILD_PARK = 2209;

    @TempDir
    static Path worldDirectory;

    @TempDir
    Path saveDirectory;

    private static JdbcMountCatalog catalog;
    private JdbcClient save;
    private JdbcMountRepository mounts;
    private JdbcCharacterRepository characters;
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
        catalog = new JdbcMountCatalog(new JdbcTemplate(dataSource));
    }

    @BeforeEach
    void migrateSave() {
        DataSource dataSource = sqlite(saveDirectory.resolve("save.db"));
        Flyway.configure().dataSource(dataSource).locations("classpath:db/save/sqlite").load().migrate();
        save = JdbcClient.create(dataSource);
        mounts = new JdbcMountRepository(save, catalog);
        characters = new JdbcCharacterRepository(save);
        Account account = new JdbcAccountRepository(save).add(new AccountDraft(new Username("admin"),
                new PasswordHash("hash"), "Admin", new SecretChallenge("Q ?", "A"), 0));
        owner = characters.add(new CharacterDraft(account.id(), new CharacterName("Cavalier"), Breed.IOP,
                Gender.MALE, new Level(60), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO,
                new MapPosition(BONTA_PARK, 311)));
    }

    @Test
    void theWorldKnowsEveryBreedWithItsCertificateAndBonuses() {
        MountModel ebony = catalog.findModel(EBONY).orElseThrow();
        assertThat(ebony.name()).isEqualTo("Dragodinde Ebène");
        assertThat(ebony.certificateTemplateId()).isEqualTo(7808);
        assertThat(ebony.maxBonus()).containsExactly(new ItemEffect(125, 1, 50), new ItemEffect(119, 1, 80));
        assertThat(ebony.bonusAt(100).get(Stat.VITALITY)).isEqualTo(50);
        assertThat(ebony.bonusAt(50).get(Stat.AGILITY)).isEqualTo(40);
        assertThat(catalog.findModelByCertificate(7807).orElseThrow().id()).isEqualTo(1);
        assertThat(catalog.findModelByCertificate(9582).orElseThrow().name()).isEqualTo("Dragodinde en armure");
        assertThat(catalog.findModelByCertificate(7806)).as("the generic certificate holds no breed").isEmpty();

        MountPark bonta = catalog.findPark(BONTA_PARK).orElseThrow();
        assertThat(bonta.cellId()).isEqualTo(605);
        assertThat(bonta.size()).isEqualTo(10);
        assertThat(bonta.fixtures()).hasSize(8).allSatisfy((cell, item) ->
                assertThat(item).isEqualTo(new BreedingItem(7761, BreedingItemKind.SLAPPER, 1500)));
        assertThat(bonta.isPublic()).isTrue();
        MountPark guildPark = catalog.findPark(GUILD_PARK).orElseThrow();
        assertThat(guildPark.isPublic()).isFalse();
        assertThat(guildPark.price()).isEqualTo(590_000 + 195_000L * (guildPark.size() - 2));
        assertThat(guildPark.fixtures()).isEmpty();
        assertThat(catalog.crossings().drawChild(new MountParent(17, Ancestry.UNKNOWN, Set.of()),
                new MountParent(23, Ancestry.UNKNOWN, Set.of()), new SplittableRandom(1)))
                .isEqualTo(82);
        assertThat(ebony.generation()).isEqualTo(3);
        assertThat(ebony.maxMaturity()).isEqualTo(3_000);
        assertThat(catalog.findModel(18).orElseThrow().maxMaturity()).as("golden mounts grow slowly").isEqualTo(10_000);
        assertThat(catalog.findBreedingItem(7738)).contains(new BreedingItem(7738, BreedingItemKind.STROKER, 500));
        assertThat(catalog.findBreedingItem(8010)).as("the dismantler lays nothing").isEmpty();
        assertThat(catalog.findPark(7411)).isEmpty();
        assertThat(catalog.experience().size()).isEqualTo(100);
        assertThat(catalog.experience().floorOf(new Level(2))).isEqualTo(600);
    }

    @Test
    void findsTheMountsLeftInParks() {
        MountModel ebony = catalog.findModel(EBONY).orElseThrow();
        Mount stabled = mounts.create(owner.id(), ebony, Gender.FEMALE, MountPlace.CERTIFICATE)
                .stabledIn(BONTA_PARK, owner.id());
        Mount parked = mounts.create(owner.id(), ebony, Gender.MALE, MountPlace.CERTIFICATE)
                .parkedIn(GUILD_PARK, 311, owner.id());
        mounts.create(owner.id(), ebony, Gender.MALE, MountPlace.CERTIFICATE);
        mounts.update(stabled);
        mounts.update(parked);

        assertThat(mounts.findLeftInParks(owner.id())).containsExactlyInAnyOrder(stabled, parked);
        assertThat(mounts.findParksInUse()).as("only where a mount roams").containsExactly(GUILD_PARK);
    }

    @Test
    void storesMountsAndTheirMoves() {
        MountModel ebony = catalog.findModel(EBONY).orElseThrow();
        Mount created = mounts.create(owner.id(), ebony, Gender.FEMALE, MountPlace.CERTIFICATE);
        assertThat(mounts.findById(created.id())).contains(created);
        assertThat(mounts.findEquipped(owner.id())).isEmpty();

        Mount stabled = created.stabledIn(BONTA_PARK, owner.id()).named("Fulgur");
        mounts.update(stabled);
        assertThat(mounts.findStabled(owner.id(), BONTA_PARK)).containsExactly(stabled);
        assertThat(mounts.findStabled(owner.id(), 8744)).isEmpty();

        Mount ridden = stabled.equippedBy(owner.id()).riding(true)
                .gainingExperience(5_000, catalog.experience());
        mounts.update(ridden);
        assertThat(mounts.findEquipped(owner.id())).contains(ridden);
        assertThat(ridden.level()).isGreaterThan(1);
        assertThat(ridden.parkMapId()).isEqualTo(OptionalInt.empty());
        Mount chameleon = ridden.withAbility(MountAbility.CHAMELEON, true);
        mounts.update(chameleon);
        assertThat(mounts.findEquipped(owner.id())).as("the chameleon ability is kept").contains(chameleon);

        Mount other = mounts.create(owner.id(), ebony, Gender.MALE, MountPlace.CERTIFICATE);
        assertThatThrownBy(() -> mounts.update(other.equippedBy(owner.id())))
                .as("only one equipped mount per character").isInstanceOf(RuntimeException.class);

        MountGauges gauges = new MountGauges(120, 900, 7_600, 40, -350, 12, Instant.ofEpochSecond(1_800_000_000));
        Ancestry ancestry = Ancestry.ofChild(new MountParent(10, Ancestry.UNKNOWN, Set.of()),
                new MountParent(20, Ancestry.UNKNOWN, Set.of()));
        Breeding breeding = new Breeding(true, 4, ancestry, Optional.of(
                new Pregnancy(Instant.ofEpochSecond(1_800_000_100), new MountParent(18, Ancestry.UNKNOWN,
                        Set.of(MountAbility.GENETIC, MountAbility.WISE)))));
        Mount parked = other.with(gauges).with(breeding)
                .withAbilities(Set.of(MountAbility.CARRIER, MountAbility.CHAMELEON)).parkedIn(BONTA_PARK, 320, owner.id());
        mounts.update(parked);
        assertThat(mounts.findParked(BONTA_PARK)).containsExactly(parked);
        assertThat(mounts.findStabled(owner.id(), BONTA_PARK)).as("no longer in the stable").isEmpty();
        assertThat(parked.gauges()).isEqualTo(gauges);

        mounts.delete(ridden.id());
        assertThat(mounts.findById(ridden.id())).isEmpty();
    }

    @Test
    void keepsTheObjectsLaidInThePaddocks() {
        JdbcLaidObjectRepository laidObjects = new JdbcLaidObjectRepository(save, catalog);
        LaidObject manger = new LaidObject(320, catalog.findBreedingItem(7616).orElseThrow(), Optional.of(owner.id()),
                700);
        laidObjects.save(BONTA_PARK, manger);
        laidObjects.save(BONTA_PARK, manger.used());
        assertThat(laidObjects.findIn(BONTA_PARK)).containsExactly(manger.used());
        assertThat(laidObjects.findIn(8744)).isEmpty();
        laidObjects.delete(BONTA_PARK, 320);
        assertThat(laidObjects.findIn(BONTA_PARK)).isEmpty();
    }

    @Test
    void keepsTheExperienceShareAndForgetsEverythingWithTheCharacter() {
        assertThat(mounts.experienceShare(owner.id())).isEqualTo(ExperienceShare.NONE);
        mounts.saveExperienceShare(owner.id(), new ExperienceShare(40));
        mounts.saveExperienceShare(owner.id(), new ExperienceShare(90));
        assertThat(mounts.experienceShare(owner.id())).isEqualTo(new ExperienceShare(90));

        Mount mount = mounts.create(owner.id(), catalog.findModel(EBONY).orElseThrow(), Gender.MALE,
                MountPlace.EQUIPPED);
        characters.remove(owner.id());
        assertThat(mounts.findById(mount.id())).isEmpty();
        assertThat(mounts.experienceShare(owner.id())).isEqualTo(ExperienceShare.NONE);
    }
}
