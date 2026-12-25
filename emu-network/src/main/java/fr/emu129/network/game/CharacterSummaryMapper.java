package fr.emu129.network.game;

import fr.emu129.domain.character.Color;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.item.Accessories;
import fr.emu129.protocol.outgoing.CharacterSummary;

/** Traduit un personnage du domaine en données du protocole. */
final class CharacterSummaryMapper {

    private static final int DEFAULT_COLOR = -1;

    private CharacterSummaryMapper() {
    }

    static CharacterSummary toSummary(PlayerCharacter character, Accessories accessories) {
        return toSummary(character, accessories, false);
    }

    /** @param merchant laissé en mode marchand */
    static CharacterSummary toSummary(PlayerCharacter character, Accessories accessories, boolean merchant) {
        return new CharacterSummary(
                character.id().value(),
                character.name().value(),
                character.level().value(),
                character.skin(),
                character.breed().id(),
                character.gender().id(),
                rgb(character.colors().primary()),
                rgb(character.colors().secondary()),
                rgb(character.colors().tertiary()),
                InGameMapper.toAccessories(accessories),
                merchant);
    }

    private static int rgb(Color color) {
        return color.rgb().orElse(DEFAULT_COLOR);
    }
}
