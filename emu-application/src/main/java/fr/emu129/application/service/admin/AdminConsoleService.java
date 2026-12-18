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
import fr.emu129.application.port.in.admin.ConsoleReply.ConsoleLine;
import fr.emu129.application.port.in.admin.ConsoleReply;
import fr.emu129.application.port.in.game.TeleportResult;
import fr.emu129.application.port.in.game.TeleportUseCase;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.character.Progressions;
import fr.emu129.application.service.fight.FightService;
import fr.emu129.application.service.item.Gifts;
import fr.emu129.application.service.world.Dungeons;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.world.Dungeon;
import fr.emu129.domain.world.MapPlace;

/**
 * Commandes de la console des maîtres du jeu (touche ² ou ° du client, ou « !admin » dans le tchat). Les noms
 * ne tiennent pas compte des majuscules ; les messages sont en français, ils s'affichent tels quels dans le client.
 */
public final class AdminConsoleService implements AdminConsoleUseCase {

    static final int MAX_QUANTITY = 100_000;

    private final PresenceRegistry presence;
    private final MapRepository maps;
    private final TeleportUseCase teleport;
    private final Gifts gifts;
    private final MapCommands mapCommands;
    private final Progressions progressions;
    private final CombatCommands combatCommands;
    private final Optional<FightService> fights;
    private final Optional<Dungeons> dungeons;
    private final Map<String, Command> commands = new LinkedHashMap<>();

    public AdminConsoleService(PresenceRegistry presence, MapRepository maps, TeleportUseCase teleport,
                               Gifts gifts, MapCommands mapCommands, Progressions progressions,
                               CombatCommands combatCommands) {
        this(presence, maps, teleport, gifts, mapCommands, progressions, combatCommands, Optional.empty());
    }

    /** @param fights combats en cours, pour la commande WIN ; vide si le serveur n'en gère pas */
    public AdminConsoleService(PresenceRegistry presence, MapRepository maps, TeleportUseCase teleport,
                               Gifts gifts, MapCommands mapCommands, Progressions progressions,
                               CombatCommands combatCommands, Optional<FightService> fights) {
        this(presence, maps, teleport, gifts, mapCommands, progressions, combatCommands, fights, Optional.empty());
    }

