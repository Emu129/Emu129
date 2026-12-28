package fr.emu129.network.game;

import fr.emu129.domain.character.LifeState;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.protocol.outgoing.CharacterResponse;

/** Ce que le client montre et interdit pour une tombe et un fantôme. */
final class AfterlifeMapper {

    /** Le personnage vivant peut tout faire, et marcher dans les huit directions. */
    private static final int FREE = 8192;
    /** Ni agression, ni défi, ni échange, ni étal, ni objet, ni objet du décor, ni PNJ. */
    private static final int DEAD = FREE | 1 | 2 | 4 | 32 | 64 | 256 | 512;

    /** Bits de GM : ni agression, ni défi, ni échange, ni attaque, pas de mode créature. */
    private static final int UNTOUCHABLE = 1 | 2 | 4 | 8 | 64;
    private static final int FORCED_WALK = 16;
    private static final int SLOW = 32;
    private static final int TOMB = 128;

    private static final int GHOST_SKIN = 8004;
    /** Le dessin d'une tombe suit ceux de l'homme (0) et de la femme (1) de la classe. */
    private static final int BREED_SKINS = 10;
    private static final int TOMB_SKIN = 3;
    private static final int RADIX = 36;

    private AfterlifeMapper() {
    }

    /** AR : ce que le joueur ne peut plus faire. */
    static CharacterResponse.Restrictions toRestrictions(LifeState state) {
        return new CharacterResponse.Restrictions(Integer.toString(state == LifeState.ALIVE ? FREE : DEAD, RADIX));
    }

    /** Dans GM : ce que les autres ne peuvent pas faire avec lui, et sa lenteur. */
    static int visibleRestrictions(LifeState state) {
        return switch (state) {
            case ALIVE -> 0;
            case TOMB -> UNTOUCHABLE | TOMB;
            case GHOST -> UNTOUCHABLE | FORCED_WALK | SLOW;
        };
    }

    static int skin(PlayerCharacter character) {
        return switch (character.energy().state()) {
            case ALIVE -> character.skin();
            case TOMB -> character.breed().id() * BREED_SKINS + TOMB_SKIN;
            case GHOST -> GHOST_SKIN;
        };
    }
}
