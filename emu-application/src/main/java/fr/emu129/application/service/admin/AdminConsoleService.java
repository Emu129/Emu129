package fr.emu129.application.service.admin;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.BiFunction;

import fr.emu129.application.port.in.admin.AdminConsoleUseCase;
import fr.emu129.application.port.in.admin.ConsoleReply;
import fr.emu129.application.port.in.admin.ConsoleReply.ConsoleLine;
import fr.emu129.application.port.in.game.TeleportResult;
import fr.emu129.application.port.in.game.TeleportUseCase;
import fr.emu129.application.port.out.ItemTemplateRepository;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.item.Gifts;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.world.MapPlace;

/**
 * Commandes de la console des maîtres du jeu (touche ² ou ° du client). Les noms ne tiennent pas compte
 * des majuscules ; les messages sont en français, ils s'affichent tels quels dans le client.
 */
public final class AdminConsoleService implements AdminConsoleUseCase {

    static final int MAX_QUANTITY = 100_000;
    static final int MAX_MATCHES = 10;

    private final PresenceRegistry presence;
    private final MapRepository maps;
    private final TeleportUseCase teleport;
    private final ItemTemplateRepository itemTemplates;
    private final Gifts gifts;
    private final Map<String, Command> commands = new LinkedHashMap<>();

