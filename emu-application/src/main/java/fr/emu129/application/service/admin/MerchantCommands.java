package fr.emu129.application.service.admin;

import static fr.emu129.application.service.admin.Replies.error;
import static fr.emu129.application.service.admin.Replies.success;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.in.admin.ConsoleReply;
import fr.emu129.application.port.in.exchange.MerchantUseCase;
import fr.emu129.application.port.out.MerchantRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.service.character.Progressions;
import fr.emu129.domain.character.PlayerCharacter;

/** UNMERCHANT &lt;personnage&gt; : fermer l'étal d'un marchand ; ses objets et ses gains l'attendent. */
public final class MerchantCommands implements ConsoleCommands {

    private final MerchantUseCase merchants;
    private final MerchantRepository stands;
    private final Progressions progressions;

    public MerchantCommands(MerchantUseCase merchants, MerchantRepository stands, Progressions progressions) {
        this.merchants = Objects.requireNonNull(merchants, "merchants");
        this.stands = Objects.requireNonNull(stands, "stands");
        this.progressions = Objects.requireNonNull(progressions, "progressions");
    }

    @Override
    public List<ConsoleCommand> commands() {
        return List.of(
                ConsoleCommand.of("UNMERCHANT", "UNMERCHANT <personnage>",
                        "fermer l'étal d'un personnage en mode marchand ; ses objets et ses gains l'attendent",
                        this::close));
    }

    ConsoleReply close(OnlinePlayer admin, List<String> arguments) {
        if (arguments.size() != 1) {
            return error("Usage : UNMERCHANT <personnage>");
        }
        Optional<PlayerCharacter> target = progressions.findByName(arguments.getFirst());
        if (target.isEmpty()) {
            return error("Aucun personnage nommé " + arguments.getFirst() + ".");
        }
        String name = target.get().name().value();
        if (stands.standOf(target.get().id()).isEmpty()) {
            return error(name + " n'est pas en mode marchand.");
        }
        merchants.closeStand(target.get().id());
        return success("L'étal de " + name + " est fermé : ses objets et ses kamas l'attendent.");
    }
}
