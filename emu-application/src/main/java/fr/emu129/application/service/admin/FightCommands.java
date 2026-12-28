package fr.emu129.application.service.admin;

import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;

import fr.emu129.application.port.in.admin.ConsoleReply;
import fr.emu129.application.port.in.admin.ConsoleReply.ConsoleLine;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.domain.character.CharacterId;

/** Commande de la console sur le combat en cours. */
public final class FightCommands implements ConsoleCommands {

    private final Predicate<CharacterId> winFight;

    /** @param winFight fait gagner son combat à un personnage ; faux s'il n'est pas en combat */
    public FightCommands(Predicate<CharacterId> winFight) {
        this.winFight = Objects.requireNonNull(winFight, "winFight");
    }

    @Override
    public List<ConsoleCommand> commands() {
        return List.of(
                ConsoleCommand.of("WIN", "WIN", "gagner tout de suite ton combat en cours : tous les monstres tombent",
                        this::win, "GAGNER"));
    }

    private ConsoleReply win(OnlinePlayer admin, List<String> arguments) {
        if (!arguments.isEmpty()) {
            return ConsoleReply.of(ConsoleLine.error("Usage : WIN"));
        }
        boolean won = winFight.test(admin.character().id());
        return ConsoleReply.of(won
                ? ConsoleLine.success("Combat gagné.")
                : ConsoleLine.error("Tu n'es pas en combat."));
    }
}
