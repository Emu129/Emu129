package fr.emu129.application.service.inventory;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.FixedBreeds;
import fr.emu129.application.fake.FixedExperience;
import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryInventoryRepository;
import fr.emu129.application.fake.InMemoryMapRepository;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.InMemorySpellbookRepository;
import fr.emu129.application.fake.RecordingConnection;
import fr.emu129.application.fake.RecordingEventPublisher;
import fr.emu129.application.fake.TestClock;
import fr.emu129.application.port.out.CharacterNotification;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.service.character.Allegiances;
import fr.emu129.application.service.character.Progressions;
import fr.emu129.application.service.character.Spellbooks;
import fr.emu129.application.service.game.EnterGameService;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.vitality.Energies;
import fr.emu129.application.service.vitality.Lives;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterDraft;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Energy;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.LifeState;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.item.UseAction;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapPosition;

/** Les objets qui soignent, ressuscitent ou libèrent les âmes : à qui ils servent, et ce qu'ils font. */
class SpiritsTest {

    private static final int MAP = 7411;
    private static final int ELSEWHERE = 7412;

    private final TestClock clock = new TestClock();
    private final InMemoryMapRepository maps = new InMemoryMapRepository();
    private final InMemoryPresence presence = new InMemoryPresence();
    private final InMemoryCharacterRepository characters = new InMemoryCharacterRepository();
    private final Lives lives = new Lives(characters, presence, clock);
    private final Energies energies = new Energies(characters, presence);
    private final Inventories inventories = new Inventories(new InMemoryInventoryRepository(), characters, presence,
            new FixedExperience(), lives);
    private final Allegiances allegiances = new Allegiances(characters, presence, new Progressions(characters, presence,
            new FixedExperience(), new Spellbooks(new InMemorySpellbookRepository(), new FixedBreeds()), inventories),
            clock);
    private final Spirits spirits = new Spirits(presence, lives, energies, inventories);
    private final EnterGameService enterGame = new EnterGameService(maps, inventories, presence,
            new RecordingEventPublisher(), characters, new MapPosition(MAP, 311));
    private final RecordingConnection connection = new RecordingConnection();
    private long accounts;

    SpiritsTest() {
        maps.saveAll(List.of(map(MAP), map(ELSEWHERE)));
    }

    private static GameMap map(int id) {
        return new GameMap(id, "v", "", 15, 17, MapCoordinates.UNKNOWN, "HhGaeaaaaa".repeat(479));
    }

    private CharacterId enter(String name, Alignment alignment, int mapId) {
        PlayerCharacter character = characters.add(new CharacterDraft(new AccountId(++accounts),
                new CharacterName(name), Breed.IOP, Gender.MALE, new Level(10), new Progress(0, 0, 0), Colors.DEFAULT,
                Kamas.ZERO, new MapPosition(mapId, 100 + (int) accounts)));
        enterGame.enterGame(character, connection);
        if (alignment != Alignment.NEUTRAL) {
            allegiances.join(character.id(), alignment);
        }
        return character.id();
    }

    private OnlinePlayer online(CharacterId id) {
        return presence.find(id).orElseThrow();
    }

    private List<CharacterId> served(CharacterId user, CharacterId target, UseAction.SpiritAction action) {
        return spirits.beneficiaries(online(user), online(target), action).stream()
                .map(player -> player.character().id()).toList();
    }

    @Test
    void onlyAGhostIsRevivedAndHeComesBackWithTheEnergyOfTheObject() {
        CharacterId user = enter("Soigneur", Alignment.NEUTRAL, MAP);
        CharacterId ghost = enter("Fantome", Alignment.NEUTRAL, MAP);
        energies.change(ghost, new Energy(0, LifeState.GHOST));
        UseAction.Revive revive = new UseAction.Revive(2000);

        assertThat(served(user, ghost, revive)).containsExactly(ghost);
        assertThat(served(user, user, revive)).isEmpty();

        connection.received().clear();
        spirits.apply(online(ghost), revive);

        assertThat(energies.of(ghost)).isEqualTo(Energy.of(2000));
        assertThat(connection.received()).as("the sheet follows").isNotEmpty();
        assertThat(served(user, ghost, revive)).isEmpty();
    }

