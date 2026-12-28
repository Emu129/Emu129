package fr.emu129.application.fake;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import fr.emu129.application.port.out.ContactRepository;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.social.ContactKind;
import fr.emu129.domain.social.ContactNote;

public final class InMemoryContactRepository implements ContactRepository {

    private final List<Link> links = new ArrayList<>();
    private final Map<Link, ContactNote> notes = new HashMap<>();
    private final Set<AccountId> declinedAlerts = new HashSet<>();

    @Override
    public List<AccountId> findContacts(AccountId owner, ContactKind kind) {
        return links.stream().filter(link -> link.owner().equals(owner) && link.kind() == kind)
                .map(Link::contact).toList();
    }

    @Override
    public boolean isContact(AccountId owner, AccountId contact, ContactKind kind) {
        return links.contains(new Link(owner, contact, kind));
    }

    @Override
    public void add(AccountId owner, AccountId contact, ContactKind kind) {
        links.add(new Link(owner, contact, kind));
    }

    @Override
    public ContactNote noteOf(AccountId owner, AccountId contact, ContactKind kind) {
        return notes.getOrDefault(new Link(owner, contact, kind), ContactNote.NONE);
    }

    @Override
    public boolean changeNote(AccountId owner, AccountId contact, ContactKind kind, ContactNote note) {
        boolean listed = isContact(owner, contact, kind);
        if (listed) {
            notes.put(new Link(owner, contact, kind), note);
        }
        return listed;
    }

    @Override
    public boolean wantsFriendAlerts(AccountId owner) {
        return !declinedAlerts.contains(owner);
    }

    @Override
    public void changeFriendAlerts(AccountId owner, boolean wanted) {
        if (wanted) {
            declinedAlerts.remove(owner);
        } else {
            declinedAlerts.add(owner);
        }
    }

    @Override
    public boolean remove(AccountId owner, AccountId contact, ContactKind kind) {
        return links.remove(new Link(owner, contact, kind));
    }

    private record Link(AccountId owner, AccountId contact, ContactKind kind) {
    }
}
