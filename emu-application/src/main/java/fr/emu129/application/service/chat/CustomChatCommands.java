package fr.emu129.application.service.chat;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.BiPredicate;
import java.util.function.IntPredicate;
import java.util.function.Predicate;

import fr.emu129.application.port.in.chat.ChatCommandReply;
import fr.emu129.application.port.in.chat.ChatCommandReply.Line;
import fr.emu129.application.port.in.game.TeleportResult;
import fr.emu129.application.port.in.game.TeleportUseCase;
import fr.emu129.application.port.out.CustomCommandRepository;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.LifeState;
import fr.emu129.domain.chat.CustomCommand;
import fr.emu129.domain.item.ItemConditions;
import fr.emu129.domain.world.MapPlace;
import fr.emu129.domain.world.MapPosition;

/**
 * Commandes du tchat réglées en base (table {@code chat_commands}), comme « !shop ». Une commande qui téléporte est
 * refusée là où une potion de rappel le serait : en combat, mort, ou sur une carte qui l'interdit (prison, donjon).
 * Seule exception, Incarnam : toutes ses cartes l'interdisent, mais ces commandes y marchent.
 */
public final class CustomChatCommands {

    private final CustomCommandRepository commands;
    private final TeleportUseCase teleport;
    private final MapRepository maps;
    private final Inventories inventories;
    private final BiPredicate<OnlinePlayer, ItemConditions> conditions;
    private final Predicate<CharacterId> exchanging;
    private final IntPredicate closedMaps;

    /**
     * @param conditions dit si un joueur remplit des conditions
     * @param exchanging dit si un joueur a un échange, une boutique ou un coffre ouvert
     * @param closedMaps les cartes du Duty Free quand ce serveur l'a fermé : aucune commande n'y mène
     */
    public CustomChatCommands(CustomCommandRepository commands, TeleportUseCase teleport, MapRepository maps,
                              Inventories inventories, BiPredicate<OnlinePlayer, ItemConditions> conditions,
                              Predicate<CharacterId> exchanging, IntPredicate closedMaps) {
        this.commands = Objects.requireNonNull(commands, "commands");
        this.teleport = Objects.requireNonNull(teleport, "teleport");
        this.maps = Objects.requireNonNull(maps, "maps");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.conditions = Objects.requireNonNull(conditions, "conditions");
        this.exchanging = Objects.requireNonNull(exchanging, "exchanging");
        this.closedMaps = Objects.requireNonNull(closedMaps, "closedMaps");
    }

    /** Les commandes dont ce joueur remplit les conditions, sauf celles qui mènent au Duty Free fermé. */
    List<CustomCommand> offeredTo(OnlinePlayer player) {
        return commands.findAll().stream()
                .filter(command -> conditions.test(player, command.conditions()))
                .filter(command -> !leadsToClosedMap(command))
                .toList();
    }

    /** @return vide si aucune commande ne porte ce nom */
    Optional<ChatCommandReply> run(OnlinePlayer player, String name) {
        return commands.findAll().stream()
                .filter(command -> command.name().equalsIgnoreCase(name))
                .findFirst()
                .map(command -> run(player, command));
    }

    private ChatCommandReply run(OnlinePlayer player, CustomCommand command) {
        CharacterId id = player.character().id();
        Kamas kamas = inventories.kamasOf(id).orElse(Kamas.ZERO);
        Optional<String> refusal = refusal(player, command, kamas);
        if (refusal.isPresent()) {
            return ChatCommandReply.of(Line.chat(refusal.get()));
        }
        Optional<TeleportResult.Teleported> arrived = command.destination().flatMap(place -> bring(id, place));
        if (command.destination().isPresent() && arrived.isEmpty()) {
            return ChatCommandReply.of(Line.chat("Cette destination n'existe pas."));
        }
        if (command.price() > 0) {
            inventories.setKamas(id, kamas.minus(command.price()));
        }
        return new ChatCommandReply(command.messages().stream().map(Line::chat).toList(), arrived);
    }

    /** Pourquoi ce joueur ne peut pas utiliser cette commande maintenant ; vide s'il le peut. */
    private Optional<String> refusal(OnlinePlayer player, CustomCommand command, Kamas kamas) {
        if (leadsToClosedMap(command)) {
            return Optional.of("Le Duty Free est fermé sur ce serveur.");
        }
        if (!conditions.test(player, command.conditions())) {
            return Optional.of("Tu ne remplis pas les conditions pour utiliser cette commande.");
        }
        return command.destination().flatMap(destination -> travelRefusal(player, destination))
                .or(() -> kamas.amount() < command.price()
                        ? Optional.of("Cette commande coûte " + command.price() + " kamas.")
                        : Optional.empty());
    }

    private boolean leadsToClosedMap(CustomCommand command) {
        return command.destination().filter(destination -> closedMaps.test(destination.mapId())).isPresent();
    }

    private Optional<String> travelRefusal(OnlinePlayer player, MapPosition destination) {
        if (player.fighting()) {
            return Optional.of("Impossible de se téléporter en combat.");
        }
        if (player.character().energy().state() != LifeState.ALIVE) {
            return Optional.of("Impossible de se téléporter avant d'être revenu à la vie.");
        }
        if (!allowsTeleport(player.mapId())) {
            return Optional.of("Impossible de se téléporter depuis cette carte.");
        }
        if (exchanging.test(player.character().id())) {
            return Optional.of("Ferme d'abord la fenêtre d'échange.");
        }
        return player.mapId() == destination.mapId() ? Optional.of("Tu y es déjà.") : Optional.empty();
    }

    private boolean allowsTeleport(int mapId) {
        return maps.findCapabilities(mapId).allowsTeleport()
                || maps.findPlace(mapId).filter(MapPlace::inBeginnerArea).isPresent();
    }

    private Optional<TeleportResult.Teleported> bring(CharacterId id, MapPosition destination) {
        return Optional.of(teleport.teleport(id, destination.mapId(), OptionalInt.of(destination.cellId())))
                .filter(TeleportResult.Teleported.class::isInstance)
                .map(TeleportResult.Teleported.class::cast);
    }
}