    @Test
    void woundedAlliesOnTheMapAreHealedByAShareOfTheirLife() {
        CharacterId user = enter("Soigneur", Alignment.BONTA, MAP);
        CharacterId wounded = enter("Blesse", Alignment.BONTA, MAP);
        CharacterId healthy = enter("Valide", Alignment.BONTA, MAP);
        CharacterId enemy = enter("Ennemi", Alignment.BRAKMAR, MAP);
        CharacterId away = enter("Lointain", Alignment.BONTA, ELSEWHERE);
        CharacterId fighter = enter("Combattant", Alignment.BONTA, MAP);
        List.of(wounded, enemy, away, fighter).forEach(id -> lives.setLifeLost(id, 20));
        presence.place(online(fighter).inFight(true));
        UseAction.HealAllies heal = new UseAction.HealAllies(10);

        assertThat(served(user, user, heal)).containsExactly(wounded);
        assertThat(healthy).isNotIn(served(user, user, heal));

        int maxLife = inventories.sheetOf(online(wounded).character(), inventories.of(wounded)).characteristics()
                .maxLife();
        connection.received().clear();
        spirits.apply(online(wounded), heal);

        int restored = Math.max(1, maxLife * 10 / 100);
        assertThat(restored).isBetween(1, 19);
        assertThat(lives.current(online(wounded).character()).lifeLost()).isEqualTo(20 - restored);
        assertThat(connection.received()).contains(new CharacterNotification.LifeRestored(restored));
    }

    @Test
    void aTinyHealStillRestoresOnePoint() {
        CharacterId wounded = enter("Blesse", Alignment.NEUTRAL, MAP);
        lives.setLifeLost(wounded, 5);
        int maxLife = inventories.sheetOf(online(wounded).character(), inventories.of(wounded)).characteristics()
                .maxLife();
        assertThat(maxLife).as("1 % of it rounds down to nothing").isLessThan(100);
        connection.received().clear();

        spirits.apply(online(wounded), new UseAction.HealAllies(1));

        assertThat(connection.received()).contains(new CharacterNotification.LifeRestored(1));
        assertThat(lives.current(online(wounded).character()).lifeLost()).isEqualTo(4);
    }

    @Test
    void deadAlliesOnTheMapAreRevivedTogether() {
        CharacterId user = enter("Soigneur", Alignment.BONTA, MAP);
        CharacterId buried = enter("Enterre", Alignment.BONTA, MAP);
        CharacterId ghost = enter("Fantome", Alignment.BONTA, MAP);
        CharacterId enemy = enter("Ennemi", Alignment.BRAKMAR, MAP);
        energies.change(buried, new Energy(0, LifeState.TOMB));
        energies.change(ghost, new Energy(0, LifeState.GHOST));
        energies.change(enemy, new Energy(0, LifeState.TOMB));
        UseAction.ReviveAllies revive = new UseAction.ReviveAllies(500);

        assertThat(served(user, user, revive)).containsExactlyInAnyOrder(buried, ghost);

        spirits.apply(online(buried), revive);
        assertThat(energies.of(buried)).isEqualTo(Energy.of(500));
    }

    @Test
    void onlyTheSoulOfABuriedEnemyIsFreed() {
        CharacterId user = enter("Chasseur", Alignment.BONTA, MAP);
        CharacterId buriedEnemy = enter("Ennemi", Alignment.BRAKMAR, MAP);
        CharacterId standingEnemy = enter("Debout", Alignment.BRAKMAR, MAP);
        CharacterId buriedAlly = enter("Allie", Alignment.BONTA, MAP);
        CharacterId buriedNeutral = enter("Neutre", Alignment.NEUTRAL, MAP);
        List.of(buriedEnemy, buriedAlly, buriedNeutral)
                .forEach(id -> energies.change(id, new Energy(0, LifeState.TOMB)));
        CharacterId neutralUser = enter("Passant", Alignment.NEUTRAL, MAP);

        assertThat(served(user, buriedEnemy, new UseAction.FreeSoul())).containsExactly(buriedEnemy);
        assertThat(served(user, standingEnemy, new UseAction.FreeSoul())).isEmpty();
        assertThat(served(user, buriedAlly, new UseAction.FreeSoul())).isEmpty();
        assertThat(served(user, buriedNeutral, new UseAction.FreeSoul())).isEmpty();
        assertThat(served(neutralUser, buriedEnemy, new UseAction.FreeSoul())).isEmpty();
        assertThat(served(user, user, new UseAction.FreeSouls())).containsExactly(buriedEnemy);
    }

    @Test
    void freeingASoulIsLeftToWhoeverListens() {
        CharacterId buried = enter("Ennemi", Alignment.BRAKMAR, MAP);
        List<CharacterId> freed = new ArrayList<>();

        spirits.apply(online(buried), new UseAction.FreeSoul());
        spirits.freeSoulsWith(freed::add);
        spirits.apply(online(buried), new UseAction.FreeSoul());
        spirits.apply(online(buried), new UseAction.FreeSouls());

        assertThat(freed).containsExactly(buried, buried);
    }
}
