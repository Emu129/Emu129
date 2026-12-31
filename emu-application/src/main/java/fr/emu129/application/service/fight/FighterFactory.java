package fr.emu129.application.service.fight;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.Function;

import fr.emu129.application.port.out.CombatDataRepository;
import fr.emu129.application.port.out.MonsterRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.SpellbookRepository;
import fr.emu129.application.service.guild.TaxCollectorProfile;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterSheet;
import fr.emu129.domain.character.Characteristics;
import fr.emu129.domain.character.SpellSlot;
import fr.emu129.domain.character.Stat;
import fr.emu129.domain.conquest.Prism;
import fr.emu129.domain.fight.CombatCatalog;
import fr.emu129.domain.fight.Combatant;
import fr.emu129.domain.fight.FightTeam;
import fr.emu129.domain.fight.FightType;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.fight.FighterStats;
import fr.emu129.domain.fight.Gear;
import fr.emu129.domain.fight.GearSpellModifiers;
import fr.emu129.domain.fight.Weapon;
import fr.emu129.domain.guild.TaxCollector;
import fr.emu129.domain.item.EquipmentSlot;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.SourceGift;
import fr.emu129.domain.monster.MonsterGradeStats;
import fr.emu129.domain.monster.MonsterGroup;
import fr.emu129.domain.monster.MonsterTemplate;
import fr.emu129.domain.monster.Resistances;
import fr.emu129.domain.monster.SummonedMonster;
import fr.emu129.domain.spell.Spell;
import fr.emu129.domain.spell.SpellLevel;

/**
 * Crée les combattants : joueurs et monstres au début du combat, invocations en cours de combat. Donne aussi au
 * combat les sorts des pièges et des glyphes.
 */
final class FighterFactory implements CombatCatalog {

    /** Monstre dont la base n'a pas les caractéristiques du grade : de quoi combattre quand même. */
    private static final int FALLBACK_LIFE_PER_LEVEL = 10;
    private static final int FALLBACK_ACTION_POINTS = 6;
    private static final int FALLBACK_MOVEMENT_POINTS = 3;

    private static final int COLLECTOR_ACTION_POINTS = 6;
    private static final int COLLECTOR_MOVEMENT_POINTS = 5;
    private static final int COLLECTOR_LEVELS_PER_RESISTANCE = 2;
    private static final int MAX_COLLECTOR_RESISTANCE = 50;

    /** Caractéristiques du monstre 1097 du client ; points d'action et sorts des émulateurs, faute de mieux. */
    private static final int PRISM_LIFE_PER_LEVEL = 1000;
    private static final int PRISM_BASE_FORCE = 75;
    private static final int PRISM_FORCE_PER_LEVEL = 5;
    private static final int PRISM_RESISTANCE_PER_LEVEL = 10;
    private static final int PRISM_ACTION_POINTS = 6;
    private static final List<Integer> PRISM_SPELLS = List.of(56, 24, 157, 63, 8, 81);

    private final CombatDataRepository combatData;
    private final MonsterRepository monsters;
    private final Inventories inventories;
    private final SpellbookRepository spellbooks;
    private volatile Function<CharacterId, Optional<SummonedMonster>> bodies = player -> Optional.empty();

    FighterFactory(CombatDataRepository combatData, MonsterRepository monsters, Inventories inventories,
                   SpellbookRepository spellbooks) {
        this.combatData = Objects.requireNonNull(combatData, "combatData");
        this.monsters = Objects.requireNonNull(monsters, "monsters");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.spellbooks = Objects.requireNonNull(spellbooks, "spellbooks");
    }

    @Override
    public Optional<SpellLevel> spellLevel(int spellId, int level) {
        return combatData.findSpell(spellId).flatMap(spell -> spell.level(level));
    }

    @Override
    public Optional<Fighter> summon(int monsterId, int grade, long id, FightTeam team, int cellId) {
        MonsterTemplate template = monsters.findMonsters(List.of(monsterId)).get(monsterId);
        if (template == null) {
            return Optional.empty();
        }
        Optional<MonsterGradeStats> stats = combatData.findMonsterGrades(monsterId).stream()
                .filter(found -> found.grade() == grade).findFirst();
        int level = stats.map(MonsterGradeStats::level).orElse(1);
        Fighter monster = monsterFighter(id, new MonsterGroup.Member(template, level), cellId);
        return Optional.of(team == monster.team() ? monster : monster.inTeam(team));
    }