    /** @param dungeons donjons, pour la commande DUNGEON ; vide si le serveur n'en a pas */
    public AdminConsoleService(PresenceRegistry presence, MapRepository maps, TeleportUseCase teleport,
                               Gifts gifts, MapCommands mapCommands, Progressions progressions,
                               CombatCommands combatCommands, Optional<FightService> fights,
                               Optional<Dungeons> dungeons) {
        this.dungeons = Objects.requireNonNull(dungeons, "dungeons");
        this.fights = Objects.requireNonNull(fights, "fights");
        this.presence = Objects.requireNonNull(presence, "presence");
        this.maps = Objects.requireNonNull(maps, "maps");
        this.teleport = Objects.requireNonNull(teleport, "teleport");
        this.gifts = Objects.requireNonNull(gifts, "gifts");
        this.mapCommands = Objects.requireNonNull(mapCommands, "mapCommands");
        this.progressions = Objects.requireNonNull(progressions, "progressions");
        this.combatCommands = Objects.requireNonNull(combatCommands, "combatCommands");
        register(new Command("HELP", "HELP", "liste des commandes", (admin, arguments) -> help()), "?");
        register(new Command("WHERE", "WHERE", "carte et cellule où tu te trouves", (admin, arguments) -> where(admin)),
                "INFOS", "POS");
        register(new Command("TELEPORT", "TELEPORT <carte> [cellule]", "aller sur une carte par son numéro",
                this::teleportToMap), "TP");
        register(new Command("TPPOS", "TPPOS <x> <y> [zone]",
                "aller sur une carte par ses coordonnées (zone : Incarnam, Amakna, Astrub…)",
                this::teleportToCoordinates), "GOTO");
        register(new Command("ITEM", "ITEM <numéro> [quantité] [MAX]",
                "te donner un objet par son numéro, rangé dans ton sac (MAX : jet parfait)", this::giveItem), "OBJET");
        register(new Command("ITEMSET", "ITEMSET <panoplie> [MAX]",
                "te donner tous les objets d'une panoplie par son numéro (MAX : jets parfaits), ex. ITEMSET 1",
                this::giveItemSet), "PANOPLIE");
        register(new Command("KAMAS", "KAMAS <montant>", "te donner des kamas", this::giveKamas));
        register(new Command("LEVEL", "LEVEL <niveau> [personnage]",
                "passer un personnage (toi par défaut) à un niveau ; en baissant, son équipement est retiré, "
                        + "ses caractéristiques et ses sorts repartent de zéro", this::changeLevel), "NIVEAU", "LVL");
        register(new Command("LIFE", "LIFE <points|MAX> [personnage]",
                "fixer la vie actuelle d'un personnage (toi par défaut), pour essayer la régénération ou le pain",
                combatCommands::life), "VIE");
        register(new Command("SPELL", "SPELL <sort> [niveau]",
                "coût, portée, taux et effets d'un niveau de sort (1 par défaut), ex. SPELL 141 6",
                combatCommands::spell), "SORT");
        register(new Command("MOBINFO", "MOBINFO <monstre> [grade]",
                "grades d'un monstre (vie, PA, PM, XP), ou le détail d'un grade : caractéristiques, résistances, sorts",
                combatCommands::monster));
        register(new Command("MOBSPAWN", "MOBSPAWN <monstre>[:niveau] …",
                "poser sur ta cellule un groupe temporaire (jamais réapparu), ex. MOBSPAWN 31 31:4 34",
                mapCommands::spawnGroup), "SPAWNMOB");
        register(new Command("MOBRELOAD", "MOBRELOAD", "replacer les monstres et PNJ de la carte d'après la base",
                mapCommands::reload), "RELOADMOBS");
        register(new Command("MOBRULES", "MOBRULES [groupes taille]",
                "voir ou changer le nombre de groupes et leur taille maximale sur la carte", mapCommands::rules),
                "MOBPROPS");
        register(new Command("MOBPOOL", "MOBPOOL [ADD|DEL <monstre> [niveau]]",
                "voir, ajouter ou retirer les monstres possibles sur la carte", mapCommands::pool));
        register(new Command("NPCADD", "NPCADD <pnj> [orientation]", "poser un PNJ sur ta cellule (enregistré)",
                mapCommands::addNpc), "ADDNPC");
        register(new Command("NPCDEL", "NPCDEL [cellule]", "retirer le PNJ sur ou à côté de toi (enregistré)",
                mapCommands::removeNpc), "DELNPC");
        register(new Command("WIN", "WIN", "gagner tout de suite ton combat en cours : tous les monstres tombent",
                this::winFight), "GAGNER");
        register(new Command("DUNGEON", "DUNGEON [numéro|nom]",
                "lister les donjons, ou entrer dans la première salle de l'un d'eux, ex. DUNGEON bouftou",
                this::dungeon), "DONJON");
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
        Optional<Integer> templateId = words.isEmpty() ? Optional.empty() : number(words.getFirst());
        int quantity = words.size() < 2 ? 1 : number(words.get(1)).orElse(0);
        if (templateId.isEmpty() || words.size() > 2 || quantity < 1 || quantity > MAX_QUANTITY) {
            return ConsoleReply.of(ConsoleLine.error("Usage : ITEM <numéro> [quantité 1 à " + MAX_QUANTITY
                    + "] [MAX]"));
        }
        return gifts.giveItem(admin.character().id(), templateId.get(), quantity, perfect)
                .map(template -> ConsoleReply.of(ConsoleLine.success(quantity + " × " + template.name() + " ("
                        + template.id() + ")" + (perfect ? ", jet parfait" : "") + " dans ton sac.")))
                .orElseGet(() -> ConsoleReply.of(ConsoleLine.error("Aucun objet numéro " + templateId.get() + ".")));
    }

    private ConsoleReply giveItemSet(OnlinePlayer admin, List<String> arguments) {
        List<String> words = new ArrayList<>(arguments);
        boolean perfect = !words.isEmpty() && words.getLast().equalsIgnoreCase("MAX");
        if (perfect) {
            words.removeLast();
        }
        Optional<Integer> setId = words.size() == 1 ? number(words.getFirst()) : Optional.empty();
        if (setId.isEmpty()) {
            return ConsoleReply.of(ConsoleLine.error("Usage : ITEMSET <panoplie> [MAX]"));
        }
        return gifts.giveItemSet(admin.character().id(), setId.get(), perfect)
                .map(given -> ConsoleReply.of(ConsoleLine.success(given.set().name() + " (" + given.set().id()
                        + ") : " + given.templates().size() + " objets" + (perfect ? ", jets parfaits" : "")
                        + " dans ton sac.")))
                .orElseGet(() -> ConsoleReply.of(ConsoleLine.error("Aucune panoplie numéro " + setId.get() + ".")));
    }

    private ConsoleReply winFight(OnlinePlayer admin, List<String> arguments) {
        if (!arguments.isEmpty()) {
            return ConsoleReply.of(ConsoleLine.error("Usage : WIN"));
        }
        boolean won = fights.map(service -> service.winFight(admin.character().id())).orElse(false);
        return ConsoleReply.of(won
                ? ConsoleLine.success("Combat gagné.")
                : ConsoleLine.error("Tu n'es pas en combat."));
    }

