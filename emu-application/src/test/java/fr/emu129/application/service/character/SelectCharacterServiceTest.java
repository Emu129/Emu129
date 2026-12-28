package fr.emu129.application.service.character;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

import org.junit.jupiter.api.Test;

import fr.emu129.application.fake.FixedBreeds;
import fr.emu129.application.fake.FixedExperience;
import fr.emu129.application.fake.InMemoryCharacterRepository;
import fr.emu129.application.fake.InMemoryInventoryRepository;
import fr.emu129.application.fake.InMemoryMountRepository;
import fr.emu129.application.fake.InMemoryPresence;
import fr.emu129.application.fake.InMemorySpellbookRepository;
import fr.emu129.application.fake.RecordingEventPublisher;
import fr.emu129.application.fake.TestClock;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.vitality.Lives;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterDraft;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.item.Keyring;
import fr.emu129.domain.mount.Mount;
import fr.emu129.domain.mount.MountId;
import fr.emu129.domain.mount.MountModel;
import fr.emu129.domain.mount.MountPlace;
import fr.emu129.domain.world.MapPosition;

class SelectCharacterServiceTest {

    private static final AccountId ACCOUNT = new AccountId(1);

    private final InMemoryCharacterRepository characters = new InMemoryCharacterRepository();
    private final InMemoryInventoryRepository inventoryRepository = new InMemoryInventoryRepository();
    private final InMemoryMountRepository mounts = new InMemoryMountRepository();
    private final InMemoryPresence presence = new InMemoryPresence();
    private final Inventories inventories = new Inventories(inventoryRepository, characters, presence,
            new FixedExperience(), new Lives(characters, presence, new TestClock()), mounts);
    private final SelectCharacterService select = new SelectCharacterService(characters, inventoryRepository,
            inventories, new RecordingEventPublisher(),
            new Spellbooks(new InMemorySpellbookRepository(), new FixedBreeds()), Optional.empty());

    @Test
    void theWeightLimitCountsTheRiddenMountFromTheLogin() {
        PlayerCharacter rider = characters.add(new CharacterDraft(ACCOUNT, new CharacterName("Cavalier"), Breed.IOP,
                Gender.MALE, new Level(1), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO,
                new MapPosition(7411, 100)));
        int onFoot = maxPods(rider);
        MountModel strong = new MountModel(1, "Dragodinde", 7001, List.of(new ItemEffect(118, 10, 10)));
        mounts.update(new Mount(new MountId(1), rider.id(), strong, "Costaud", Gender.MALE, 100, 0,
                MountPlace.EQUIPPED, OptionalInt.empty(), true));

        assertThat(maxPods(rider)).isGreaterThan(onFoot)
                .isEqualTo(inventories.sheetOf(rider, inventories.of(rider.id())).characteristics().maxPods());
    }

    @Test
    void aKeyringUsedAnotherDayComesBackFullAtLogin() {
        PlayerCharacter owner = characters.add(new CharacterDraft(ACCOUNT, new CharacterName("Portier"), Breed.IOP,
                Gender.MALE, new Level(1), new Progress(0, 0, 0), Colors.DEFAULT, Kamas.ZERO,
                new MapPosition(7411, 100)));
        ItemTemplate keyring = new ItemTemplate(Keyring.TEMPLATE_ID, "Trousseau de clefs", 24, ItemSuperType.QUEST, 1,
                0, 0, List.of(ItemEffect.fixed(Keyring.KEY_EFFECT, 1568)));
        inventories.give(owner.id(), keyring, 1, List.of(ItemEffect.fixed(ItemEffect.KEYRING_DAY, 1)));

        assertThat(select.selectCharacter(ACCOUNT, owner.id()).orElseThrow().inventory().items().getFirst().effects())
                .isEqualTo(keyring.effects());
        assertThat(inventoryRepository.load(owner.id()).items().getFirst().effects())
                .isEqualTo(keyring.effects());
    }

    private int maxPods(PlayerCharacter character) {
        return select.selectCharacter(ACCOUNT, character.id()).orElseThrow().characteristics().maxPods();
    }
}
