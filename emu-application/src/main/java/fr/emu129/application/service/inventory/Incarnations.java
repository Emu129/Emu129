package fr.emu129.application.service.inventory;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;

import fr.emu129.application.port.out.CharacterNotification;
import fr.emu129.application.port.out.IncarnationRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.port.out.SpellbookRepository;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.world.Disguises;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.Spellbook;
import fr.emu129.domain.item.EquipmentSlot;
import fr.emu129.domain.item.Incarnation;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.InventoryChange;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.monster.SummonedMonster;
import fr.emu129.domain.world.Appearance;

/**
 * Les armes qui transforment leur porteur : tant qu'il en porte une, il a l'allure et les sorts de l'incarnation, va à
 * pied, et c'est l'arme qui gagne l'expérience de ses combats contre des monstres.
 */
public final class Incarnations {

    /** « Entre deux incarnations vous devez vous reposer au moins une minute. » */
    static final Duration REST = Duration.ofMinutes(1);

    private final Map<Integer, Incarnation> byWeapon;
    private final Inventories inventories;
    private final PresenceRegistry presence;
    private final Disguises disguises;
    private final SpellbookRepository spellbooks;
    private final Clock clock;
    private final Map<CharacterId, Instant> lastIncarnations = new ConcurrentHashMap<>();
    private volatile Consumer<CharacterId> dismount = rider -> {
    };

    /** @param spellbooks sorts propres des personnages, qu'ils retrouvent en quittant l'incarnation */
    public Incarnations(IncarnationRepository incarnations, Inventories inventories, PresenceRegistry presence,
                        SpellbookRepository spellbooks, Clock clock) {
        this.byWeapon = incarnations.findAll().stream()
                .collect(Collectors.toUnmodifiableMap(Incarnation::weaponTemplateId, Function.identity()));
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.presence = Objects.requireNonNull(presence, "presence");
        this.disguises = new Disguises(presence);
        this.spellbooks = Objects.requireNonNull(spellbooks, "spellbooks");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    /** @param listener fait descendre de sa dragodinde celui qui s'incarne */
    public void dismountWith(Consumer<CharacterId> listener) {
        dismount = Objects.requireNonNull(listener, "listener");
    }

    public boolean isIncarnated(CharacterId characterId) {
        return wornIn(inventories.of(characterId)).isPresent();
    }

    /** Les sorts de l'incarnation que porte ce personnage ; vide s'il a les siens. */
    public Optional<Spellbook> spellbookOf(CharacterId characterId) {
        return wornIn(inventories.of(characterId)).map(Worn::spellbook);
    }

    /** Le monstre dont ce personnage a la vie et les forces en combat ; vide s'il a les siennes. */
    public Optional<SummonedMonster> bodyOf(CharacterId characterId) {
        return wornIn(inventories.of(characterId)).flatMap(worn -> worn.kind().body());
    }

    /** L'allure de ce personnage quand il entre en jeu. */
    public Appearance appearanceOf(CharacterId characterId) {
        return wornIn(inventories.of(characterId)).map(worn -> Appearance.NORMAL.incarnatedAs(worn.kind().gfxId()))
                .orElse(Appearance.NORMAL);
    }

    /** Les sorts avec lesquels chacun combat : ceux de son incarnation, ou les siens. */
    public SpellbookRepository fightingSpellbooks() {
        return fightingSpellbooks(UnaryOperator.identity());
    }

    /** @param fighting ceux de ses propres sorts qui servent en combat */
    public SpellbookRepository fightingSpellbooks(UnaryOperator<Spellbook> fighting) {
        return new SpellbookRepository() {
            @Override
            public Spellbook load(CharacterId owner) {
                return spellbookOf(owner).orElseGet(() -> fighting.apply(spellbooks.load(owner)));
            }

            @Override
            public void save(CharacterId owner, Spellbook spellbook) {
                spellbooks.save(owner, spellbook);
            }
        };
    }

    /** Un joueur a changé d'équipement : il s'incarne, change d'incarnation ou redevient lui-même. */
    public void gearChanged(CharacterId characterId, Inventory before, Inventory after) {
        Optional<Integer> left = wornIn(before).map(worn -> worn.kind().weaponTemplateId());
        Optional<Worn> taken = wornIn(after);
        Optional<OnlinePlayer> player = presence.find(characterId);
        if (player.isEmpty() || left.equals(taken.map(worn -> worn.kind().weaponTemplateId()))) {
            return;
        }
        if (player.get().appearance().incarnated()) {
            lastIncarnations.put(characterId, clock.instant());
            disguises.change(player.get(), Appearance::revealed);
            tellSpells(characterId, spellbooks.load(characterId));
        }
        taken.ifPresent(worn -> {
            if (mustRest(characterId)) {
                player.get().connection().notify(new CharacterNotification.IncarnationTooSoon());
                inventories.apply(characterId, after,
                        List.of(new InventoryChange.Moved(worn.weapon().id(), Optional.empty())));
            } else {
                incarnate(characterId, after, worn);
            }
        });
    }

    private void incarnate(CharacterId characterId, Inventory inventory, Worn worn) {
        if (!Incarnation.isAwake(worn.weapon())) {
            inventories.apply(characterId, inventory, List.of(new InventoryChange.EffectsChanged(worn.weapon().id(),
                    worn.kind().gaining(worn.weapon(), 0))));
        }
        dismount.accept(characterId);
        presence.find(characterId).ifPresent(player -> disguises.change(player,
                appearance -> appearance.incarnatedAs(worn.kind().gfxId())));
        tellSpells(characterId, worn.spellbook());
    }

    private boolean mustRest(CharacterId characterId) {
        Instant last = lastIncarnations.get(characterId);
        return last != null && clock.instant().isBefore(last.plus(REST));
    }

    /**
     * L'arme prend pour elle l'expérience que ce joueur a gagnée en combattant des monstres.
     *
     * @return faux s'il n'est pas incarné : l'expérience est pour lui
     */
    public boolean absorb(CharacterId characterId, long gained) {
        Inventory inventory = inventories.of(characterId);
        Optional<Worn> found = wornIn(inventory);
        found.ifPresent(worn -> {
            Inventory after = inventories.apply(characterId, inventory, List.of(new InventoryChange.EffectsChanged(
                    worn.weapon().id(), worn.kind().gaining(worn.weapon(), gained))));
            Spellbook stronger = wornIn(after).orElseThrow().spellbook();
            if (!stronger.equals(worn.spellbook())) {
                tellSpells(characterId, stronger);
            }
        });
        return found.isPresent();
    }

    private void tellSpells(CharacterId characterId, Spellbook spellbook) {
        presence.find(characterId).ifPresent(player ->
                player.connection().notify(new CharacterNotification.SpellsChanged(spellbook)));
    }

    private Optional<Worn> wornIn(Inventory inventory) {
        return inventory.equippedIn(EquipmentSlot.WEAPON).flatMap(weapon ->
                Optional.ofNullable(byWeapon.get(weapon.template().id())).map(kind -> new Worn(kind, weapon)));
    }

    private record Worn(Incarnation kind, Item weapon) {
        Spellbook spellbook() {
            return kind.spellbookOf(weapon);
        }
    }
}
