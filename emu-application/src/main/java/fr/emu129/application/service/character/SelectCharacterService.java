package fr.emu129.application.service.character;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.Predicate;

import fr.emu129.application.port.in.character.SelectCharacterUseCase;
import fr.emu129.application.port.in.character.SelectedCharacter;
import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.application.port.out.DomainEventPublisher;
import fr.emu129.application.port.out.InventoryRepository;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.job.Jobs;
import fr.emu129.application.service.vitality.Lives;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterSelected;
import fr.emu129.domain.character.Characteristics;
import fr.emu129.domain.character.Energy;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Stats;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.InventoryChange;
import fr.emu129.domain.item.Keyring;
import fr.emu129.domain.item.LivingItems;

public final class SelectCharacterService implements SelectCharacterUseCase {

    private static final int COMFORTABLE_REST = 2;

    private final CharacterRepository characters;
    private final InventoryRepository inventories;
    private final Inventories bonuses;
    private final DomainEventPublisher events;
    private final Spellbooks spellbooks;
    private final Optional<Jobs> jobs;
    private final Clock clock;
    private final Predicate<PlayerCharacter> comfort;

    /**
     * @param bonuses bonus du personnage : équipement, dragodinde chevauchée, métiers
     * @param jobs    métiers des personnages, pour leur livre des métiers ; vide pour aucun
     */
    public SelectCharacterService(CharacterRepository characters, InventoryRepository inventories,
                                  Inventories bonuses, DomainEventPublisher events, Spellbooks spellbooks,
                                  Optional<Jobs> jobs) {
        this(characters, inventories, bonuses, events, spellbooks, jobs, Clock.systemUTC());
    }

    /** @param clock heure qui décide de l'humeur des objets vivants (maigres après trois jours sans repas) */
    public SelectCharacterService(CharacterRepository characters, InventoryRepository inventories,
                                  Inventories bonuses, DomainEventPublisher events, Spellbooks spellbooks,
                                  Optional<Jobs> jobs, Clock clock) {
        this(characters, inventories, bonuses, events, spellbooks, jobs, clock, character -> false);
    }

    /** @param comfort vrai si le personnage est là où l'énergie revient deux fois plus vite pendant une déconnexion */
    public SelectCharacterService(CharacterRepository characters, InventoryRepository inventories,
                                  Inventories bonuses, DomainEventPublisher events, Spellbooks spellbooks,
                                  Optional<Jobs> jobs, Clock clock, Predicate<PlayerCharacter> comfort) {
        this.comfort = Objects.requireNonNull(comfort, "comfort");
        this.bonuses = Objects.requireNonNull(bonuses, "bonuses");
        this.jobs = Objects.requireNonNull(jobs, "jobs");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.characters = Objects.requireNonNull(characters, "characters");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.events = Objects.requireNonNull(events, "events");
        this.spellbooks = Objects.requireNonNull(spellbooks, "spellbooks");
    }

    @Override
    public Optional<SelectedCharacter> selectCharacter(AccountId accountId, CharacterId characterId) {
        return characters.findById(characterId)
                .filter(character -> character.belongsTo(accountId))
                .map(saved -> {
                    PlayerCharacter energetic = withRestedEnergy(saved);
                    PlayerCharacter character = Lives.rested(characters, energetic, clock.instant());
                    events.publish(new CharacterSelected(character));
                    Inventory inventory = upToDate(character.id(), inventories.load(character.id()));
                    Stats bonus = bonuses.bonusOf(character.id(), inventory);
                    return new SelectedCharacter(character, inventory, Characteristics.of(character, bonus),
                            spellbooks.shown(character.id(), spellbooks.of(character)),
                            jobs.map(known -> known.bookOf(character.id())).orElse(List.of()),
                            jobs.map(known -> known.currentJob(character.id())).orElse(OptionalInt.empty()),
                            character.energy().points() - saved.energy().points(),
                            saved.lifeLost() - character.lifeLost());
                });
    }

    /** L'énergie regagnée hors du jeu : un point par minute, deux dans une maison ou une taverne. */
    private PlayerCharacter withRestedEnergy(PlayerCharacter saved) {
        long minutes = characters.findRestStart(saved.id())
                .map(since -> Duration.between(since, clock.instant()).toMinutes()).orElse(0L);
        Energy energy = saved.energy().plus(
                comfort.test(saved) ? minutes * COMFORTABLE_REST : minutes);
        if (energy.equals(saved.energy())) {
            return saved;
        }
        characters.updateEnergy(saved.id(), energy);
        return saved.withEnergy(energy);
    }

    /**
     * Les objets vivants arrivent avec leur humeur du moment, et les trousseaux entamés un autre jour avec toutes
     * leurs clefs ; le tout est sauvegardé.
     */
    private Inventory upToDate(CharacterId owner, Inventory inventory) {
        List<InventoryChange.EffectsChanged> changes =
                new ArrayList<>(LivingItems.refreshMoods(inventory, clock.instant()));
        changes.addAll(Keyring.recharge(inventory, LocalDate.now(clock.withZone(ZoneId.systemDefault()))));
        if (changes.isEmpty()) {
            return inventory;
        }
        changes.forEach(changed -> inventories.updateEffects(changed.itemId(), changed.effects()));
        return inventories.load(owner);
    }
}
