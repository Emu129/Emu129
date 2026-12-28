package fr.emu129.application.service.fight;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.random.RandomGenerator;
import java.util.stream.Collectors;

import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.ItemTemplateRepository;
import fr.emu129.application.port.out.MapNotification;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.MonsterRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.game.MapPopulations;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.item.EquipmentSlot;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.item.SoulStone;
import fr.emu129.domain.monster.MonsterGroup;
import fr.emu129.domain.monster.MonsterTemplate;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.Orientation;

/** Les pierres d'âme : elles se remplissent à la fin d'un combat, et relâchent leurs monstres dans une arène. */
public final class SoulArena implements SoulHunt {

    private static final int PERCENT = 100;

    private final PresenceRegistry presence;
    private final Inventories inventories;
    private final ItemTemplateRepository templates;
    private final MonsterRepository monsters;
    private final MapRepository maps;
    private final MapPopulations populations;

    public SoulArena(PresenceRegistry presence, Inventories inventories, ItemTemplateRepository templates,
                     MonsterRepository monsters, MapRepository maps, MapPopulations populations) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.templates = Objects.requireNonNull(templates, "templates");
        this.monsters = Objects.requireNonNull(monsters, "monsters");
        this.maps = Objects.requireNonNull(maps, "maps");
        this.populations = Objects.requireNonNull(populations, "populations");
    }

    /** Il lui faut une pierre assez puissante en main ; une réussite la remplace par une pierre pleine. */
    @Override
    public OptionalInt tryCapture(CharacterId hunter, int bonus, int mapId, List<SoulStone.Soul> souls,
                                  RandomGenerator random) {
        Inventory inventory = inventories.of(hunter);
        Optional<Item> held = inventory.equippedIn(EquipmentSlot.WEAPON);
        Optional<SoulStone> stone = held.flatMap(item -> SoulStone.of(item.template()))
                .filter(found -> found.holds(souls));
        if (stone.isEmpty() || SoulStone.isArena(mapId)
                || !monsters.findUncapturable(speciesOf(souls)).isEmpty()
                || random.nextInt(PERCENT) >= stone.get().chance() + bonus) {
            return OptionalInt.empty();
        }
        inventories.apply(hunter, inventory, inventory.remove(held.orElseThrow().id(), 1).orElseThrow());
        inventories.showSheet(hunter);
        return giveStone(hunter, souls);
    }

    /**
     * Donne une pierre qui retient ces âmes.
     *
     * @return son modèle ; vide s'il est inconnu
     */
    public OptionalInt giveStone(CharacterId owner, List<SoulStone.Soul> souls) {
        Optional<ItemTemplate> filled = templates.findById(SoulStone.filledWith(souls));
        filled.ifPresent(template -> inventories.give(owner, template, 1, SoulStone.effectsOf(souls)));
        return filled.map(template -> OptionalInt.of(template.id())).orElseGet(OptionalInt::empty);
    }

    /** Le groupe apparaît là où se tient le joueur, et ne reviendra pas une fois vaincu. */
    public void release(OnlinePlayer player, List<SoulStone.Soul> souls) {
        Map<Integer, MonsterTemplate> known = monsters.findMonsters(speciesOf(souls));
        List<MonsterGroup.Member> members = souls.stream()
                .filter(soul -> known.containsKey(soul.monsterId()) && known.get(soul.monsterId()).hasLevel(soul.level()))
                .map(soul -> new MonsterGroup.Member(known.get(soul.monsterId()), soul.level()))
                .toList();
        Optional<GameMap> map = maps.findById(player.mapId());
        if (members.isEmpty() || map.isEmpty()) {
            return;
        }
        MonsterGroup group = populations.addMonsterGroup(map.get(), player.cellId(), Orientation.DEFAULT, members, true);
        GameNotification appeared = new MapNotification.InhabitantsAppeared(List.of(), List.of(group));
        presence.playersOn(player.mapId()).forEach(witness -> witness.connection().notify(appeared));
    }

    private static Set<Integer> speciesOf(List<SoulStone.Soul> souls) {
        return souls.stream().map(SoulStone.Soul::monsterId).collect(Collectors.toUnmodifiableSet());
    }
}