    /** @param bodies monstre dont un joueur incarné prend la vie et les forces ; vide pour les autres */
    void embodyWith(Function<CharacterId, Optional<SummonedMonster>> bodies) {
        this.bodies = Objects.requireNonNull(bodies, "bodies");
    }

    /** Un joueur, avec sa vie, ses sorts et ce que son équipement lui apporte, contre des monstres. */
    Fighter playerFighter(OnlinePlayer player, int cellId) {
        return playerFighter(player, cellId, FightType.PVM);
    }

    /** Un joueur dans un combat de ce type : les dons de la Source ne comptent que contre les monstres. */
    Fighter playerFighter(OnlinePlayer player, int cellId, FightType type) {
        Inventory owned = inventories.of(player.character().id());
        Fighter own = ownFighter(player, cellId, type == FightType.PVM ? owned : SourceGift.withoutGift(owned));
        return bodies.apply(player.character().id()).flatMap(this::statsOf)
                .map(stats -> embodied(own, stats, own.combatant(), own.spells())).orElse(own);
    }

    /** Un joueur qui tient le rôle de ce monstre : il en a l'allure, la vie, les forces et les sorts. */
    Fighter actorFighter(OnlinePlayer player, int cellId, SummonedMonster role) {
        Fighter own = playerFighter(player, cellId);
        MonsterTemplate played = monsters.findMonsters(List.of(role.monsterId())).get(role.monsterId());
        return statsOf(role).filter(stats -> played != null && own.combatant() instanceof Combatant.Player)
                .map(stats -> embodied(own, stats, ((Combatant.Player) own.combatant()).playing(role, played.gfxId()),
                        spellsOf(stats)))
                .orElse(own);
    }

    private Optional<MonsterGradeStats> statsOf(SummonedMonster body) {
        return combatData.findMonsterGrades(body.monsterId()).stream()
                .filter(stats -> stats.grade() == body.grade()).findFirst();
    }

    @Override
    public List<SpellLevel> passivesOf(Fighter fighter) {
        if (fighter.combatant() instanceof Combatant.Monster monster) {
            return passivesOf(new SummonedMonster(monster.monster().id(), monster.grade()));
        }
        if (!(fighter.combatant() instanceof Combatant.Player player)) {
            return List.of();
        }
        if (player.role().isPresent()) {
            return passivesOf(player.role().get());
        }
        return spellbooks.load(player.character().id()).slots().stream()
                .flatMap(slot -> combatData.findSpell(slot.spellId()).filter(Spell::passive)
                        .flatMap(spell -> spell.level(slot.level())).stream()).toList();
    }

    private List<SpellLevel> passivesOf(SummonedMonster monster) {
        return statsOf(monster).stream().flatMap(stats -> stats.spells().stream())
                .flatMap(known -> combatData.findSpell(known.spellId()).filter(Spell::passive)
                        .flatMap(spell -> spell.level(known.level())).stream()).toList();
    }

    private Map<Integer, SpellLevel> spellsOf(MonsterGradeStats stats) {
        Map<Integer, SpellLevel> spells = new HashMap<>();
        for (MonsterGradeStats.MonsterSpell known : stats.spells()) {
            combatData.findSpell(known.spellId()).filter(spell -> !spell.passive())
                    .flatMap(spell -> spell.level(known.level())).ifPresent(level -> spells.put(known.spellId(), level));
        }
        return spells;
    }

    private static Fighter embodied(Fighter own, MonsterGradeStats stats, Combatant combatant,
                                    Map<Integer, SpellLevel> spells) {
        int life = Math.max(1, stats.life());
        return new Fighter(own.id(), own.team(), combatant, own.level(), own.cellId(), life, life,
                stats.actionPoints(), stats.movementPoints(), stats.initiative(), stats.resistances(),
                FighterStats.ofMonster(stats.characteristics()), spells, false, false);
    }

