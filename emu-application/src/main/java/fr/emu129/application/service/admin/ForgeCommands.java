package fr.emu129.application.service.admin;

import static fr.emu129.application.service.admin.Replies.error;
import static fr.emu129.application.service.admin.Replies.number;
import static fr.emu129.application.service.admin.Replies.success;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.in.admin.ConsoleReply;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.service.character.Progressions;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.item.EquipmentSlot;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.InventoryChange;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.StatEffect;
import fr.emu129.domain.job.ForgePotion;
import fr.emu129.domain.job.Forgemagic;

/**
 * Forgemagie des maîtres du jeu sur un objet porté (toi par défaut, sinon par son nom), réussie à coup sûr :
 * <ul>
 *   <li>FM &lt;emplacement&gt; &lt;élément&gt; [1|25|50] : les dégâts et les vols de vie neutres de l'arme deviennent ceux
 *   de l'élément, comme avec une potion de ce niveau (50 par défaut : 85 % des dégâts gardés) ;</li>
 *   <li>FM &lt;emplacement&gt; &lt;caractéristique&gt; &lt;points&gt; : ajoute des points à une caractéristique,
 *   au-delà du maximum de l'objet s'il le faut (exotique ou « over »). Le malus contraire baisse d'abord.</li>
 * </ul>
 */
public final class ForgeCommands implements ConsoleCommands {

    static final String USAGE = "Usage : FM <emplacement> <caractéristique> <points> [personnage] "
            + "ou FM ARME <TERRE|FEU|EAU|AIR> [1|25|50] [personnage]";
    static final int MAX_POINTS = 1000;

    private static final Map<String, EquipmentSlot> SLOTS = new LinkedHashMap<>();
    private static final Map<String, Integer> ELEMENTS = new LinkedHashMap<>();
    private static final Map<String, StatEffect> STATS = new LinkedHashMap<>();
    private static final List<String> STAT_NAMES = new java.util.ArrayList<>();

