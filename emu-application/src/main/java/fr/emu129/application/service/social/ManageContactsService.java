package fr.emu129.application.service.social;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiPredicate;

import fr.emu129.application.port.in.social.AddContactResult;
import fr.emu129.application.port.in.social.Contact;
import fr.emu129.application.port.in.social.ManageContactsUseCase;
import fr.emu129.application.port.out.AccountRepository;
import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.application.port.out.ContactRepository;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.domain.account.Account;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.social.ContactKind;
import fr.emu129.domain.social.ContactNote;

/** Les listes appartiennent au compte : tous ses personnages partagent les mêmes amis et ennemis. */
public final class ManageContactsService implements ManageContactsUseCase {

    /** Au-delà, le client affiche « liste pleine ». */
    static final int MAX_CONTACTS = 100;

    private final PresenceRegistry presence;
    private final AccountRepository accounts;
    private final CharacterRepository characters;
    private final ContactRepository contacts;
    private final BiPredicate<OnlinePlayer, OnlinePlayer> seenBy;

    public ManageContactsService(PresenceRegistry presence, AccountRepository accounts, CharacterRepository characters,
                                 ContactRepository contacts) {
        this(presence, accounts, characters, contacts, (viewer, target) -> true);
    }

    /** @param seenBy si le second paraît en jeu aux yeux du premier : il peut s'être rendu invisible */
    public ManageContactsService(PresenceRegistry presence, AccountRepository accounts, CharacterRepository characters,
                                 ContactRepository contacts, BiPredicate<OnlinePlayer, OnlinePlayer> seenBy) {
        this.seenBy = Objects.requireNonNull(seenBy, "seenBy");
        this.presence = Objects.requireNonNull(presence, "presence");
        this.accounts = Objects.requireNonNull(accounts, "accounts");
        this.characters = Objects.requireNonNull(characters, "characters");
        this.contacts = Objects.requireNonNull(contacts, "contacts");
    }

    @Override
    public List<Contact> list(CharacterId characterId, ContactKind kind) {
        Optional<AccountId> owner = ownerOf(characterId);
        if (owner.isEmpty()) {
            return List.of();
        }
        return contacts.findContacts(owner.get(), kind).stream()
                .flatMap(contact -> accounts.findById(contact).stream())
                .map(account -> describe(owner.get(), account, kind))
                .toList();
    }

    @Override
    public AddContactResult add(CharacterId characterId, ContactKind kind, String name) {
        Optional<AccountId> owner = ownerOf(characterId);
        Optional<Account> target = resolve(name);
        if (owner.isEmpty() || target.isEmpty()) {
            return new AddContactResult.NotFound();
        }
        if (target.get().id().equals(owner.get())) {
            return new AddContactResult.Self();
        }
        if (contacts.isContact(owner.get(), target.get().id(), kind)) {
            return new AddContactResult.AlreadyListed();
        }
        if (contacts.findContacts(owner.get(), kind).size() >= MAX_CONTACTS) {
            return new AddContactResult.ListFull();
        }
        contacts.add(owner.get(), target.get().id(), kind);
        return new AddContactResult.Added(describe(owner.get(), target.get(), kind));
    }

    @Override
    public boolean remove(CharacterId characterId, ContactKind kind, String name) {
        Optional<AccountId> owner = ownerOf(characterId);
        Optional<Account> target = resolve(name);
        return owner.isPresent() && target.isPresent() && contacts.remove(owner.get(), target.get().id(), kind);
    }

    @Override
    public void writeNote(CharacterId characterId, ContactKind kind, String accountNickname, String note) {
        ownerOf(characterId).ifPresent(owner -> accounts.findByNickname(accountNickname).ifPresent(contact ->
                contacts.changeNote(owner, contact.id(), kind, ContactNote.written(note))));
    }

    @Override
    public void announceArrival(CharacterId characterId) {
        presence.find(characterId).ifPresent(arrived -> accounts.findById(arrived.character().accountId())
                .ifPresent(account -> presence.all().stream()
                        .filter(player -> !player.character().accountId().equals(account.id()))
                        .filter(player -> awaits(player, account.id()) && seenBy.test(player, arrived))
                        .forEach(player -> player.connection().notify(new GameNotification.FriendArrived(
                                account.nickname(), arrived.character().name().value())))));
    }

    private boolean awaits(OnlinePlayer player, AccountId arrived) {
        AccountId owner = player.character().accountId();
        return contacts.isContact(owner, arrived, ContactKind.FRIEND) && contacts.wantsFriendAlerts(owner);
    }

    @Override
    public boolean wantsFriendAlerts(AccountId accountId) {
        return contacts.wantsFriendAlerts(accountId);
    }

    @Override
    public void changeFriendAlerts(CharacterId characterId, boolean wanted) {
        ownerOf(characterId).ifPresent(owner -> contacts.changeFriendAlerts(owner, wanted));
    }

    private Optional<AccountId> ownerOf(CharacterId characterId) {
        return presence.find(characterId).map(player -> player.character().accountId());
    }

    /** « %Nom » : un personnage ; « *Pseudo » : un compte ; un nom seul : un personnage, sinon un pseudo. */
    private Optional<Account> resolve(String name) {
        String trimmed = name.strip();
        if (trimmed.startsWith("*")) {
            return accounts.findByNickname(trimmed.substring(1));
        }
        boolean characterOnly = trimmed.startsWith("%");
        String characterName = characterOnly ? trimmed.substring(1) : trimmed;
        Optional<Account> owner = characters.findByName(characterName)
                .flatMap(character -> accounts.findById(character.accountId()));
        return owner.isPresent() || characterOnly ? owner : accounts.findByNickname(trimmed);
    }

    private Optional<OnlinePlayer> onlineAs(AccountId account) {
        return presence.all().stream()
                .filter(player -> player.character().accountId().equals(account))
                .findFirst();
    }

    private Contact describe(AccountId owner, Account contact, ContactKind kind) {
        Optional<OnlinePlayer> online = onlineAs(contact.id())
                .filter(target -> onlineAs(owner).filter(viewer -> seenBy.test(viewer, target)).isPresent());
        return new Contact(contact.nickname(), contacts.noteOf(owner, contact.id(), kind),
                online.map(OnlinePlayer::character), contacts.isContact(contact.id(), owner, kind),
                online.filter(OnlinePlayer::fighting).isPresent());
    }
}