    private Fighter ownFighter(OnlinePlayer player, int cellId, Inventory inventory) {
        CharacterSheet sheet = inventories.sheetOf(player.character(), inventory);
        Characteristics stats = sheet.characteristics();
        Resistances resistances = new Resistances(stats.total(Stat.NEUTRAL_RESISTANCE_PERCENT),
                stats.total(Stat.EARTH_RESISTANCE_PERCENT), stats.total(Stat.FIRE_RESISTANCE_PERCENT),
                stats.total(Stat.WATER_RESISTANCE_PERCENT), stats.total(Stat.AIR_RESISTANCE_PERCENT),
                stats.total(Stat.ACTION_POINT_DODGE), stats.total(Stat.MOVEMENT_POINT_DODGE));
        FighterStats fighterStats = new FighterStats(stats.total(Stat.STRENGTH), stats.total(Stat.INTELLIGENCE),
                stats.total(Stat.CHANCE), stats.total(Stat.AGILITY), stats.total(Stat.DAMAGE),
                stats.total(Stat.DAMAGE_PERCENT), stats.total(Stat.HEALS), stats.total(Stat.CRITICAL_HITS),
                stats.total(Stat.RANGE), stats.total(Stat.NEUTRAL_RESISTANCE), stats.total(Stat.EARTH_RESISTANCE),
                stats.total(Stat.FIRE_RESISTANCE), stats.total(Stat.WATER_RESISTANCE),
                stats.total(Stat.AIR_RESISTANCE), stats.total(Stat.WISDOM), stats.prospection());
        List<ItemEffect> worn = inventory.items().stream().filter(Item::isEquipped)
                .flatMap(item -> item.effects().stream()).toList();
        Map<Integer, SpellLevel> spells = new HashMap<>();
        for (SpellSlot slot : spellbooks.load(player.character().id()).slots()) {
            combatData.findSpell(slot.spellId()).filter(spell -> !spell.passive())
                    .flatMap(spell -> spell.level(slot.level()))
                    .ifPresent(level -> spells.put(slot.spellId(), GearSpellModifiers.apply(level, worn)));
        }
        int maxLife = Math.max(1, stats.maxLife());
        return new Fighter(player.character().id().value(), FightTeam.CHALLENGERS,
                new Combatant.Player(sheet.character(), player.accessories(), player.mount(), weaponOf(inventory),
                        gearOf(stats), player.appearance().incarnated() ? player.appearance().morph()
                        : OptionalInt.empty()).tinted(sheet.character().colors().seen(player.appearance().isBlushing())),
                sheet.character().level().value(),
                cellId, Math.clamp(stats.life(), 1, maxLife), maxLife, Math.max(0, stats.actionPoints()),
                Math.max(0, stats.movementPoints()), stats.initiative(), resistances, fighterStats, spells, false,
                false);
    }

    /** Ce que l'équipement apporte en combat en plus des caractéristiques de la fiche. */
    private static Gear gearOf(Characteristics stats) {
        return new Gear(stats.total(Stat.PHYSICAL_DAMAGE), stats.total(Stat.PHYSICAL_REDUCTION),
                stats.total(Stat.MAGIC_REDUCTION), stats.total(Stat.CRITICAL_FAILURES), stats.total(Stat.SUMMONS),
                stats.total(Stat.DAMAGE_REFLECTION), stats.total(Stat.TRAP_DAMAGE),
                stats.total(Stat.TRAP_DAMAGE_PERCENT), stats.total(Stat.FINAL_DAMAGE_PERCENT),
                new Gear.Elemental(stats.total(Stat.NEUTRAL_PVP_RESISTANCE_PERCENT),
                        stats.total(Stat.EARTH_PVP_RESISTANCE_PERCENT), stats.total(Stat.FIRE_PVP_RESISTANCE_PERCENT),
                        stats.total(Stat.WATER_PVP_RESISTANCE_PERCENT), stats.total(Stat.AIR_PVP_RESISTANCE_PERCENT)),
                new Gear.Elemental(stats.total(Stat.NEUTRAL_PVP_RESISTANCE), stats.total(Stat.EARTH_PVP_RESISTANCE),
                        stats.total(Stat.FIRE_PVP_RESISTANCE), stats.total(Stat.WATER_PVP_RESISTANCE),
                        stats.total(Stat.AIR_PVP_RESISTANCE)));
    }