    private ConsoleReply dungeon(OnlinePlayer admin, List<String> arguments) {
        List<Dungeon> all = dungeons.map(Dungeons::all).orElse(List.of());
        if (all.isEmpty()) {
            return ConsoleReply.of(ConsoleLine.error("Aucun donjon."));
        }
        if (arguments.isEmpty()) {
            return new ConsoleReply(all.stream().map(found -> ConsoleLine.info(found.id() + " : " + found.name()
                    + " (gardien sur la carte " + found.entranceMapId() + ", première salle "
                    + found.firstRoom().mapId() + ")")).toList(), Optional.empty());
        }
        String wanted = String.join(" ", arguments);
        Optional<Integer> id = number(wanted);
        List<Dungeon> matching = all.stream()
                .filter(found -> id.map(value -> found.id() == value)
                        .orElseGet(() -> found.name().toLowerCase(Locale.ROOT)
                                .contains(wanted.toLowerCase(Locale.ROOT))))
                .toList();
        if (matching.isEmpty()) {
            return ConsoleReply.of(ConsoleLine.error("Aucun donjon « " + wanted + " ». Tape DUNGEON pour la liste."));
        }
        // Un nom exact l'emporte sur ceux qui le contiennent (« Blop » et « Blop Multicolore »).
        List<Dungeon> exact = matching.stream().filter(found -> found.name().equalsIgnoreCase(wanted)).toList();
        List<Dungeon> chosen = exact.size() == 1 ? exact : matching;
        if (chosen.size() > 1) {
            return ConsoleReply.of(ConsoleLine.error("Plusieurs donjons : " + String.join(", ",
                    chosen.stream().map(found -> found.id() + " " + found.name()).toList()) + "."));
        }
        Dungeon dungeon = chosen.getFirst();
        return reply(teleport.teleport(admin.character().id(), dungeon.firstRoom().mapId(),
                OptionalInt.of(dungeon.firstRoom().cellId())));
    }

    private ConsoleReply giveKamas(OnlinePlayer admin, List<String> arguments) {
        Optional<Long> amount = arguments.size() == 1 ? longNumber(arguments.getFirst()) : Optional.empty();
        if (amount.isEmpty() || amount.get() <= 0) {
            return ConsoleReply.of(ConsoleLine.error("Usage : KAMAS <montant>"));
        }
        gifts.giveKamas(admin.character().id(), amount.get());
        return ConsoleReply.of(ConsoleLine.success(amount.get() + " kamas ajoutés."));
    }

    private ConsoleReply changeLevel(OnlinePlayer admin, List<String> arguments) {
        Optional<Integer> level = arguments.isEmpty() || arguments.size() > 2
                ? Optional.empty()
                : number(arguments.getFirst()).filter(value -> value >= Level.MIN && value <= Level.MAX);
        if (level.isEmpty()) {
            return ConsoleReply.of(ConsoleLine.error("Usage : LEVEL <niveau " + Level.MIN + " à " + Level.MAX
                    + "> [personnage]"));
        }
        Optional<PlayerCharacter> target = arguments.size() == 2
                ? progressions.findByName(arguments.get(1))
                : Optional.of(admin.character());
        if (target.isEmpty()) {
            return ConsoleReply.of(ConsoleLine.error("Aucun personnage nommé " + arguments.get(1) + "."));
        }
        return progressions.changeLevel(target.get().id(), new Level(level.get()))
                .map(AdminConsoleService::describe)
                .orElseGet(() -> ConsoleReply.of(ConsoleLine.error("Personnage introuvable.")));
    }

    private static ConsoleReply describe(Progressions.LevelChange change) {
        String name = change.after().name().value();
        int before = change.before().level().value();
        int after = change.after().level().value();
        if (before == after) {
            return ConsoleReply.of(ConsoleLine.info(name + " est déjà niveau " + after + "."));
        }
        StringBuilder text = new StringBuilder(name).append(" passe du niveau ").append(before)
                .append(" au niveau ").append(after);
        if (change.lowered()) {
            text.append(" : ").append(count(change.unequipped(), "objet retiré", "objets retirés"))
                    .append(", caractéristiques et sorts remis à zéro");
        } else if (!change.learned().isEmpty()) {
            text.append(" et apprend ").append(count(change.learned().size(), "sort", "sorts"));
        }
        return ConsoleReply.of(ConsoleLine.success(text.append('.').toString()));
    }

    private static String count(int amount, String singular, String plural) {
        return amount + " " + (amount > 1 ? plural : singular);
    }

    @Override
    public ConsoleReply teleportOnWorldMap(CharacterId gameMaster, int x, int y) {
        Optional<OnlinePlayer> admin = presence.find(gameMaster);
        if (admin.isEmpty() || !admin.get().gameMaster()) {
            return ConsoleReply.of(ConsoleLine.error("Commande réservée aux maîtres du jeu."));
        }
        return reply(teleport.teleportToCoordinatesInCurrentSuperArea(gameMaster, x, y));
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