    public AdminConsoleService(PresenceRegistry presence, MapRepository maps, TeleportUseCase teleport,
                               ItemTemplateRepository itemTemplates, Gifts gifts) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.maps = Objects.requireNonNull(maps, "maps");
        this.teleport = Objects.requireNonNull(teleport, "teleport");
        this.itemTemplates = Objects.requireNonNull(itemTemplates, "itemTemplates");
        this.gifts = Objects.requireNonNull(gifts, "gifts");
        register(new Command("HELP", "HELP", "liste des commandes", (admin, arguments) -> help()), "?");
        register(new Command("WHERE", "WHERE", "carte et cellule où tu te trouves", (admin, arguments) -> where(admin)),
                "INFOS", "POS");
        register(new Command("TELEPORT", "TELEPORT <carte> [cellule]", "aller sur une carte par son numéro",
                this::teleportToMap), "TP");
        register(new Command("TPPOS", "TPPOS <x> <y> [zone]",
                "aller sur une carte par ses coordonnées (zone : Incarnam, Amakna, Astrub…)",
                this::teleportToCoordinates), "GOTO");
        register(new Command("ITEM", "ITEM <numéro ou nom> [quantité] [MAX]",
                "te donner un objet, rangé dans ton sac (MAX : jet parfait)", this::giveItem), "OBJET");
        register(new Command("KAMAS", "KAMAS <montant>", "te donner des kamas", this::giveKamas));
    }

    @Override
    public ConsoleReply execute(CharacterId gameMaster, String commandLine) {
        Optional<OnlinePlayer> admin = presence.find(gameMaster);
        if (admin.isEmpty()) {
            return ConsoleReply.of(ConsoleLine.error("Entre en jeu avant d'utiliser la console."));
        }
        if (!admin.get().gameMaster()) {
            return ConsoleReply.of(ConsoleLine.error("Commande réservée aux maîtres du jeu."));
        }
        String[] words = commandLine.trim().split("\\s+");
        if (words[0].isEmpty()) {
            return help();
        }
        Command command = commands.get(words[0].toUpperCase(Locale.ROOT));
        if (command == null) {
            return ConsoleReply.of(ConsoleLine.error("Commande inconnue : " + words[0] + ". Tape HELP."));
        }
        return command.action().apply(admin.get(), Arrays.asList(words).subList(1, words.length));
    }

    private void register(Command command, String... aliases) {
        commands.put(command.name(), command);
        for (String alias : aliases) {
            commands.put(alias, command);
        }
    }

    private ConsoleReply help() {
        List<ConsoleLine> lines = commands.values().stream().distinct()
                .map(command -> ConsoleLine.info(command.usage() + " : " + command.description()))
                .toList();
        return new ConsoleReply(lines, Optional.empty());
    }

    private ConsoleReply where(OnlinePlayer admin) {
        String place = maps.findPlace(admin.mapId()).map(AdminConsoleService::describe).orElse("");
        return ConsoleReply.of(ConsoleLine.info("Carte " + admin.mapId() + place + ", cellule " + admin.cellId()));
    }

    private ConsoleReply teleportToMap(OnlinePlayer admin, List<String> arguments) {
        Optional<Integer> mapId = arguments.isEmpty() ? Optional.empty() : number(arguments.get(0));
        Optional<Integer> cellId = arguments.size() < 2 ? Optional.empty() : number(arguments.get(1));
        if (mapId.isEmpty() || arguments.size() > 2 || arguments.size() == 2 && cellId.isEmpty()) {
            return ConsoleReply.of(ConsoleLine.error("Usage : TELEPORT <carte> [cellule]"));
        }
        return reply(teleport.teleport(admin.character().id(), mapId.get(),
                cellId.map(OptionalInt::of).orElse(OptionalInt.empty())));
    }

    private ConsoleReply teleportToCoordinates(OnlinePlayer admin, List<String> arguments) {
        // « TPPOS 0 0 incarnam » ou « TPPOS 0,0 incarnam » ; la zone peut tenir en plusieurs mots.
        List<String> values = new ArrayList<>(arguments);
        if (!values.isEmpty() && values.get(0).contains(",")) {
            values.addAll(0, Arrays.asList(values.remove(0).split(",", 2)));
        }
        Optional<Integer> x = values.size() >= 2 ? number(values.get(0)) : Optional.empty();
        Optional<Integer> y = values.size() >= 2 ? number(values.get(1)) : Optional.empty();
        if (x.isEmpty() || y.isEmpty()) {
            return ConsoleReply.of(ConsoleLine.error("Usage : TPPOS <x> <y> [zone]"));
        }
        Optional<String> zone = values.size() > 2
                ? Optional.of(String.join(" ", values.subList(2, values.size())))
                : Optional.empty();
        return reply(teleport.teleportToCoordinates(admin.character().id(), x.get(), y.get(), zone));
    }

    private ConsoleReply giveItem(OnlinePlayer admin, List<String> arguments) {
        List<String> words = new ArrayList<>(arguments);
        boolean perfect = !words.isEmpty() && words.getLast().equalsIgnoreCase("MAX");
        if (perfect) {
            words.removeLast();
        }
        int quantity = 1;
        if (words.size() > 1 && number(words.getLast()).isPresent()) {
            quantity = number(words.removeLast()).get();
        }
        if (words.isEmpty() || quantity < 1 || quantity > MAX_QUANTITY) {
            return ConsoleReply.of(ConsoleLine.error("Usage : ITEM <numéro ou nom> [quantité 1 à " + MAX_QUANTITY
                    + "] [MAX]"));
        }
        String wanted = String.join(" ", words);
        Optional<Integer> templateId = number(wanted);
        if (templateId.isEmpty()) {
            List<ItemTemplate> matches = itemTemplates.findByName(wanted, MAX_MATCHES + 1);
            Optional<ItemTemplate> exact = matches.stream()
                    .filter(template -> template.name().equalsIgnoreCase(wanted)).findFirst();
            if (exact.isPresent() || matches.size() == 1) {
                templateId = Optional.of(exact.orElse(matches.getFirst()).id());
            } else if (matches.isEmpty()) {
                return ConsoleReply.of(ConsoleLine.error("Aucun objet ne s'appelle « " + wanted + " »."));
            } else {
                List<ConsoleLine> lines = new ArrayList<>();
                lines.add(ConsoleLine.info("Plusieurs objets correspondent, précise le numéro :"));
                matches.stream().limit(MAX_MATCHES).forEach(template -> lines.add(ConsoleLine.info(
                        "  " + template.id() + " : " + template.name() + " (niveau " + template.level() + ")")));
                if (matches.size() > MAX_MATCHES) {
                    lines.add(ConsoleLine.info("  …"));
                }
                return new ConsoleReply(lines, Optional.empty());
            }
        }
        int given = quantity;
        return gifts.giveItem(admin.character().id(), templateId.get(), quantity, perfect)
                .map(template -> ConsoleReply.of(ConsoleLine.success(given + " × " + template.name() + " ("
                        + template.id() + ")" + (perfect ? ", jet parfait" : "") + " dans ton sac.")))
                .orElseGet(() -> ConsoleReply.of(ConsoleLine.error("Aucun objet numéro " + wanted + ".")));
    }

    private ConsoleReply giveKamas(OnlinePlayer admin, List<String> arguments) {
        Optional<Long> amount = arguments.size() == 1 ? longNumber(arguments.getFirst()) : Optional.empty();
        if (amount.isEmpty() || amount.get() <= 0) {
            return ConsoleReply.of(ConsoleLine.error("Usage : KAMAS <montant>"));
        }
        gifts.giveKamas(admin.character().id(), amount.get());
        return ConsoleReply.of(ConsoleLine.success(amount.get() + " kamas ajoutés."));
    }

    @Override
    public ConsoleReply teleportOnWorldMap(CharacterId gameMaster, int x, int y) {
        Optional<OnlinePlayer> admin = presence.find(gameMaster);
        if (admin.isEmpty() || !admin.get().gameMaster()) {
            return ConsoleReply.of(ConsoleLine.error("Commande réservée aux maîtres du jeu."));
        }
        return reply(teleport.teleportToCoordinates(gameMaster, x, y, Optional.empty()));
    }

    private ConsoleReply reply(TeleportResult result) {
        return switch (result) {
            case TeleportResult.Teleported teleported -> new ConsoleReply(List.of(ConsoleLine.success(
                    "Téléporté sur la carte " + teleported.map().id()
                            + maps.findPlace(teleported.map().id()).map(AdminConsoleService::describe).orElse("")
                            + ", cellule " + teleported.cellId() + ".")),
                    Optional.of(teleported));
            case TeleportResult.AmbiguousCoordinates ambiguous -> ConsoleReply.of(ConsoleLine.error(
                    "Plusieurs zones en " + ambiguous.x() + "," + ambiguous.y() + " : "
                            + String.join(", ", ambiguous.zones()) + ". Précise-la, par exemple : TPPOS "
                            + ambiguous.x() + " " + ambiguous.y() + " " + ambiguous.zones().getFirst() + "."));
            case TeleportResult.MapNotFound notFound -> ConsoleReply.of(ConsoleLine.error(
                    "Aucune carte : " + notFound.target() + "."));
            case TeleportResult.NoWalkableCell noCell -> ConsoleReply.of(ConsoleLine.error(
                    "La carte " + noCell.mapId() + " n'a aucune cellule praticable."));
            case TeleportResult.NotInGame notInGame -> ConsoleReply.of(ConsoleLine.error("Tu n'es pas en jeu."));
        };
    }

    /** « (0,0 — Amakna, Le village) ». */
    private static String describe(MapPlace place) {
        return " (" + place.map().coordinates().x() + "," + place.map().coordinates().y() + " — " + place.label() + ")";
    }

    private static Optional<Integer> number(String text) {
        try {
            return Optional.of(Integer.parseInt(text));
        } catch (NumberFormatException exception) {
            return Optional.empty();
        }
    }

    private static Optional<Long> longNumber(String text) {
        try {
            return Optional.of(Long.parseLong(text));
        } catch (NumberFormatException exception) {
            return Optional.empty();
        }
    }

    private record Command(String name, String usage, String description,
                           BiFunction<OnlinePlayer, List<String>, ConsoleReply> action) {
    }
}
