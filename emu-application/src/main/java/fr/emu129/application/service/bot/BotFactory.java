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
import fr.emu129.domain.bot.BotSettings;
import fr.emu129.domain.bot.BotZone;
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
import fr.emu129.domain.character.SpellSlot;
import fr.emu129.domain.character.Spellbook;
import fr.emu129.domain.world.MapPosition;

/**
 * Crée des personnages crédibles : un nom de joueur, une classe, des couleurs, des sorts et l'équipement du niveau. Ils
 * arrivent sans un kama, et cet équipement leur est lié : rien de ce qu'on leur donne ici ne rejoint l'économie.
 */
public final class BotFactory {

    private static final int COLORS = 0x1000000;
    private static final int DEFAULT_COLORS_ONE_IN = 4;
    /** Points par niveau : comme un joueur qui monte une caractéristique et sa vitalité. */
    private static final int MAIN_POINTS = 3;
    private static final int VITALITY_POINTS = 2;
    private static final List<Characteristic> MAIN = List.of(Characteristic.STRENGTH, Characteristic.INTELLIGENCE,
            Characteristic.CHANCE, Characteristic.AGILITY);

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

    /** Un nouveau personnage, inscrit parmi les bots. */
    BotProfile create(BotSettings settings, BotZone zone, MapPosition position) {
        CharacterId id = roster.newCharacterId();
        Breed breed = pick(List.copyOf(settings.breeds()));
        Level level = levelIn(settings, zone);
        BreedProgression progression = breeds.progressionOf(breed);
        BaseCharacteristics characteristics = BaseCharacteristics.of(Map.of(
                pick(MAIN), level.value() * MAIN_POINTS, Characteristic.VITALITY, level.value() * VITALITY_POINTS));
        PlayerCharacter character = new PlayerCharacter(id, new AccountId(id.value()), freeName(), breed,
                pick(List.of(Gender.values())), level, new Progress(experience.load().floorOf(level), 0, 0), colors(),
                Kamas.ZERO, position, characteristics);
        BotProfile profile = new BotProfile(character, wardrobe.dress(level.value(), roster::newItemId),
                spellbookOf(progression, level));
        roster.add(profile);
        return profile;
    }

    private Level levelIn(BotSettings settings, BotZone zone) {
        int highest = Math.max(settings.minLevel(), zone.highestLevel(settings.maxLevel()));
        return new Level(random.nextInt(settings.minLevel(), highest + 1));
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

    /** Tous ses sorts de classe, au meilleur rang de son niveau. */
    private static Spellbook spellbookOf(BreedProgression progression, Level level) {
        Spellbook learned = Spellbook.EMPTY.learnAvailable(progression, level).spellbook();
        return new Spellbook(learned.slots().stream().map(slot -> progression.spell(slot.spellId())
                .map(spell -> new SpellSlot(slot.spellId(), spell.highestLevelAt(level), slot.position()))
                .orElse(slot)).toList());
    }

    private <T> T pick(List<T> choices) {
        return choices.get(random.nextInt(choices.size()));
    }
}
