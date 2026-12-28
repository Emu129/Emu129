package fr.emu129.network.game;

import java.util.Objects;

import fr.emu129.application.port.in.social.AddContactResult;
import fr.emu129.application.port.in.social.Contact;
import fr.emu129.domain.social.ContactKind;
import fr.emu129.network.transport.MessageSink;
import fr.emu129.protocol.incoming.GameRequest;
import fr.emu129.protocol.outgoing.MapResponse;
import fr.emu129.protocol.outgoing.SocialResponse;

/** Les amis et les ennemis du compte. */
final class ContactHandler implements RequestHandler {

    private final MessageSink sink;
    private final GameUseCases useCases;
    private final ActivePlayer player;
    private final SpouseHandler spouses;

    ContactHandler(MessageSink sink, GameUseCases useCases, ActivePlayer player, SpouseHandler spouses) {
        this.sink = Objects.requireNonNull(sink, "sink");
        this.useCases = Objects.requireNonNull(useCases, "useCases");
        this.player = Objects.requireNonNull(player, "player");
        this.spouses = Objects.requireNonNull(spouses, "spouses");
    }

    @Override
    public boolean handle(GameRequest request) {
        switch (request) {
            case GameRequest.ContactList list -> {
                sink.send(new SocialResponse.ContactList(list.kind(),
                        useCases.manageContacts().list(player.id(), kindOf(list.kind())).stream()
                                .map(ContactHandler::toEntry).toList()));
                if (list.kind() == GameRequest.ContactListKind.FRIENDS) {
                    spouses.showSpouse();
                }
            }
            case GameRequest.ContactAddition addition -> addContact(addition);
            case GameRequest.ContactNoteChange change -> {
                useCases.manageContacts().writeNote(player.id(), kindOf(change.kind()), change.accountNickname(),
                        change.note());
                sink.send(new MapResponse.Acknowledged());
            }
            case GameRequest.ContactRemoval removal -> sink.send(new SocialResponse.ContactRemoved(removal.kind(),
                    useCases.manageContacts().remove(player.id(), kindOf(removal.kind()), removal.target())));
            case GameRequest.FriendConnectionNotice notice -> {
                useCases.manageContacts().changeFriendAlerts(player.id(), notice.enabled());
                sink.send(new SocialResponse.FriendConnectionAlerts(notice.enabled()));
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    private void addContact(GameRequest.ContactAddition addition) {
        AddContactResult result = useCases.manageContacts().add(player.id(), kindOf(addition.kind()),
                addition.target());
        sink.send(switch (result) {
            case AddContactResult.Added added -> new SocialResponse.ContactAdded(addition.kind(), toEntry(added.contact()));
            case AddContactResult.NotFound notFound -> new SocialResponse.ContactNotAdded(addition.kind(), 'f');
            case AddContactResult.Self self -> new SocialResponse.ContactNotAdded(addition.kind(), 'y');
            case AddContactResult.AlreadyListed already -> new SocialResponse.ContactNotAdded(addition.kind(), 'a');
            case AddContactResult.ListFull full -> new SocialResponse.ContactNotAdded(addition.kind(), 'm');
        });
    }

    private static ContactKind kindOf(GameRequest.ContactListKind kind) {
        return kind == GameRequest.ContactListKind.FRIENDS ? ContactKind.FRIEND : ContactKind.ENEMY;
    }

    private static SocialResponse.ContactEntry toEntry(Contact contact) {
        return new SocialResponse.ContactEntry(contact.accountNickname(), contact.note().text(),
                contact.online().map(online -> new SocialResponse.OnlineContact(online.id().value(),
                        online.name().value(), online.level().value(), online.gender().id(),
                        online.breed().skinFor(online.gender()), contact.mutual(), contact.fighting())));
    }
}