    static {
        slot(EquipmentSlot.WEAPON, "ARME", "WEAPON");
        slot(EquipmentSlot.HAT, "COIFFE", "CHAPEAU", "HAT");
        slot(EquipmentSlot.CAPE, "CAPE", "SAC");
        slot(EquipmentSlot.AMULET, "AMULETTE", "AMULET");
        slot(EquipmentSlot.BELT, "CEINTURE", "BELT");
        slot(EquipmentSlot.BOOTS, "BOTTES", "BOOTS");
        slot(EquipmentSlot.LEFT_RING, "ANNEAU1", "ANNEAUG", "RING1");
        slot(EquipmentSlot.RIGHT_RING, "ANNEAU2", "ANNEAUD", "RING2");
        slot(EquipmentSlot.SHIELD, "BOUCLIER", "SHIELD");
        slot(EquipmentSlot.PET, "FAMILIER", "PET");
        slot(EquipmentSlot.DOFUS_1, "DOFUS1");
        slot(EquipmentSlot.DOFUS_2, "DOFUS2");
        slot(EquipmentSlot.DOFUS_3, "DOFUS3");
        slot(EquipmentSlot.DOFUS_4, "DOFUS4");
        slot(EquipmentSlot.DOFUS_5, "DOFUS5");
        slot(EquipmentSlot.DOFUS_6, "DOFUS6");

        // Dégâts élémentaires d'une arme (effets du client).
        ELEMENTS.put("EAU", 96);
        ELEMENTS.put("TERRE", 97);
        ELEMENTS.put("AIR", 98);
        ELEMENTS.put("FEU", 99);

        stat(StatEffect.ADD_VITALITY, "VITA", "VITALITE");
        stat(StatEffect.ADD_WISDOM, "SAGESSE", "SA");
        stat(StatEffect.ADD_STRENGTH, "FORCE", "FO");
        stat(StatEffect.ADD_INTELLIGENCE, "INTEL", "INTELLIGENCE", "IN");
        stat(StatEffect.ADD_CHANCE, "CHANCE", "CHA");
        stat(StatEffect.ADD_AGILITY, "AGI", "AGILITE", "AG");
        stat(StatEffect.ADD_ACTION_POINTS, "PA");
        stat(StatEffect.ADD_MOVEMENT_POINTS, "PM");
        stat(StatEffect.ADD_RANGE, "PO", "PORTEE");
        stat(StatEffect.ADD_SUMMONS, "INVO", "INVOCATIONS");
        stat(StatEffect.ADD_DAMAGE, "DO", "DOMMAGES");
        stat(StatEffect.ADD_DAMAGE_PERCENT, "%DO", "DOMMAGES%", "PUISSANCE");
        stat(StatEffect.ADD_HEALS, "SOINS", "SO");
        stat(StatEffect.ADD_CRITICAL_HITS, "CC", "CRITIQUE", "CRITIQUES");
        stat(StatEffect.ADD_INITIATIVE, "INI", "INITIATIVE");
        stat(StatEffect.ADD_PROSPECTION, "PP", "PROSPECTION");
        stat(StatEffect.ADD_PODS, "PODS");
        stat(StatEffect.ADD_TRAP_DAMAGE, "DOPIEGE", "PIEGE");
        stat(StatEffect.ADD_DAMAGE_REFLECTION, "RENVOI");
        stat(StatEffect.ADD_EARTH_RESISTANCE, "RETERRE");
        stat(StatEffect.ADD_FIRE_RESISTANCE, "REFEU");
        stat(StatEffect.ADD_WATER_RESISTANCE, "REEAU");
        stat(StatEffect.ADD_AIR_RESISTANCE, "REAIR");
        stat(StatEffect.ADD_NEUTRAL_RESISTANCE, "RENEUTRE");
        stat(StatEffect.ADD_EARTH_RESISTANCE_PERCENT, "%RETERRE", "RETERRE%");
        stat(StatEffect.ADD_FIRE_RESISTANCE_PERCENT, "%REFEU", "REFEU%");
        stat(StatEffect.ADD_WATER_RESISTANCE_PERCENT, "%REEAU", "REEAU%");
        stat(StatEffect.ADD_AIR_RESISTANCE_PERCENT, "%REAIR", "REAIR%");
        stat(StatEffect.ADD_NEUTRAL_RESISTANCE_PERCENT, "%RENEUTRE", "RENEUTRE%");
    }

    private final Inventories inventories;
    private final Progressions progressions;

    public ForgeCommands(Inventories inventories, Progressions progressions) {
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.progressions = Objects.requireNonNull(progressions, "progressions");
    }

    @Override
    public List<ConsoleCommand> commands() {
        return List.of(
                ConsoleCommand.of("FM", "FM <emplacement> <caractéristique> <points> | FM ARME <élément> [1|25|50]",
                        "forgemagie réussie à coup sûr sur un objet porté (toi par défaut, sinon [personnage] à la fin) : "
                        + "ajouter des points à une caractéristique, même au-delà du maximum, ou rendre une arme "
                        + "élémentaire", this::forge, "FORGEMAGIE"));
    }

    /** FM : forgemagie réussie à coup sûr sur un objet porté. */
    ConsoleReply forge(OnlinePlayer admin, List<String> arguments) {
        if (arguments.size() < 2) {
            return error(USAGE);
        }
        Optional<EquipmentSlot> slot = Optional.ofNullable(SLOTS.get(key(arguments.getFirst())));
        if (slot.isEmpty()) {
            return error("Emplacement inconnu « " + arguments.getFirst() + " ». Emplacements : "
                    + String.join(", ", List.of("ARME", "COIFFE", "CAPE", "AMULETTE", "CEINTURE", "BOTTES",
                    "ANNEAU1", "ANNEAU2", "BOUCLIER", "FAMILIER", "DOFUS1 à DOFUS6")) + ".");
        }
        String what = key(arguments.get(1));
        List<String> rest = arguments.subList(2, arguments.size());
        if (ELEMENTS.containsKey(what)) {
            return element(admin, slot.get(), what, rest);
        }
        Optional<StatEffect> stat = stat(what);
        if (stat.isEmpty()) {
            return error("Caractéristique inconnue « " + arguments.get(1) + " ». Caractéristiques : "
                    + String.join(", ", STAT_NAMES) + ", ou le numéro d'un effet ; éléments : "
                    + String.join(", ", ELEMENTS.keySet()) + ".");
        }
        Optional<Integer> points = rest.isEmpty() ? Optional.empty()
                : number(rest.getFirst()).filter(value -> value >= 1 && value <= MAX_POINTS);
        if (points.isEmpty() || rest.size() > 2) {
            return error("Usage : FM <emplacement> <caractéristique> <points 1 à " + MAX_POINTS + "> [personnage]");
        }
        return onWornItem(admin, slot.get(), rest.subList(1, rest.size()), (owner, item) -> {
            List<ItemEffect> effects = Forgemagic.withBonus(item.effects(), stat.get().effectId(), points.get());
            return Optional.of(new Forged(effects, "+" + points.get() + " " + what));
        });
    }

