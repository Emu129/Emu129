package fr.emu129.application.service.bot;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.random.RandomGenerator;

import fr.emu129.application.port.out.BreedRepository;
import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.application.port.out.ExperienceRepository;
import fr.emu129.application.port.out.ItemTemplateRepository;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.bot.BotNames;
import fr.emu129.domain.bot.BotProfile;
import fr.emu129.domain.bot.BotRole;
import fr.emu129.domain.bot.BotSettings;
import fr.emu129.domain.character.BaseCharacteristics;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.BreedProgression;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Characteristic;
import fr.emu129.domain.character.Color;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.character.Spellbook;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.world.MapPosition;

/**
 * Crée des personnages crédibles : un nom de joueur, une classe, des couleurs, des sorts. Ils arrivent sans un kama
 * et sans rien sur le dos ; si le serveur leur donne l'équipement de leur niveau, il leur est lié : rien de ce qu'on leur donne
 * ici ne rejoint l'économie.
 */
public final class BotFactory {

    private static final int COLORS = 0x1000000;
    private static final int DEFAULT_COLORS_ONE_IN = 4;
    /** Points par niveau : comme un joueur qui monte une caractéristique et sa vitalité. */
    private static final int MAIN_POINTS = 3;
    private static final int VITALITY_POINTS = 2;

    private final BotRoster roster;
    private final CharacterRepository characters;
    private final BreedRepository breeds;
    private final ExperienceRepository experience;
    private final BotWardrobe wardrobe;
    private final BotNames names;
    private final RandomGenerator random;

    /** @param characters les vrais personnages et les bots, dont aucun ne peut partager un nom */
    public BotFactory(BotRoster roster, CharacterRepository characters, BreedRepository breeds,
                      ExperienceRepository experience, ItemTemplateRepository templates, RandomGenerator random) {
        this.roster = Objects.requireNonNull(roster, "roster");
        this.characters = Objects.requireNonNull(characters, "characters");
        this.breeds = Objects.requireNonNull(breeds, "breeds");
        this.experience = Objects.requireNonNull(experience, "experience");
        this.random = Objects.requireNonNull(random, "random");
        this.wardrobe = new BotWardrobe(templates, random);
        this.names = new BotNames(random);
    }

    BotTraining training() {
        return new BotTraining(breeds);
    }

    BotWardrobe wardrobe() {
        return wardrobe;
    }

    /** Un nouveau personnage, inscrit parmi les bots. */
    BotProfile create(BotSettings settings, Level level, MapPosition position) {
        CharacterId id = roster.newCharacterId();
        Breed breed = pick(List.copyOf(settings.breeds()));
        BreedProgression progression = breeds.progressionOf(breed);
        Characteristic any = pick(BotTraining.MAIN);
        BaseCharacteristics characteristics = BaseCharacteristics.of(Map.of(
                // Les soins ne tiennent qu'à l'intelligence.
                BotRole.of(breed) == BotRole.HEALER ? Characteristic.INTELLIGENCE : any, level.value() * MAIN_POINTS,
                Characteristic.VITALITY, level.value() * VITALITY_POINTS));
        PlayerCharacter character = new PlayerCharacter(id, new AccountId(id.value()), freeName(), breed,
                pick(List.of(Gender.values())), level, new Progress(experience.load().floorOf(level), 0, 0), colors(),
                Kamas.ZERO, position, characteristics);
        BotProfile profile = new BotProfile(character,
                settings.growth().geared() ? wardrobe.dress(level.value(), roster::newItemId) : Inventory.EMPTY,
                BotTraining.spellbookOf(progression, Spellbook.EMPTY, level));
        roster.add(profile);
        return profile;
    }

    /** Où débute le prochain. */
    Level startingLevel(BotSettings settings) {
        return new Level(settings.growth().fromStart() ? settings.minLevel()
                : random.nextInt(settings.minLevel(), settings.maxLevel() + 1));
    }

    private CharacterName freeName() {
        CharacterName name = names.next();
        while (characters.existsByName(name)) {
            name = names.next();
        }
        return name;
    }

    private Colors colors() {
        return random.nextInt(DEFAULT_COLORS_ONE_IN) == 0 ? Colors.DEFAULT
                : new Colors(Color.of(random.nextInt(COLORS)), Color.of(random.nextInt(COLORS)),
                        Color.of(random.nextInt(COLORS)));
    }

    private <T> T pick(List<T> choices) {
        return choices.get(random.nextInt(choices.size()));
    }
}
