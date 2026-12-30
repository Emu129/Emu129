package fr.emu129.temporis.common;

import java.util.List;
import java.util.Optional;

import fr.emu129.domain.world.MapPosition;
import fr.emu129.plugin.api.PluginContext;

/**
 * Le Duty Free d'une saison (EMU129-414) : la salle où mène {@code !shop}, avec ses seuls vendeurs de cosmétiques. Le reste, qui
 * vend de quoi s'équiper sans jouer, est fermé, que le serveur garde le Duty Free ou non.
 */
public final class CosmeticsShop {

    /** L'entrée du Duty Free : son zaap, et tous les vendeurs d'apparat du jeu. */
    static final int ROOM = 10114;
    /** Les passages vers les autres salles. */
    static final List<Integer> WAYS_OUT = List.of(21, 260, 334, 454);
    /** Nounou Veauté, qui y vend de l'équipement ordinaire. */
    static final int GEAR_SELLER = 241;
    static final String CLOSED = "Seuls les vendeurs de cosmétiques sont ouverts pendant la saison.";

    private CosmeticsShop() {
    }

    public static void open(PluginContext context) {
        context.rules().openDutyFreeMap(ROOM);
        context.world().removeNpc(new MapPosition(ROOM, GEAR_SELLER));
        WAYS_OUT.forEach(cell -> context.world().guardExit(new MapPosition(ROOM, cell), player -> Optional.of(CLOSED)));
    }
}
