package fr.emu129.application.service.character;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiConsumer;

import fr.emu129.application.port.out.CharacterNotification;
import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.application.port.out.ExperienceRepository;
import fr.emu129.application.port.out.ItemNotification;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.deed.DeedAnnouncer;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.domain.achievement.Deed;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.BreedProgression;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterSheet;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.LevelGains;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.SpellTemplate;
import fr.emu129.domain.character.Spellbook;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.InventoryChange;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.npc.AnswerAction;

/**
 * Enregistre la progression d'un personnage, en jeu ou non, et la montre au joueur s'il est connecté.
 * Partagé par les cas d'usage qui touchent au niveau, aux points et aux sorts.
 */
public final class Progressions {

    /** Ce qui reste d'une caractéristique plus haute quand un joueur ne veut perdre aucun point de parchemin. */
    private static final int KEPT_CHARACTERISTIC = 101;

    private final CharacterRepository characters;
    private final PresenceRegistry presence;
    private final ExperienceRepository experience;
    private final Spellbooks spellbooks;
    private final Inventories inventories;
    private final LevelGains gains;
    private final DeedAnnouncer deeds = new DeedAnnouncer();

    /** Avec les points par niveau de la 1.29. */
    public Progressions(CharacterRepository characters, PresenceRegistry presence, ExperienceRepository experience,
                        Spellbooks spellbooks, Inventories inventories) {
        this(characters, presence, experience, spellbooks, inventories, LevelGains.CLASSIC);
    }

    /** @param gains points gagnés à chaque niveau sur ce serveur */
    public Progressions(CharacterRepository characters, PresenceRegistry presence, ExperienceRepository experience,
                        Spellbooks spellbooks, Inventories inventories, LevelGains gains) {
        this.gains = Objects.requireNonNull(gains, "gains");
        this.characters = Objects.requireNonNull(characters, "characters");
        this.presence = Objects.requireNonNull(presence, "presence");
        this.experience = Objects.requireNonNull(experience, "experience");
        this.spellbooks = Objects.requireNonNull(spellbooks, "spellbooks");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
    }

    /** Prévient listener de ce que font les personnages, pour leurs succès. */
    public void onDeed(BiConsumer<CharacterId, Deed> listener) {
        deeds.listen(listener);
    }

    /** Le personnage, à jour s'il est en jeu. */
    public Optional<PlayerCharacter> find(CharacterId id) {
        return presence.find(id).map(OnlinePlayer::character).or(() -> characters.findById(id));
    }

    /** Le personnage qui porte ce nom, en jeu ou non, sans tenir compte des majuscules. */
    public Optional<PlayerCharacter> findByName(String name) {
        return presence.findByName(name).map(OnlinePlayer::character).or(() -> characters.findByName(name));
    }

    /**
     * Place le personnage à un autre niveau. En montant, il gagne les points des niveaux passés, apprend
     * les sorts de sa classe et retrouve toute sa vie ; en descendant, il retire tout son équipement, ses
     * caractéristiques et ses sorts repartent de zéro (il récupère tous les points de son nouveau niveau).
     *
     * @return vide si le personnage n'existe pas
     */
    public Optional<LevelChange> changeLevel(CharacterId id, Level level) {
        Optional<PlayerCharacter> found = find(id);
        if (found.isEmpty()) {
            return Optional.empty();
        }
        PlayerCharacter before = found.get();
        boolean lowered = level.value() < before.level().value();
        PlayerCharacter after = before.atLevel(level, experience.load(), gains);
        BreedProgression progression = spellbooks.progressionOf(before);
        Spellbook spellbook = spellbooks.load(id);
        if (lowered) {
            spellbook = spellbook.resetFor(progression, level);
        }
        Spellbook.Learning learning = spellbook.learnAvailable(progression, level);
        spellbooks.save(id, learning.spellbook());
        save(after);
        if (level.value() > before.level().value()) {
            inventories.restoreLife(id);
        }

        int unequipped = 0;
        if (lowered) {
            Inventory inventory = inventories.of(id);
            List<InventoryChange> changes = inventory.unequipAll();
            unequipped = (int) inventory.items().stream().filter(Item::isEquipped).count();
            inventories.apply(id, inventory, changes);
        }
        presence.find(id).ifPresent(player -> {
            player.connection().notify(new CharacterNotification.LevelChanged(level.value()));
            player.connection().notify(new CharacterNotification.SpellsChanged(
                    spellbooks.shown(id, learning.spellbook())));
            learning.learned().forEach(spell -> player.connection()
                    .notify(new CharacterNotification.SpellLearned(spell.id())));
            showSheet(player);
        });
        deeds.announce(id, new Deed.LevelReached(level.value()));
        return Optional.of(new LevelChange(before, after, learning.learned(), unequipped));
    }

