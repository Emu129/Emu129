package fr.emu129.application.fake;

import java.util.ArrayList;
import java.util.List;

import fr.emu129.application.port.out.ContactRepository;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.social.ContactKind;

public final class InMemoryContactRepository implements ContactRepository {

    private final List<Link> links = new ArrayList<>();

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
    public boolean remove(AccountId owner, AccountId contact, ContactKind kind) {
        return links.remove(new Link(owner, contact, kind));
    }

    private record Link(AccountId owner, AccountId contact, ContactKind kind) {
    }
}
