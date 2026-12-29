package fr.emu129.application.service.event;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.concurrent.ConcurrentHashMap;

import fr.emu129.application.port.out.ChatNotification;
import fr.emu129.application.port.out.EventRepository;
import fr.emu129.application.port.out.ItemTemplateRepository;
import fr.emu129.application.port.out.MonsterRepository;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.world.Disguises;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.item.EquipmentSlot;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.world.Appearance;

/**
 * La malédiction des monstres d'Halouine : celui qui en vainc un sans porter la Tête de Citwouille prend son allure
 * pendant quelques combats, ou jusqu'à ce qu'il batte un autre joueur.
 */
public final class MonsterCurses {

    /** Qui porte la Tête de Citwouille ne craint pas la malédiction. */
    static final int PROTECTIVE_HAT = 8162;
    /** Le Jack'O Lent et Terne ne se laisse approcher que des maudits. */
    static final int JACK_O_LANTERN = 3019;

    private final Map<Integer, Integer> curseByMonster;
    private final Map<Integer, Integer> gfxByCurse = new HashMap<>();
    private final Inventories inventories;
    private final ItemTemplateRepository templates;
    private final PresenceRegistry presence;
    private final Disguises disguises;
    /** La malédiction attend le retour sur la carte : le combat qui la donne n'en fait pas partie. */
    private final Map<CharacterId, Integer> pending = new ConcurrentHashMap<>();

    public MonsterCurses(EventRepository repository, MonsterRepository monsters, Inventories inventories,
                         ItemTemplateRepository templates, PresenceRegistry presence) {
        this.curseByMonster = Map.copyOf(repository.findCurses());
        monsters.findMonsters(curseByMonster.keySet()).forEach((id, monster) ->
                gfxByCurse.put(curseByMonster.get(id), monster.gfxId()));
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.templates = Objects.requireNonNull(templates, "templates");
        this.presence = Objects.requireNonNull(presence, "presence");
        this.disguises = new Disguises(presence);
    }

    public boolean isCursed(CharacterId characterId) {
        return curseOf(characterId).isPresent();
    }

    /** Un joueur a vaincu ces monstres. */
    public void defeated(CharacterId winner, Map<Integer, Integer> species) {
        species.keySet().stream().filter(curseByMonster::containsKey).sorted().findFirst()
                .filter(monster -> !inventories.of(winner).wornTemplateIds().contains(PROTECTIVE_HAT))
                .ifPresent(monster -> pending.put(winner, curseByMonster.get(monster)));
    }

    /** Battre un autre joueur lève la malédiction. */
    public void duelWon(CharacterId winner) {
        Inventory inventory = inventories.of(winner);
        inventories.apply(winner, inventory, inventory.endTransformation());
    }

    /** De retour sur sa carte, il prend l'allure de sa malédiction, ou retrouve la sienne. */
    public void backFromFight(CharacterId characterId) {
        Optional.ofNullable(pending.remove(characterId)).flatMap(templates::findById).ifPresent(curse -> {
            Inventory inventory = inventories.of(characterId);
            inventories.apply(characterId, inventory, inventory.startTransformation(curse));
        });
        OptionalInt look = lookOf(characterId);
        presence.find(characterId).ifPresent(player -> {
            Appearance before = player.appearance();
            Appearance after = look.isPresent() ? before.cursedAs(look.getAsInt()) : before.uncursed();
            if (!after.equals(before)) {
                disguises.change(player, appearance -> after);
            }
        });
    }

    /** L'allure de ce personnage quand il entre en jeu, par-dessus celle-ci. */
    public Appearance appearanceOf(CharacterId characterId, Appearance own) {
        OptionalInt look = lookOf(characterId);
        return look.isPresent() ? own.cursedAs(look.getAsInt()) : own;
    }

    public boolean mayAttack(CharacterId characterId, int monsterId) {
        return monsterId != JACK_O_LANTERN || isCursed(characterId);
    }

    /** Il a rejoint un monstre qu'il ne peut pas attaquer. */
    public void ignored(CharacterId characterId, int monsterId) {
        if (monsterId == JACK_O_LANTERN) {
            presence.find(characterId).ifPresent(player -> player.connection().notify(new ChatNotification.Information(
                    "Le Jack'O Lent et Terne ne vous accorde même pas un regard. Seul un être marqué par une "
                            + "malédiction pourrait prétendre l'affronter.")));
        }
    }

    private OptionalInt lookOf(CharacterId characterId) {
        return curseOf(characterId).map(curse -> gfxByCurse.get(curse.template().id()))
                .map(OptionalInt::of).orElse(OptionalInt.empty());
    }

    private Optional<Item> curseOf(CharacterId characterId) {
        return inventories.of(characterId).equippedIn(EquipmentSlot.TRANSFORMATION);
    }
}