    /**
     * Remet ses caractéristiques à zéro : il récupère tous les points de caractéristiques de son niveau.
     *
     * @return le personnage après la remise à zéro ; vide s'il n'existe pas
     */
    public Optional<PlayerCharacter> resetCharacteristics(CharacterId id) {
        Optional<PlayerCharacter> reset = find(id).map(character -> character.withCharacteristicsReset(gains));
        reset.ifPresent(character -> {
            save(character);
            showSheet(id);
        });
        return reset;
    }

    /** Un PNJ lui permet de répartir de nouveau ses points. */
    public void reset(CharacterId id, AnswerAction.Reset.Kind kind) {
        if (kind == AnswerAction.Reset.Kind.SPELLS) {
            resetSpells(id);
            return;
        }
        find(id).map(character -> kind == AnswerAction.Reset.Kind.CHARACTERISTICS
                ? character.withCharacteristicsForgotten(gains)
                : character.withCharacteristicsCappedAt(KEPT_CHARACTERISTIC, spellbooks.progressionOf(character).costs()))
                .ifPresent(character -> {
                    save(character);
                    showSheet(id);
                });
    }

    /**
     * Fait oublier à ce joueur tous les niveaux d'un sort : il récupère les points de sorts qu'ils lui ont coûtés.
     *
     * @return faux si le sort lui est inconnu, est déjà au niveau 1, ou si les sorts de sa classe montent seuls
     */
    public boolean forgetSpell(CharacterId id, int spellId) {
        Spellbook before = spellbooks.load(id);
        Optional<Spellbook> after = before.forget(spellId);
        Optional<PlayerCharacter> character = find(id);
        if (after.isEmpty() || character.isEmpty()
                || spellbooks.progressionOf(character.get()).automaticRanks()) {
            return false;
        }
        int level = before.find(spellId).orElseThrow().level();
        // Passer du niveau n - 1 au niveau n coûte n - 1 points.
        int points = level * (level - 1) / 2;
        spellbooks.save(id, after.get());
        save(character.get().gainingPoints(0, points));
        presence.find(id).ifPresent(player -> {
            player.connection().notify(new CharacterNotification.SpellsChanged(
                    spellbooks.shown(id, after.get())));
            player.connection().notify(new CharacterNotification.SpellLevelForgotten(level, points));
        });
        showSheet(id);
        return true;
    }

    /**
     * Remet ses sorts à zéro : ceux de sa classe repartent au niveau 1 (ils gardent leur case) et il récupère tous
     * les points de sorts de son niveau. Les sorts hors de sa classe ne sont pas touchés.
     *
     * @return le personnage après la remise à zéro ; vide s'il n'existe pas
     */
    public Optional<PlayerCharacter> resetSpells(CharacterId id) {
        Optional<PlayerCharacter> found = find(id);
        if (found.isEmpty()) {
            return found;
        }
        PlayerCharacter after = found.get().withSpellPointsReset(gains);
        BreedProgression progression = spellbooks.progressionOf(after);
        Spellbook spellbook = spellbooks.load(id).resetFor(progression, after.level());
        if (progression.automaticRanks()) {
            spellbook = spellbook.learnAvailable(progression, after.level()).spellbook();
        }
        Spellbook shown = spellbooks.shown(id, spellbook);
        spellbooks.save(id, spellbook);
        save(after);
        presence.find(id).ifPresent(player -> {
            player.connection().notify(new CharacterNotification.SpellsChanged(shown));
            showSheet(player);
        });
        return Optional.of(after);
    }

