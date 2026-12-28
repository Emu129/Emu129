package fr.emu129.application.service.admin;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

import fr.emu129.application.port.in.admin.ConsoleReply.ConsoleLine;
import fr.emu129.application.port.in.admin.ConsoleReply;
import fr.emu129.application.port.out.CombatDataRepository;
import fr.emu129.application.port.out.MonsterRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.service.character.Energies;
import fr.emu129.application.service.character.Lives;
import fr.emu129.application.service.character.Progressions;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.domain.character.Energy;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.monster.MonsterGradeStats;
import fr.emu129.domain.monster.MonsterTemplate;
import fr.emu129.domain.monster.Resistances;
import fr.emu129.domain.spell.Spell;
import fr.emu129.domain.spell.SpellEffect;
import fr.emu129.domain.spell.SpellLevel;

/**
 * Commandes de la console autour du combat : consulter un sort ou les grades d'un monstre, par numéro, et
 * régler la vie d'un personnage.
 */
public final class CombatCommands implements ConsoleCommands {

    private final CombatDataRepository combat;
    private final MonsterRepository monsters;
    private final Progressions progressions;
    private final Inventories inventories;
    private final Lives lives;
    private final Energies energies;

    public CombatCommands(CombatDataRepository combat, MonsterRepository monsters, Progressions progressions,
                          Inventories inventories, Lives lives, Energies energies) {
        this.combat = Objects.requireNonNull(combat, "combat");
        this.monsters = Objects.requireNonNull(monsters, "monsters");
        this.progressions = Objects.requireNonNull(progressions, "progressions");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.lives = Objects.requireNonNull(lives, "lives");
        this.energies = Objects.requireNonNull(energies, "energies");
    }

    @Override
    public List<ConsoleCommand> commands() {
        return List.of(
                ConsoleCommand.of("LIFE", "LIFE <points|MAX> [personnage]",
                        "fixer la vie actuelle d'un personnage (toi par défaut), pour essayer la régénération ou le pain",
                        this::life, "VIE"),
                ConsoleCommand.of("ENERGY", "ENERGY <points|MAX> [personnage]",
                        "fixer l'énergie d'un personnage (toi par défaut) ; à 0 il meurt, au-dessus il revient à la vie",
                        this::energy, "ENERGIE"),
                ConsoleCommand.of("SPELL", "SPELL <sort> [niveau]",
                        "coût, portée, taux et effets d'un niveau de sort (1 par défaut), ex. SPELL 141 6",
                        this::spell, "SORT"),
                ConsoleCommand.of("MOBINFO", "MOBINFO <monstre> [grade]",
                        "grades d'un monstre (vie, PA, PM, XP), ou le détail d'un grade : caractéristiques, résistances, sorts",
                        this::monster));
    }

    /** SPELL &lt;sort&gt; [niveau] : coût, portée, taux et effets d'un niveau de sort (le premier par défaut). */
    ConsoleReply spell(OnlinePlayer admin, List<String> arguments) {
        Optional<Integer> spellId = arguments.isEmpty() || arguments.size() > 2
                ? Optional.empty()
                : number(arguments.getFirst());
        Optional<Integer> grade = arguments.size() == 2 ? number(arguments.get(1)) : Optional.of(1);
        if (spellId.isEmpty() || grade.isEmpty()) {
            return error("Usage : SPELL <sort> [niveau 1 à " + Spell.MAX_LEVEL + "]");
        }
        Optional<Spell> spell = combat.findSpell(spellId.get());
        if (spell.isEmpty()) {
            return error("Aucun sort numéro " + spellId.get() + ".");
        }
        Optional<SpellLevel> level = spell.get().level(grade.get());
        if (level.isEmpty()) {
            return error(spell.get().name() + " (" + spellId.get() + ") a les niveaux 1 à "
                    + spell.get().maxLevel() + ".");
        }
        SpellLevel l = level.get();
        List<ConsoleLine> lines = new ArrayList<>();
        lines.add(ConsoleLine.success(spell.get().name() + " (" + spell.get().id() + "), niveau " + l.grade() + "/"
                + spell.get().maxLevel() + (l.requiredLevel() > 0 ? ", requis niveau " + l.requiredLevel() : "")));
        lines.add(ConsoleLine.info(l.actionPoints() + " PA, portée " + l.range().min() + " à " + l.range().max()
                + (l.range().boostable() ? " (modifiable)" : "") + castConditions(l.range())
                + ", coup critique " + rate(l.criticalHitRate()) + ", échec " + rate(l.criticalFailureRate())
                + (l.criticalFailureEndsTurn() ? " (fin du tour)" : "")));
        lines.add(ConsoleLine.info("Lancers : " + limit(l.limits().perTurn()) + " par tour, "
                + limit(l.limits().perTarget()) + " par cible, " + l.limits().cooldown() + " tour(s) entre deux"
                + states(l)));
        l.effects().forEach(effect -> lines.add(ConsoleLine.info("Effet " + describe(effect))));
        l.criticalEffects().forEach(effect -> lines.add(ConsoleLine.info("Critique " + describe(effect))));
        return new ConsoleReply(lines, Optional.empty());
    }

