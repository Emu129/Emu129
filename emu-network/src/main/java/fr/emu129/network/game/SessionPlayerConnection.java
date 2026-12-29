package fr.emu129.network.game;

import java.time.Clock;
import java.util.Objects;

import fr.emu129.application.port.out.AllegianceNotification;
import fr.emu129.application.port.out.CharacterNotification;
import fr.emu129.application.port.out.ChatNotification;
import fr.emu129.application.port.out.ExchangeNotification;
import fr.emu129.application.port.out.ExtensionNotification;
import fr.emu129.application.port.out.FightFlagNotification;
import fr.emu129.application.port.out.FightNotification;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.ItemNotification;
import fr.emu129.application.port.out.JobNotification;
import fr.emu129.application.port.out.MapNotification;
import fr.emu129.application.port.out.PartyNotification;
import fr.emu129.application.port.out.PlayerConnection;
import fr.emu129.application.port.out.QuestNotification;
import fr.emu129.network.transport.MessageSink;
import fr.emu129.protocol.outgoing.ExtensionResponse;

/** Envoie au client d'un joueur ce qui se passe autour de lui : chaque famille de nouvelles a son traducteur. */
final class SessionPlayerConnection implements PlayerConnection {

    private final MessageSink sink;
    private final MapNotificationTranslator maps;
    private final ChatNotificationTranslator chat;
    private final ItemNotificationTranslator items;
    private final QuestNotificationTranslator quests;
    private final CharacterNotificationTranslator characters;
    private final JobNotificationTranslator jobs;
    private final ExchangeNotificationTranslator exchanges;
    private final FightNotificationTranslator fights;
    private final FightFlagNotificationTranslator fightFlags;
    private final PartyNotificationTranslator party;
    private final AllegianceNotificationTranslator allegiance;

    /**
     * @param reload renvoie au client tout ce qu'il reçoit à la sélection du personnage
     * @param clock  l'heure à laquelle un groupe de monstres est montré
     */
    SessionPlayerConnection(MessageSink sink, Runnable reload, Clock clock) {
        this.sink = Objects.requireNonNull(sink, "sink");
        this.maps = new MapNotificationTranslator(sink, reload, clock);
        this.chat = new ChatNotificationTranslator(sink);
        this.items = new ItemNotificationTranslator(sink);
        this.quests = new QuestNotificationTranslator(sink);
        this.characters = new CharacterNotificationTranslator(sink);
        this.jobs = new JobNotificationTranslator(sink);
        this.exchanges = new ExchangeNotificationTranslator(sink);
        this.fights = new FightNotificationTranslator(sink);
        this.fightFlags = new FightFlagNotificationTranslator(sink);
        this.party = new PartyNotificationTranslator(sink);
        this.allegiance = new AllegianceNotificationTranslator(sink);
    }

    void subscribe(String channels, boolean enabled) {
        chat.subscribe(channels, enabled);
    }

    @Override
    public void notify(GameNotification notification) {
        switch (notification) {
            case MapNotification news -> maps.translate(news);
            case ChatNotification news -> chat.translate(news);
            case ItemNotification news -> items.translate(news);
            case QuestNotification news -> quests.translate(news);
            case CharacterNotification news -> characters.translate(news);
            case JobNotification news -> jobs.translate(news);
            case ExchangeNotification news -> exchanges.translate(news);
            case FightNotification news -> fights.translate(news);
            case FightFlagNotification news -> fightFlags.translate(news);
            case PartyNotification news -> party.translate(news);
            case AllegianceNotification news -> allegiance.translate(news);
            case ExtensionNotification news -> sink.send(new ExtensionResponse(news.packet()));
        }
    }
}