    /**
     * Change la classe d'un personnage hors du jeu. Il garde son niveau, ses objets, qui retournent tous dans son sac, et
     * les points de ses parchemins. Il récupère tous ses points et prend les sorts de sa nouvelle classe.
     */
    public void changeBreed(CharacterId id, Breed breed) {
        PlayerCharacter before = characters.findById(id).orElseThrow();
        PlayerCharacter after = before.ofBreed(breed, gains);
        Inventory inventory = inventories.of(id);
        inventories.apply(id, inventory, inventory.unequipAll());
        spellbooks.save(id, spellbooks.load(id).changingBreed(before.breed(), spellbooks.progressionOf(before), breed,
                spellbooks.progressionOf(after), after.level()));
        characters.updateBreed(id, breed);
        characters.updateProgression(after);
    }

    /**
     * Ajoute de l'expérience ; s'il passe un ou plusieurs niveaux, il les monte comme avec
     * {@link #changeLevel}. S'il a verrouillé son expérience, il n'en gagne pas.
     *
     * @return le personnage après le gain ; vide s'il n'existe pas
     */
    public Optional<PlayerCharacter> gainExperience(CharacterId id, long gained) {
        Optional<PlayerCharacter> found = find(id);
        if (found.isEmpty() || gained <= 0 || isExperienceLocked(id)) {
            return found;
        }
        PlayerCharacter richer = found.get().gainingExperience(gained);
        save(richer);
        Level reached = experience.load().levelFor(richer.progress().experience());
        if (reached.value() > richer.level().value()) {
            changeLevel(id, reached);
        } else {
            presence.find(id).ifPresent(this::showSheet);
        }
        return find(id);
    }

    /** S'il a verrouillé son expérience : il n'en gagne plus. */
    public boolean isExperienceLocked(CharacterId id) {
        return characters.isExperienceLocked(id);
    }

    public void lockExperience(CharacterId id, boolean locked) {
        characters.updateExperienceLock(id, locked);
    }

    /** Enregistre la progression du personnage et la garde à jour dans sa présence en jeu. */
    public void save(PlayerCharacter character) {
        characters.updateProgression(character);
        presence.find(character.id()).ifPresent(player -> presence.place(player.withCharacter(character)));
    }

    /** Envoie au joueur sa fiche et ses pods, qui dépendent de ses caractéristiques. */
    public void showSheet(CharacterId id) {
        presence.find(id).ifPresent(this::showSheet);
    }

    private void showSheet(OnlinePlayer player) {
        Inventory inventory = inventories.of(player.character().id());
        CharacterSheet sheet = inventories.sheetOf(player.character(), inventory);
        inventories.tellSheet(player, sheet);
        player.connection().notify(new ItemNotification.PodsChanged(inventory.usedPods(),
                sheet.characteristics().maxPods()));
    }

    /**
     * Un changement de niveau.
     *
     * @param learned    sorts appris en montant
     * @param unequipped objets retirés en descendant
     */
    public record LevelChange(PlayerCharacter before, PlayerCharacter after, List<SpellTemplate> learned,
                              int unequipped) {
        public LevelChange {
            Objects.requireNonNull(before, "before");
            Objects.requireNonNull(after, "after");
            learned = List.copyOf(learned);
        }

        public boolean lowered() {
            return after.level().value() < before.level().value();
        }
    }
}
