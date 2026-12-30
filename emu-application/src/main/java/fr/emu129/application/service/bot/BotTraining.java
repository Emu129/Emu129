package fr.emu129.application.service.bot;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.out.BreedRepository;
import fr.emu129.domain.bot.BotProfile;
import fr.emu129.domain.character.BoostCosts;
import fr.emu129.domain.character.BreedProgression;
import fr.emu129.domain.character.Characteristic;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.SpellSlot;
import fr.emu129.domain.character.Spellbook;

/** Ce qu'un bot fait de ce qu'il apprend : ses sorts au meilleur rang, ses points dans une voie et dans sa vie. */
final class BotTraining {

    static final List<Characteristic> MAIN = List.of(Characteristic.STRENGTH, Characteristic.INTELLIGENCE,
            Characteristic.CHANCE, Characteristic.AGILITY);

    private final BreedRepository breeds;

    BotTraining(BreedRepository breeds) {
        this.breeds = Objects.requireNonNull(breeds, "breeds");
    }

    /** Tous ses sorts de classe, au meilleur rang de son niveau. */
    static Spellbook spellbookOf(BreedProgression progression, Spellbook known, Level level) {
        Spellbook learned = known.learnAvailable(progression, level).spellbook();
        return new Spellbook(learned.slots().stream().map(slot -> progression.spell(slot.spellId())
                .map(spell -> new SpellSlot(slot.spellId(), spell.highestLevelAt(level), slot.position()))
                .orElse(slot)).toList());
    }

    /** Vide s'il n'a rien de nouveau à apprendre. */
    Optional<BotProfile> train(BotProfile bot) {
        BreedProgression progression = breeds.progressionOf(bot.character().breed());
        PlayerCharacter stronger = spendPoints(bot.character(), progression.costs());
        Spellbook spellbook = spellbookOf(progression, bot.spellbook(), bot.character().level());
        BotProfile trained = bot.with(stronger).knowing(spellbook);
        return stronger.equals(bot.character()) && spellbook.slots().equals(bot.spellbook().slots())
                ? Optional.empty() : Optional.of(trained);
    }

    private static PlayerCharacter spendPoints(PlayerCharacter bot, BoostCosts costs) {
        Characteristic main = MAIN.stream()
                .max(Comparator.comparingInt(bot.baseCharacteristics()::get)).orElseThrow();
        PlayerCharacter stronger = bot;
        boolean forLife = false;
        while (true) {
            Optional<PlayerCharacter> next = stronger.boost(forLife ? Characteristic.VITALITY : main, costs);
            if (next.isEmpty() && forLife) {
                return stronger;
            }
            stronger = next.orElse(stronger);
            forLife = !forLife || next.isEmpty();
        }
    }
}