    /** MOBINFO &lt;monstre&gt; [grade] : un résumé par grade, ou tout le détail d'un grade. */
    ConsoleReply monster(OnlinePlayer admin, List<String> arguments) {
        Optional<Integer> monsterId = arguments.isEmpty() || arguments.size() > 2
                ? Optional.empty()
                : number(arguments.getFirst());
        Optional<Integer> wanted = arguments.size() == 2 ? number(arguments.get(1)) : Optional.of(0);
        if (monsterId.isEmpty() || wanted.isEmpty()) {
            return error("Usage : MOBINFO <monstre> [grade]");
        }
        List<MonsterGradeStats> grades = combat.findMonsterGrades(monsterId.get());
        if (grades.isEmpty()) {
            return error("Aucun monstre numéro " + monsterId.get() + ".");
        }
        String name = Optional.ofNullable(monsters.findMonsters(List.of(monsterId.get())).get(monsterId.get()))
                .map(MonsterTemplate::name).orElse("Monstre");
        List<ConsoleLine> lines = new ArrayList<>();
        if (wanted.get() == 0) {
            lines.add(ConsoleLine.success(name + " (" + monsterId.get() + ") : " + grades.size() + " grades. "
                    + "MOBINFO " + monsterId.get() + " <grade> pour le détail."));
            grades.forEach(grade -> lines.add(ConsoleLine.info(summary(grade))));
            return new ConsoleReply(lines, Optional.empty());
        }
        Optional<MonsterGradeStats> found = grades.stream().filter(grade -> grade.grade() == wanted.get()).findFirst();
        if (found.isEmpty()) {
            return error(name + " (" + monsterId.get() + ") a les grades 1 à " + grades.size() + ".");
        }
        MonsterGradeStats grade = found.get();
        MonsterGradeStats.MonsterCharacteristics c = grade.characteristics();
        Resistances r = grade.resistances();
        lines.add(ConsoleLine.success(name + " (" + monsterId.get() + ") " + summary(grade)));
        lines.add(ConsoleLine.info("Force " + c.strength() + ", sagesse " + c.wisdom() + ", intelligence "
                + c.intelligence() + ", chance " + c.chance() + ", agilité " + c.agility()
                + " ; dommages +" + c.damage() + " et +" + c.damagePercent() + " %, soins +" + c.heals()));
        lines.add(ConsoleLine.info("Résistances : neutre " + r.neutral() + " %, terre " + r.earth() + " %, feu "
                + r.fire() + " %, eau " + r.water() + " %, air " + r.air() + " % ; esquive PA " + r.dodgeActionPoints()
                + ", PM " + r.dodgeMovementPoints()));
        lines.add(ConsoleLine.info(grade.spells().isEmpty() ? "Aucun sort." : "Sorts : " + grade.spells().stream()
                .map(spell -> combat.findSpell(spell.spellId()).map(Spell::name).orElse("?") + " (" + spell.spellId()
                        + ") niv. " + spell.level())
                .collect(Collectors.joining(", "))));
        return new ConsoleReply(lines, Optional.empty());
    }

    /** LIFE &lt;points|MAX&gt; [personnage] : fixer la vie actuelle d'un personnage (toi par défaut). */
    ConsoleReply life(OnlinePlayer admin, List<String> arguments) {
        String usage = "Usage : LIFE <points|MAX> [personnage]";
        if (arguments.isEmpty() || arguments.size() > 2) {
            return error(usage);
        }
        boolean full = arguments.getFirst().toUpperCase(Locale.ROOT).equals("MAX");
        Optional<Integer> points = full ? Optional.of(Integer.MAX_VALUE) : number(arguments.getFirst());
        if (points.isEmpty() || points.get() < 1) {
            return error(usage);
        }
        Optional<PlayerCharacter> target = arguments.size() == 2
                ? progressions.findByName(arguments.get(1))
                : Optional.of(admin.character());
        if (target.isEmpty()) {
            return error("Aucun personnage nommé " + arguments.get(1) + ".");
        }
        PlayerCharacter character = target.get();
        int maxLife = inventories.sheetOf(character, inventories.of(character.id())).characteristics().maxLife();
        int life = Math.min(points.get(), maxLife);
        lives.setLifeLost(character.id(), maxLife - life);
        inventories.showSheet(character.id());
        return ConsoleReply.of(ConsoleLine.success(character.name().value() + " a maintenant " + life + " / "
                + maxLife + " points de vie."));
    }

