package fr.emu129.network.game;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import fr.emu129.application.port.in.admin.ConsoleReply;
import fr.emu129.application.port.in.chat.ChatCommandReply;
import fr.emu129.application.port.in.game.RollDiceResult;
import fr.emu129.application.port.in.game.SpeakCommand;
import fr.emu129.application.port.in.game.SpeakResult;
import fr.emu129.domain.chat.ChatChannel;
import fr.emu129.network.transport.MessageSink;
import fr.emu129.protocol.incoming.GameRequest;
import fr.emu129.protocol.outgoing.ChatResponse;

/** Le tchat, les dés et la console des maîtres du jeu. */
final class ChatHandler implements RequestHandler {

    private static final Logger LOGGER = LoggerFactory.getLogger(ChatHandler.class);

    /** « Vous avez récupéré %1 points d'énergie en vous reposant. » */
    private static final String FLOOD_MESSAGE_ID = "0115";
    private static final String REPEATED_MESSAGE_ID = "184";
    static final String COMMAND_COLOR = "00a0c0";
    private static final String VIP_ONLY = "Seuls les joueurs VIP peuvent écrire dans le canal VIP. Clique sur"
            + " « Abonne-toi » au choix du personnage pour découvrir l'abonnement.";
    /** cMKT : copie d'un message privé envoyé, affichée « à destinataire ». */
    private static final String PRIVATE_ECHO = "T";

    private final MessageSink sink;
    private final GameUseCases useCases;
    private final ActivePlayer player;
    private final AvailabilityHandler availability;
    private final AllegianceHandler allegiance;

    ChatHandler(MessageSink sink, GameUseCases useCases, ActivePlayer player, AvailabilityHandler availability,
                AllegianceHandler allegiance) {
        this.sink = Objects.requireNonNull(sink, "sink");
        this.useCases = Objects.requireNonNull(useCases, "useCases");
        this.player = Objects.requireNonNull(player, "player");
        this.availability = Objects.requireNonNull(availability, "availability");
        this.allegiance = Objects.requireNonNull(allegiance, "allegiance");
    }

    @Override
    public boolean handle(GameRequest request) {
        switch (request) {
            case GameRequest.ChatMessage message -> speak(message);
            case GameRequest.DiceRollRequest dice -> rollDice(dice);
            case GameRequest.AdminCommand command -> runConsole(
                    () -> useCases.adminConsole().execute(player.id(), command.commandLine()));
            case GameRequest.AdminWorldMapTeleport click -> runConsole(
                    () -> useCases.adminConsole().teleportOnWorldMap(player.id(), click.x(), click.y()));
            default -> {
                return false;
            }
        }
        return true;
    }

    private void speak(GameRequest.ChatMessage message) {
        if (!player.inGame()) {
            return;
        }
        Optional<ChatCommandReply> commandReply = useCases.chatCommands().run(player.id(), message.text());
        if (commandReply.isPresent()) {
            showCommandReply(commandReply.get());
            return;
        }
        ChatChannel channel = InGameMapper.incomingChannel(message.channel());
        SpeakCommand command = channel == ChatChannel.PRIVATE
                ? SpeakCommand.whisper(player.id(), message.channel(), message.text(), message.attachments())
                : new SpeakCommand(player.id(), channel, message.text(), message.attachments());
        switch (useCases.speak().speak(command)) {
            case SpeakResult.Sent sent -> LOGGER.trace("{} listeners", sent.listeners());
            case SpeakResult.Whispered whispered -> {
                sink.send(new ChatResponse.ChatMessage(PRIVATE_ECHO,
                        whispered.recipient().id().value(), whispered.recipient().name().value(),
                        whispered.text().value(), whispered.attachments()));
                availability.remindWhenAway();
            }
            case SpeakResult.RecipientUnreachable away -> availability.explainUnreachable(away.name());
            case SpeakResult.RecipientNotFound notFound -> sink.send(new ChatResponse.RecipientOffline(notFound.name()));
            case SpeakResult.TooSoon early ->
                    sink.send(new ChatResponse.InfoMessage(FLOOD_MESSAGE_ID, String.valueOf(early.secondsLeft())));
            case SpeakResult.Repeated repeated ->
                    sink.send(new ChatResponse.InfoMessage(REPEATED_MESSAGE_ID, ""));
            case SpeakResult.Unavailable closed when channel == ChatChannel.ALIGNMENT -> allegiance.explainChannel();
            case SpeakResult.Unavailable closed when channel == ChatChannel.VIP ->
                    sink.send(new ChatResponse.ServerNotice(VIP_ONLY, COMMAND_COLOR));
            case SpeakResult result -> LOGGER.debug("Message of {} not sent: {}", player.name().value(), result);
        }
    }

    private void rollDice(GameRequest.DiceRollRequest dice) {
        RollDiceResult result = useCases.rollDice().rollDice(player.id(),
                InGameMapper.incomingChannel(dice.channel()), dice.count(), dice.faces());
        if (result instanceof RollDiceResult.Refused refused) {
            sink.send(new ChatResponse.DiceRefused(switch (refused.reason()) {
                case TOO_FEW_DICE -> "DICE_ERROR_MIN_DICES_COUNT";
                case TOO_MANY_DICE -> "DICE_ERROR_MAX_DICES_COUNT";
                case TOO_FEW_FACES -> "DICE_ERROR_MIN_FACES_COUNT";
                case TOO_MANY_FACES -> "DICE_ERROR_MAX_FACES_COUNT";
                case TOO_SOON -> "DICE_ERROR_RATE_LIMITED";
            }, refused.limit()));
        }
    }

    /** Réponse à une commande « ! » du tchat : rien n'est diffusé aux autres joueurs. */
    private void showCommandReply(ChatCommandReply reply) {
        for (ChatCommandReply.Line line : reply.lines()) {
            sink.send(switch (line.target()) {
                case CHAT -> new ChatResponse.ServerNotice(line.text(), COMMAND_COLOR);
                case CONSOLE -> new ChatResponse.ConsoleMessage(InGameMapper.consoleType(ConsoleReply.Level.SUCCESS),
                        line.text());
            });
        }
        reply.teleported().ifPresent(teleported -> player.changeMap(teleported.map()));
    }

    private void runConsole(Supplier<ConsoleReply> command) {
        if (!player.inGame()) {
            return;
        }
        ConsoleReply reply = command.get();
        for (ConsoleReply.ConsoleLine line : reply.lines()) {
            sink.send(new ChatResponse.ConsoleMessage(InGameMapper.consoleType(line.level()), line.text()));
        }
        reply.teleported().ifPresent(teleported -> {
            LOGGER.info("{} teleported to map {} cell {}", player.name().value(), teleported.map().id(),
                    teleported.cellId());
            player.changeMap(teleported.map());
        });
    }
}
