package fr.emu129.application.service.game;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import fr.emu129.application.port.out.BreedRepository;
import fr.emu129.application.port.out.CombatDataRepository;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.BreedProgression;
import fr.emu129.domain.character.SpellTemplate;
import fr.emu129.domain.item.WeaponStats;
import fr.emu129.domain.monster.MonsterGradeStats;
import fr.emu129.domain.monster.MonsterLoot;
import fr.emu129.domain.spell.Spell;
import fr.emu129.domain.spell.SpellLevel;

/** Les sorts des modules de gameplay, qui s'ajoutent à ceux de la base monde ou remplacent ceux d'une classe. */
public final class ExtensionSpells {

    private final Map<Integer, Spell> added = new ConcurrentHashMap<>();
    private final Map<Breed, List<SpellTemplate>> breeds = new ConcurrentHashMap<>();

    /** @throws IllegalArgumentException si un autre module a déjà pris ce numéro */
    public void add(Spell spell) {
        if (added.putIfAbsent(spell.id(), spell) != null) {
            throw new IllegalArgumentException("Spell " + spell.id() + " is already added");
        }
    }

    /**
     * Ajoute ces sorts et les donne à une classe à la place des siens ; ils montent seuls avec le niveau du personnage.
     *
     * @throws IllegalArgumentException si un autre module a déjà changé les sorts de cette classe
     */
    public void replaceSpellsOf(Breed breed, List<Spell> spells) {
        if (breeds.containsKey(breed)) {
            throw new IllegalArgumentException("The spells of " + breed + " are already replaced");
        }
        spells.forEach(this::add);
        breeds.put(breed, spells.stream().map(spell -> new SpellTemplate(spell.id(), spell.name(),
                spell.levels().stream().map(SpellLevel::requiredLevel).toList(), spell.passive())).toList());
    }

    /** Les classes de cette base, avec les sorts des modules. */
    public BreedRepository over(BreedRepository world) {
        Objects.requireNonNull(world, "world");
        return breed -> {
            BreedProgression own = world.progressionOf(breed);
            List<SpellTemplate> replaced = breeds.get(breed);
            return replaced == null ? own : new BreedProgression(replaced, own.costs(), true);
        };
    }

    /** Les données de combat de cette base, avec les sorts des modules. */
    public CombatDataRepository over(CombatDataRepository world) {
        return new ExtendedCombatData(Objects.requireNonNull(world, "world"), added);
    }

    private record ExtendedCombatData(CombatDataRepository world, Map<Integer, Spell> added)
            implements CombatDataRepository {

        @Override
        public Optional<Spell> findSpell(int spellId) {
            return Optional.ofNullable(added.get(spellId)).or(() -> world.findSpell(spellId));
        }

        @Override
        public List<MonsterGradeStats> findMonsterGrades(int monsterId) {
            return world.findMonsterGrades(monsterId);
        }

        @Override
        public MonsterLoot findMonsterLoot(int monsterId) {
            return world.findMonsterLoot(monsterId);
        }

        @Override
        public Optional<WeaponStats> findWeapon(int templateId) {
            return world.findWeapon(templateId);
        }
    }
}
