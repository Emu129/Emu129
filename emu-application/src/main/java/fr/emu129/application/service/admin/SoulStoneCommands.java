package fr.emu129.application.service.admin;

import java.util.List;
import java.util.Objects;

import fr.emu129.application.service.fight.SoulArena;

/** Commande de la console qui donne une pierre d'âme pleine. */
public final class SoulStoneCommands implements ConsoleCommands {

    private final MapCommands groups;
    private final SoulArena souls;

    /** @param groups lit les monstres demandés, avec la même syntaxe que MOBSPAWN */
    public SoulStoneCommands(MapCommands groups, SoulArena souls) {
        this.groups = Objects.requireNonNull(groups, "groups");
        this.souls = Objects.requireNonNull(souls, "souls");
    }

    @Override
    public List<ConsoleCommand> commands() {
        return List.of(ConsoleCommand.of("SOULSTONE", "SOULSTONE <monstre>[:niveau] …",
                "recevoir une pierre d'âme pleine, comme après avoir capturé ce groupe, ex. SOULSTONE 126 61 52",
                (admin, arguments) -> groups.giveSoulStone(admin, arguments, souls), "PIERREAME"));
    }
}