    /** L'arme portée, avec ses effets d'exemplaire (forgemagie comprise) ; vide à mains nues. */
    private Optional<Weapon> weaponOf(Inventory inventory) {
        return inventory.equippedIn(EquipmentSlot.WEAPON).flatMap(item -> combatData.findWeapon(item.template().id())
                .map(stats -> new Weapon(item.template().id(), item.template().typeId(), stats, item.effects())));
    }

    /** Un percepteur : sa force vient du niveau de sa guilde, ses sorts de ce qu'elle a amélioré. */
    Fighter collectorFighter(TaxCollectorProfile profile, int cellId) {
        int level = profile.level();
        int life = level * TaxCollector.LIFE_PER_LEVEL;
        int resistance = Math.min(MAX_COLLECTOR_RESISTANCE, level / COLLECTOR_LEVELS_PER_RESISTANCE);
        Map<Integer, SpellLevel> spells = new HashMap<>();
        profile.guild().boosts().spells().forEach((spellId, spellLevel) ->
                spellLevel(spellId, spellLevel).ifPresent(found -> spells.put(spellId, found)));
        return new Fighter(profile.collector().id().actorId(), FightTeam.DEFENDERS,
                new Combatant.Collector(profile.collector().name()), level, cellId, life, life,
                COLLECTOR_ACTION_POINTS, COLLECTOR_MOVEMENT_POINTS, level,
                new Resistances(resistance, resistance, resistance, resistance, resistance, resistance, resistance),
                FighterStats.ofCharacteristics(level, level, level, level), spells, true, false);
    }

    /** Le client connaît le monstre qui représente ce prisme. */
    boolean canFight(Prism prism) {
        return !monsters.findMonsters(List.of(prism.monsterId())).isEmpty();
    }

    /** Un prisme : il ne bouge pas, et ses forces viennent de son niveau. */
    Fighter prismFighter(Prism prism, int cellId) {
        MonsterTemplate template = monsters.findMonsters(List.of(prism.monsterId())).get(prism.monsterId());
        int level = prism.level();
        int life = level * PRISM_LIFE_PER_LEVEL;
        int force = PRISM_BASE_FORCE + PRISM_FORCE_PER_LEVEL * level;
        int resistance = PRISM_RESISTANCE_PER_LEVEL * level;
        Map<Integer, SpellLevel> spells = new HashMap<>();
        PRISM_SPELLS.forEach(spellId -> spellLevel(spellId, level).ifPresent(found -> spells.put(spellId, found)));
        return new Fighter(prism.id().actorId(), FightTeam.DEFENDERS, new Combatant.Monster(template, level), level,
                cellId, life, life, PRISM_ACTION_POINTS, 0, level,
                new Resistances(resistance, resistance, resistance, resistance, resistance, resistance, resistance),
                FighterStats.ofCharacteristics(force, force, force, 0), spells, true, false);
    }

    /** Un monstre de ce niveau, avec les caractéristiques et les sorts de son grade. */
    Fighter monsterFighter(long id, MonsterGroup.Member member, int cellId) {
        Optional<MonsterGradeStats> grade = combatData.findMonsterGrades(member.monster().id()).stream()
                .filter(stats -> stats.level() == member.level())
                .findFirst();
        if (grade.isEmpty()) {
            int life = Math.max(1, member.level() * FALLBACK_LIFE_PER_LEVEL);
            return new Fighter(id, FightTeam.DEFENDERS, new Combatant.Monster(member.monster(), 1), member.level(),
                    cellId, life, life, FALLBACK_ACTION_POINTS, FALLBACK_MOVEMENT_POINTS, 0, Resistances.NONE,
                    FighterStats.NONE, Map.of(), true, false);
        }
        MonsterGradeStats stats = grade.get();
        int life = Math.max(1, stats.life());
        FighterStats fighterStats = FighterStats.ofMonster(stats.characteristics());
        return new Fighter(id, FightTeam.DEFENDERS, new Combatant.Monster(member.monster(), stats.grade()),
                member.level(), cellId, life, life, stats.actionPoints(), stats.movementPoints(), stats.initiative(),
                stats.resistances(), fighterStats, spellsOf(stats), true, false);
    }
}