    /** ENERGY &lt;points|MAX&gt; [personnage] : fixer l'énergie ; à 0, le personnage meurt. */
    ConsoleReply energy(OnlinePlayer admin, List<String> arguments) {
        String usage = "Usage : ENERGY <0 à " + Energy.MAX + "|MAX> [personnage], 0 pour le faire mourir";
        if (arguments.isEmpty() || arguments.size() > 2) {
            return error(usage);
        }
        boolean full = arguments.getFirst().toUpperCase(Locale.ROOT).equals("MAX");
        Optional<Integer> points = full ? Optional.of(Energy.MAX) : number(arguments.getFirst());
        if (points.isEmpty() || points.get() < 0 || points.get() > Energy.MAX) {
            return error(usage);
        }
        Optional<PlayerCharacter> target = arguments.size() == 2
                ? progressions.findByName(arguments.get(1))
                : Optional.of(admin.character());
        if (target.isEmpty()) {
            return error("Aucun personnage nommé " + arguments.get(1) + ".");
        }
        PlayerCharacter character = target.get();
        energies.change(character.id(), Energy.of(points.get()));
        inventories.showSheet(character.id());
        return ConsoleReply.of(ConsoleLine.success(character.name().value() + " a maintenant " + points.get() + " / "
                + Energy.MAX + " points d'énergie."));
    }

    private static String summary(MonsterGradeStats grade) {
        return "grade " + grade.grade() + " (niveau " + grade.level() + ") : " + grade.life() + " PV, "
                + grade.actionPoints() + " PA, " + grade.movementPoints() + " PM, initiative " + grade.initiative()
                + ", " + grade.experience() + " XP";
    }

    private static String describe(SpellEffect effect) {
        StringBuilder text = new StringBuilder().append(effect.effectId()).append(" : ");
        text.append(effect.max() > effect.min() ? effect.min() + " à " + effect.max() : String.valueOf(effect.min()));
        if (effect.param3() != 0) {
            text.append(", paramètre ").append(effect.param3());
        }
        if (!effect.dice().isEmpty()) {
            text.append(" (").append(effect.dice()).append(')');
        }
        if (effect.duration() > 0) {
            text.append(", ").append(effect.duration()).append(" tour(s)");
        }
        if (effect.chance() > 0) {
            text.append(", ").append(effect.chance()).append(" % de chances");
        }
        return text.append(", zone ").append(effect.area()).toString();
    }

    private static String castConditions(SpellLevel.CastRange range) {
        List<String> conditions = new ArrayList<>();
        if (range.lineOnly()) {
            conditions.add("en ligne");
        }
        if (range.lineOfSight()) {
            conditions.add("ligne de vue");
        }
        if (range.freeCell()) {
            conditions.add("case libre");
        }
        return conditions.isEmpty() ? "" : " (" + String.join(", ", conditions) + ")";
    }

    private static String states(SpellLevel level) {
        String text = "";
        if (!level.requiredStates().isEmpty()) {
            text += " ; états requis " + level.requiredStates().stream().sorted().map(String::valueOf)
                    .collect(Collectors.joining(", "));
        }
        if (!level.forbiddenStates().isEmpty()) {
            text += " ; états interdits " + level.forbiddenStates().stream().sorted().map(String::valueOf)
                    .collect(Collectors.joining(", "));
        }
        return text;
    }

    private static String rate(int oneIn) {
        return oneIn > 0 ? "1/" + oneIn : "jamais";
    }

    private static String limit(int value) {
        return value > 0 ? String.valueOf(value) : "sans limite";
    }

    private static ConsoleReply error(String text) {
        return ConsoleReply.of(ConsoleLine.error(text));
    }

    private static Optional<Integer> number(String text) {
        try {
            return Optional.of(Integer.parseInt(text));
        } catch (NumberFormatException exception) {
            return Optional.empty();
        }
    }
}
