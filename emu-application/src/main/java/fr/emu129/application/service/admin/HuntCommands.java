package fr.emu129.application.service.admin;

import static fr.emu129.application.service.admin.Replies.error;
import static fr.emu129.application.service.admin.Replies.success;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.in.admin.ConsoleReply;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.service.character.Progressions;
import fr.emu129.application.service.hunt.HuntService;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.PlayerCharacter;

/** Commandes de la console sur les traques d'un personnage : qui il chasse, et lui permettre d'en relancer une. */
public final class HuntCommands implements ConsoleCommands {

    static final String SYNTAX = "HUNT INFO | RESET [personnage]";
    private static final String USAGE = "Usage : " + SYNTAX;

    private final HuntService hunts;
    private final Progressions progressions;

    public HuntCommands(HuntService hunts, Progressions progressions) {
        this.hunts = Objects.requireNonNull(hunts, "hunts");
        this.progressions = Objects.requireNonNull(progressions, "progressions");
    }

    @Override
    public List<ConsoleCommand> commands() {
        return List.of(
                ConsoleCommand.of("HUNT", SYNTAX,
                        "Traques : INFO dit qui un personnage chasse, RESET oublie ses contrats (il peut en redemander un tout "
                        + "de suite, sur les mêmes joueurs)", this::hunt, "TRAQUE"));
    }

    ConsoleReply hunt(OnlinePlayer admin, List<String> arguments) {
        if (arguments.isEmpty() || arguments.size() > 2) {
            return error(USAGE);
        }
        Optional<PlayerCharacter> found = arguments.size() == 1 ? Optional.of(admin.character())
                : progressions.findByName(arguments.get(1));
        if (found.isEmpty()) {
            return error("Personnage introuvable : " + arguments.get(1));
        }
        CharacterId id = found.get().id();
        String name = found.get().name().value();
        return switch (arguments.getFirst().toUpperCase(Locale.ROOT)) {
            case "INFO" -> success(hunts.current(id).map(hunt -> name + " chasse " + nameOf(hunt.targetId()) + ".")
                    .orElse(name + " ne chasse personne."));
            case "RESET" -> hunts.reset(id) ? success(name + " peut lancer une nouvelle traque.")
                    : error(name + " n'a jamais eu de contrat.");
            default -> error(USAGE);
        };
    }

    private String nameOf(CharacterId id) {
        return progressions.find(id).map(character -> character.name().value()).orElse("un joueur disparu");
    }
}
