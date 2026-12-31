package fr.emu129.application.service.admin;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.in.account.ogrine.AdministerOgrinesUseCase;
import fr.emu129.application.port.in.account.ogrine.OgrineAdjustment;
import fr.emu129.application.port.in.admin.ConsoleReply;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.service.character.Progressions;
import fr.emu129.domain.character.PlayerCharacter;

import static fr.emu129.application.service.admin.Replies.error;
import static fr.emu129.application.service.admin.Replies.number;
import static fr.emu129.application.service.admin.Replies.success;

/** Commande de la console sur les ogrines du compte d'un personnage, en jeu ou non. */
public final class OgrineCommands implements ConsoleCommands {

    static final String DEFAULT_MOTIVE = "Par un maître du jeu";
    private static final String USAGE = "OGRINES [montant] <personnage> [motif]";

    private final AdministerOgrinesUseCase ogrines;
    private final Progressions progressions;

    public OgrineCommands(AdministerOgrinesUseCase ogrines, Progressions progressions) {
        this.ogrines = Objects.requireNonNull(ogrines, "ogrines");
        this.progressions = Objects.requireNonNull(progressions, "progressions");
    }

    @Override
    public List<ConsoleCommand> commands() {
        return List.of(ConsoleCommand.of("OGRINES", USAGE,
                "donner des ogrines au compte d'un personnage, ou en retirer (montant négatif) ; sans montant, voir son solde",
                this::ogrines));
    }

    ConsoleReply ogrines(OnlinePlayer admin, List<String> arguments) {
        if (arguments.isEmpty()) {
            return error("Usage : " + USAGE);
        }
        String name = arguments.size() == 1 ? arguments.getFirst() : arguments.get(1);
        Optional<PlayerCharacter> character = progressions.findByName(name);
        if (character.isEmpty()) {
            return error("Aucun personnage nommé " + name + ".");
        }
        if (arguments.size() == 1) {
            return ogrines.inspect(character.get().accountId())
                    .map(account -> success("Le compte de " + name + " a " + account.balance() + " ogrines."))
                    .orElseGet(() -> withoutAccount(name));
        }
        Optional<Integer> amount = number(arguments.getFirst());
        if (amount.isEmpty()) {
            return error("Usage : " + USAGE);
        }
        String motive = arguments.size() == 2 ? DEFAULT_MOTIVE
                : String.join(" ", arguments.subList(2, arguments.size()));
        return switch (ogrines.adjust(admin.character().accountId(), character.get().accountId(), amount.get(), motive)) {
            case OgrineAdjustment.Adjusted adjusted -> success(Math.abs(amount.get()) + " ogrines "
                    + (amount.get() > 0 ? "données au" : "retirées du") + " compte de " + name + " : "
                    + adjusted.balance() + " en tout.");
            case OgrineAdjustment.NotEnoughOgrines poor -> error("Le compte de " + name + " n'a que " + poor.balance()
                    + " ogrines : rien n'est retiré.");
            case OgrineAdjustment.AccountNotFound missing -> withoutAccount(name);
            case OgrineAdjustment.InvalidAmount invalid -> error("Le montant va de 1 à "
                    + AdministerOgrinesUseCase.MAX_AMOUNT + ", ou négatif pour retirer.");
            case OgrineAdjustment.InvalidMotive invalid -> error("Le motif est trop long.");
        };
    }

    private static ConsoleReply withoutAccount(String name) {
        return error(name + " n'a pas de compte.");
    }
}
