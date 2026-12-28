package fr.emu129.application.service.social;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.concurrent.ConcurrentHashMap;

import fr.emu129.application.port.in.social.AvailabilityUseCase;
import fr.emu129.application.port.out.AccountRepository;
import fr.emu129.application.port.out.ContactRepository;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PlayerConnection;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.domain.account.Account;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.social.ContactKind;

/** Retient qui s'est dit absent ou invisible, le temps d'une connexion. */
public final class AvailabilityService implements AvailabilityUseCase {

    private static final String ACCOUNT_PREFIX = "*";

    private final PresenceRegistry presence;
    private final AccountRepository accounts;
    private final ContactRepository contacts;
    private final MapRepository maps;
    private final Map<CharacterId, State> states = new ConcurrentHashMap<>();

    public AvailabilityService(PresenceRegistry presence, AccountRepository accounts, ContactRepository contacts,
                               MapRepository maps) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.accounts = Objects.requireNonNull(accounts, "accounts");
        this.contacts = Objects.requireNonNull(contacts, "contacts");
        this.maps = Objects.requireNonNull(maps, "maps");
    }

    @Override
    public boolean toggleAway(CharacterId characterId) {
        Optional<OnlinePlayer> player = presence.find(characterId);
        if (player.isEmpty()) {
            return false;
        }
        State before = stateOf(player.get());
        states.put(characterId, new State(before.connection(), !before.away(), before.invisible()));
        return !before.away();
    }

    @Override
    public boolean toggleInvisible(CharacterId characterId) {
        Optional<OnlinePlayer> player = presence.find(characterId);
        if (player.isEmpty()) {
            return false;
        }
        State before = stateOf(player.get());
        states.put(characterId, new State(before.connection(), before.away(), !before.invisible()));
        return !before.invisible();
    }

    @Override
    public boolean isAway(CharacterId characterId) {
        return presence.find(characterId).map(this::stateOf).filter(State::away).isPresent();
    }

    /** Un maître du jeu joint tout le monde ; un invisible ne reçoit que ses amis, un absent personne. */
    public boolean reaches(OnlinePlayer sender, OnlinePlayer recipient) {
        return sender.gameMaster() || !stateOf(recipient).away() && seenBy(sender, recipient);
    }

    /** Vrai si ce joueur paraît en jeu aux yeux de l'autre. */
    public boolean seenBy(OnlinePlayer viewer, OnlinePlayer target) {
        return !stateOf(target).invisible() || viewer.character().id().equals(target.character().id())
                || isFriend(target, viewer);
    }

    @Override
    public Optional<Whereabouts> whoIs(CharacterId characterId, String name) {
        Optional<OnlinePlayer> asking = presence.find(characterId);
        if (asking.isEmpty()) {
            return Optional.empty();
        }
        OnlinePlayer viewer = asking.get();
        return (name.isBlank() ? asking : findOnline(name.strip()))
                .filter(target -> seenBy(viewer, target))
                .flatMap(target -> accounts.findById(target.character().accountId())
                        .map(account -> describe(viewer, target, account)));
    }

    private Whereabouts describe(OnlinePlayer viewer, OnlinePlayer target, Account account) {
        boolean known = viewer.character().id().equals(target.character().id())
                || isFriend(viewer, target) && isFriend(target, viewer);
        return new Whereabouts(account.nickname(), target.character().name().value(), target.fighting(),
                known ? maps.findAreaId(target.mapId()) : OptionalInt.empty());
    }

    private Optional<OnlinePlayer> findOnline(String name) {
        if (!name.startsWith(ACCOUNT_PREFIX)) {
            return presence.findByName(name);
        }
        return accounts.findByNickname(name.substring(ACCOUNT_PREFIX.length()))
                .flatMap(account -> presence.all().stream()
                        .filter(player -> player.character().accountId().equals(account.id()))
                        .findFirst());
    }

    private boolean isFriend(OnlinePlayer owner, OnlinePlayer contact) {
        return contacts.isContact(owner.character().accountId(), contact.character().accountId(), ContactKind.FRIEND);
    }

    /** Un état ne survit pas à la connexion où il a été choisi. */
    private State stateOf(OnlinePlayer player) {
        State state = states.get(player.character().id());
        return state != null && state.connection() == player.connection() ? state
                : new State(player.connection(), false, false);
    }

    private record State(PlayerConnection connection, boolean away, boolean invisible) {
    }
}
