package fr.emu129.application.service.admin;

import static fr.emu129.application.service.admin.Replies.error;
import static fr.emu129.application.service.admin.Replies.number;
import static fr.emu129.application.service.admin.Replies.success;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.UnaryOperator;

import fr.emu129.application.port.in.admin.ConsoleReply.ConsoleLine;
import fr.emu129.application.port.in.admin.ConsoleReply;
import fr.emu129.application.port.in.game.TeleportResult;
import fr.emu129.application.port.in.game.TeleportUseCase;
import fr.emu129.application.port.out.ChatNotification;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.MapNotification;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.world.Disguises;
import fr.emu129.domain.world.Appearance;

/**
 * Commandes de la console sur les joueurs en jeu : qui est là, aller vers l'un d'eux ou le faire venir, annoncer
 * un message à tous, changer l'allure d'un personnage (jusqu'à sa déconnexion).
 */
public final class PlayerCommands implements ConsoleCommands {

    private final PresenceRegistry presence;
    private final TeleportUseCase teleport;

    public PlayerCommands(PresenceRegistry presence, TeleportUseCase teleport) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.teleport = Objects.requireNonNull(teleport, "teleport");
    }

    @Override
    public List<ConsoleCommand> commands() {
        return List.of(
                ConsoleCommand.of("WHO", "WHO", "les joueurs en jeu, leur niveau et leur carte", this::who, "QUI"),
                ConsoleCommand.of("GONAME", "GONAME <personnage>", "rejoindre un joueur en jeu sur sa carte",
                        this::goToPlayer, "JOIN"),
                ConsoleCommand.of("NAMEGO", "NAMEGO <personnage>", "faire venir un joueur en jeu sur ta carte",
                        this::bringPlayer),
                ConsoleCommand.of("ANNOUNCE", "ANNOUNCE <message>", "message affiché à tous les joueurs en jeu",
                        this::announce, "ANNONCE"),
                ConsoleCommand.of("MORPH", "MORPH <apparence> [personnage]",
                        "prendre l'apparence d'un monstre ou d'un PNJ par son numéro de dessin, jusqu'à la déconnexion",
                        this::morph),
                ConsoleCommand.of("DEMORPH", "DEMORPH [personnage]", "retrouver son apparence et sa taille",
                        this::demorph),
                ConsoleCommand.of("SIZE", "SIZE <pourcentage> [personnage]",
                        "changer la taille d'un personnage (100 : normale), jusqu'à la déconnexion", this::size,
                        "TAILLE"));
    }

    /** WHO : les joueurs en jeu, leur niveau et leur carte. */
    ConsoleReply who(OnlinePlayer admin, List<String> arguments) {
        if (!arguments.isEmpty()) {
            return error("Usage : WHO");
        }
        List<OnlinePlayer> players = presence.all().stream()
                .sorted(Comparator.comparing(player -> player.character().name().value()))
                .toList();
        List<ConsoleLine> lines = new ArrayList<>();
        lines.add(ConsoleLine.success(players.size() + (players.size() > 1 ? " joueurs" : " joueur") + " en jeu :"));
        players.forEach(player -> lines.add(ConsoleLine.info(player.character().name().value() + ", niveau "
                + player.character().level().value() + ", carte " + player.mapId() + " cellule " + player.cellId()
                + (player.fighting() ? ", en combat" : "") + (player.gameMaster() ? ", maître du jeu" : "")
                + (player.character().id().isBot() ? ", bot" : ""))));
        return new ConsoleReply(lines, Optional.empty());
    }

    /** GONAME &lt;personnage&gt; : rejoindre un joueur sur sa carte. */
    ConsoleReply goToPlayer(OnlinePlayer admin, List<String> arguments) {
        if (arguments.size() != 1) {
            return error("Usage : GONAME <personnage>");
        }
        Optional<OnlinePlayer> target = presence.findByName(arguments.getFirst());
        if (target.isEmpty()) {
            return error(arguments.getFirst() + " n'est pas en jeu.");
        }
        if (admin.fighting()) {
            return error("Termine ton combat avant de te téléporter.");
        }
        TeleportResult result = teleport.teleport(admin.character().id(), target.get().mapId(),
                OptionalInt.of(target.get().cellId()));
        if (result instanceof TeleportResult.Teleported teleported) {
            return new ConsoleReply(List.of(ConsoleLine.success("Tu rejoins " + target.get().character().name().value()
                    + " sur la carte " + teleported.map().id() + ".")), Optional.of(teleported));
        }
        return error("Impossible de rejoindre " + target.get().character().name().value() + ".");
    }

    /** NAMEGO &lt;personnage&gt; : faire venir un joueur sur sa propre carte. */
    ConsoleReply bringPlayer(OnlinePlayer admin, List<String> arguments) {
        if (arguments.size() != 1) {
            return error("Usage : NAMEGO <personnage>");
        }
        Optional<OnlinePlayer> target = presence.findByName(arguments.getFirst());
        if (target.isEmpty()) {
            return error(arguments.getFirst() + " n'est pas en jeu.");
        }
        String name = target.get().character().name().value();
        if (target.get().character().id().equals(admin.character().id())) {
            return error("Tu es déjà là.");
        }
        if (target.get().fighting()) {
            return error(name + " est en combat.");
        }
        TeleportResult result = teleport.teleport(target.get().character().id(), admin.mapId(),
                OptionalInt.of(admin.cellId()));
        if (result instanceof TeleportResult.Teleported teleported) {
            target.get().connection().notify(
                    new MapNotification.TeleportedAway(target.get().character().id(), teleported.map()));
            return success(name + " arrive sur ta carte.");
        }
        return error("Impossible de faire venir " + name + ".");
    }

    /** ANNOUNCE &lt;message&gt; : message affiché à tous les joueurs en jeu. */
    ConsoleReply announce(OnlinePlayer admin, List<String> arguments) {
        if (arguments.isEmpty()) {
            return error("Usage : ANNOUNCE <message>");
        }
        String text = String.join(" ", arguments);
        GameNotification announcement = new ChatNotification.Announcement(text);
        List<OnlinePlayer> players = presence.all();
        players.forEach(player -> player.connection().notify(announcement));
        return success("Annonce envoyée à " + players.size() + (players.size() > 1 ? " joueurs." : " joueur."));
    }

    /** MORPH &lt;gfx&gt; [personnage] : un autre dessin (monstre, PNJ…), jusqu'à la déconnexion. */
    ConsoleReply morph(OnlinePlayer admin, List<String> arguments) {
        Optional<Integer> gfx = arguments.isEmpty() || arguments.size() > 2 ? Optional.empty()
                : number(arguments.getFirst()).filter(value -> value > 0);
        if (gfx.isEmpty()) {
            return error("Usage : MORPH <apparence> [personnage], ex. MORPH 1563 (Larve Bleue)");
        }
        return changeAppearance(admin, arguments.size() == 2 ? Optional.of(arguments.get(1)) : Optional.empty(),
                appearance -> appearance.morphedInto(gfx.get()), "prend l'apparence " + gfx.get());
    }

    /** DEMORPH [personnage] : retrouver son dessin et sa taille. */
    ConsoleReply demorph(OnlinePlayer admin, List<String> arguments) {
        if (arguments.size() > 1) {
            return error("Usage : DEMORPH [personnage]");
        }
        return changeAppearance(admin, arguments.stream().findFirst(), appearance -> Appearance.NORMAL,
                "retrouve son apparence");
    }

    /** SIZE &lt;pourcentage&gt; [personnage] : taille du personnage, 100 pour la normale. */
    ConsoleReply size(OnlinePlayer admin, List<String> arguments) {
        Optional<Integer> percent = arguments.isEmpty() || arguments.size() > 2 ? Optional.empty()
                : number(arguments.getFirst())
                        .filter(value -> value >= Appearance.MIN_SCALE && value <= Appearance.MAX_SCALE);
        if (percent.isEmpty()) {
            return error("Usage : SIZE <" + Appearance.MIN_SCALE + " à " + Appearance.MAX_SCALE
                    + "> [personnage], 100 pour la taille normale");
        }
        return changeAppearance(admin, arguments.size() == 2 ? Optional.of(arguments.get(1)) : Optional.empty(),
                appearance -> appearance.scaledTo(percent.get()), "passe à " + percent.get() + " % de sa taille");
    }

    private ConsoleReply changeAppearance(OnlinePlayer admin, Optional<String> name,
                                          UnaryOperator<Appearance> change, String done) {
        Optional<OnlinePlayer> target = name.isPresent() ? presence.findByName(name.get()) : Optional.of(admin);
        if (target.isEmpty()) {
            return error(name.orElseThrow() + " n'est pas en jeu.");
        }
        new Disguises(presence).change(target.get(), change);
        return success(target.get().character().name().value() + " " + done + ".");
    }
}
