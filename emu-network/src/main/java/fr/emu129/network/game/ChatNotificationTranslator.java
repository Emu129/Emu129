package fr.emu129.network.game;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import fr.emu129.application.port.out.ChatNotification;
import fr.emu129.domain.chat.ChatChannel;
import fr.emu129.network.transport.MessageSink;
import fr.emu129.protocol.outgoing.ChatResponse;
import fr.emu129.protocol.outgoing.SocialResponse;

/** Traduit pour le client : ce qui se dit et se montre : tchat, annonces, dés, émotes et smileys. */
final class ChatNotificationTranslator {

    static final String FRIEND_ONLINE = "0143";
    /** « Vous avez été kické par %1.%2 » */
    static final int KICKED_MESSAGE = 18;
    /** Couleur des messages du serveur (combat, objets d'apparat…). */
    private static final String NOTICE_COLOR = "888888";
    /** Couleur des annonces des maîtres du jeu : le rouge du client. Le rose est celle du canal des admins. */
    static final String ANNOUNCEMENT_COLOR = "C10000";
    /** « %1 : %2 », en rouge. */
    static final String MODERATOR_MESSAGE = "116";

    private final MessageSink sink;
    /** Canaux coupés par le joueur (cC-) : leurs messages ne lui sont pas transmis. */
    private final Set<Character> mutedChannels = ConcurrentHashMap.newKeySet();

    ChatNotificationTranslator(MessageSink sink) {
        this.sink = Objects.requireNonNull(sink, "sink");
    }

    void subscribe(String channels, boolean enabled) {
        for (char channel : channels.toCharArray()) {
            if (enabled) {
                mutedChannels.remove(channel);
            } else {
                mutedChannels.add(channel);
            }
        }
    }

    void translate(ChatNotification notification) {
        switch (notification) {
            case ChatNotification.EmotesChanged changed ->
                    sink.send(new SocialResponse.EmoteList(changed.emotes().mask(), 0));
            case ChatNotification.EmoteLearned learned ->
                    sink.send(new SocialResponse.EmoteLearned(learned.emoteId()));
            case ChatNotification.EmotePlayed emote ->
                    sink.send(new SocialResponse.EmotePlayed(emote.characterId().value(), emote.emoteId()));
            case ChatNotification.SmileyShown smiley ->
                    sink.send(new SocialResponse.SmileyShown(smiley.characterId().value(), smiley.smileyId()));
            case ChatNotification.Information information ->
                    sink.send(new ChatResponse.ServerNotice(information.text(), NOTICE_COLOR));
            case ChatNotification.Announcement announcement ->
                    sink.send(new ChatResponse.ServerNotice(announcement.text(), ANNOUNCEMENT_COLOR));
            case ChatNotification.Kicked kicked -> sink.send(new ChatResponse.ClosingMessage(KICKED_MESSAGE,
                    List.of(kicked.gameMasterName(), kicked.reason().isEmpty() ? "" : "\n" + kicked.reason())));
            case ChatNotification.ModeratorMessage message ->
                    sink.send(new ChatResponse.InfoMessage(MODERATOR_MESSAGE, "[Modération] "
                            + playerLink(message.moderatorName()) + '~' + asParameter(message.text().value())));
            case ChatNotification.ModeratorMessageSent message ->
                    sink.send(new ChatResponse.InfoMessage(MODERATOR_MESSAGE, "[Modération] à "
                            + playerLink(message.recipientName()) + '~' + asParameter(message.text().value())));
            case ChatNotification.FriendArrived friend -> sink.send(new ChatResponse.InfoMessage(FRIEND_ONLINE,
                    friend.accountNickname() + " (" + playerLink(friend.characterName()) + ")"));
            case ChatNotification.DiceRolled rolled -> {
                if (!mutedChannels.contains(InGameMapper.subscriptionSymbol(rolled.channel()))) {
                    sink.send(new ChatResponse.DiceRolled(rolled.roller().id().value(),
                            rolled.roller().name().value(), rolled.dice().count(), rolled.dice().faces(),
                            rolled.total(), rolled.channel() == ChatChannel.GUILD ? "GUILD" : ""));
                }
            }
            case ChatNotification.ChatMessageReceived message -> {
                if (!mutedChannels.contains(InGameMapper.subscriptionSymbol(message.channel()))) {
                    sink.send(new ChatResponse.ChatMessage(InGameMapper.outgoingSymbol(message.channel()),
                            message.speaker().id().value(), message.speaker().name().value(),
                            message.text().value(), message.attachments()));
                }
            }
        }
    }

    /** Le nom du personnage ouvre le menu d'un joueur, comme dans le tchat. */
    private static String playerLink(String name) {
        return "<b><a href='asfunction:onHref,ShowPlayerPopupMenu," + name + "'>" + name + "</a></b>";
    }

    /**
     * « ; », « ~ » et « | » séparent les messages et leurs paramètres : le client couperait le texte. Il envoie les
     * chevrons sous la forme « &amp;lt; », dont le point-virgule compte aussi.
     */
    private static String asParameter(String text) {
        return text.replace("&lt;", "‹").replace("&gt;", "›").replace(';', ',').replace('~', '-').replace('|', '/');
    }
}