    private ConsoleReply element(OnlinePlayer admin, EquipmentSlot slot, String element, List<String> rest) {
        int level = 50;
        if (!rest.isEmpty() && number(rest.getFirst()).isPresent()) {
            Optional<Integer> chosen = number(rest.getFirst()).filter(value -> value == 1 || value == 25
                    || value == 50);
            if (chosen.isEmpty()) {
                return error("Niveau de potion : 1, 25 ou 50.");
            }
            level = chosen.get();
            rest = rest.subList(1, rest.size());
        }
        if (rest.size() > 1) {
            return error("Usage : FM ARME <TERRE|FEU|EAU|AIR> [1|25|50] [personnage]");
        }
        ForgePotion potion = new ForgePotion(0, ELEMENTS.get(element), level);
        return onWornItem(admin, slot, rest, (owner, item) -> Forgemagic.withElement(item.effects(), potion)
                .map(effects -> new Forged(effects, "effets neutres passés " + element.toLowerCase(Locale.ROOT)
                        + " (" + potion.keptDamagePercent() + " % gardés)")));
    }

    private ConsoleReply onWornItem(OnlinePlayer admin, EquipmentSlot slot, List<String> rest, Forge forge) {
        Optional<PlayerCharacter> target = rest.isEmpty()
                ? Optional.of(admin.character())
                : progressions.findByName(rest.getFirst());
        if (target.isEmpty()) {
            return error("Aucun personnage nommé " + rest.getFirst() + ".");
        }
        String owner = target.get().name().value();
        Inventory inventory = inventories.of(target.get().id());
        Optional<Item> item = inventory.equippedIn(slot);
        if (item.isEmpty()) {
            return error(owner + " ne porte rien sur cet emplacement.");
        }
        Optional<Forged> forged = forge.apply(owner, item.get());
        if (forged.isEmpty()) {
            return error(item.get().template().name() + " n'a ni dégâts ni vol de vie neutres à changer.");
        }
        inventories.apply(target.get().id(), inventory,
                List.of(new InventoryChange.EffectsChanged(item.get().id(), forged.get().effects())));
        return success(item.get().template().name() + " de " + owner + " : " + forged.get().summary() + ".");
    }

    private static Optional<StatEffect> stat(String name) {
        Optional<StatEffect> named = Optional.ofNullable(STATS.get(name));
        if (named.isPresent()) {
            return named;
        }
        return number(name).flatMap(StatEffect::fromEffectId).filter(StatEffect::isBonus);
    }

    private static String key(String text) {
        return java.text.Normalizer.normalize(text, java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toUpperCase(Locale.ROOT);
    }

    private static void slot(EquipmentSlot slot, String... names) {
        for (String name : names) {
            SLOTS.put(name, slot);
        }
    }

    private static void stat(StatEffect stat, String... names) {
        STAT_NAMES.add(names[0]);
        for (String name : names) {
            STATS.put(name, stat);
        }
    }

    private record Forged(List<ItemEffect> effects, String summary) {
    }

    @FunctionalInterface
    private interface Forge {
        Optional<Forged> apply(String owner, Item item);
    }
}
