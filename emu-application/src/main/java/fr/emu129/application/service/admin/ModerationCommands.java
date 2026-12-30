package fr.emu129.application.service.admin;

import static fr.emu129.application.service.admin.Replies.error;
import static fr.emu129.application.service.admin.Replies.success;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.concurrent.atomic.AtomicInteger;

import fr.emu129.application.port.in.admin.ConsoleReply;
import fr.emu129.application.port.in.game.TeleportResult;
import fr.emu129.application.port.in.game.TeleportUseCase;
import fr.emu129.application.port.out.AccountDisconnector;
import fr.emu129.application.port.out.AccountRepository;
import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.application.port.out.ChatNotification;
import fr.emu129.application.port.out.MapNotification;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.character.SavePoints;
import fr.emu129.domain.account.Account;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.world.MapPosition;

/** Commandes de la console contre les joueurs qui se tiennent mal : les exclure, les bannir, les mettre en prison. */
public final class ModerationCommands implements ConsoleCommands {

    /**
     * La prison des maîtres du jeu, en [666,666] : la carte interdit téléportations, défis et sauvegardes, et ses quatre
     * cellules ne s'ouvrent que si l'on se tient sur une dalle du couloir (portes 19 à 22 de la base monde).
     */
    public static final int JAIL_MAP = 666;
    /** Le milieu de chaque cellule. */
    static final List<Integer> JAIL_CELLS = List.of(148, 156, 380, 388);

    private final PresenceRegistry presence;
    private final CharacterRepository characters;
    private final AccountRepository accounts;
    private final AccountDisconnector disconnector;
    private final TeleportUseCase teleport;
    private final SavePoints savePoints;
    private final AtomicInteger nextJailCell = new AtomicInteger();

    /** @param disconnector ferme la connexion d'un compte à ce serveur de jeu */
    public ModerationCommands(PresenceRegistry presence, CharacterRepository characters, AccountRepository accounts,
                              AccountDisconnector disconnector, TeleportUseCase teleport, SavePoints savePoints) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.characters = Objects.requireNonNull(characters, "characters");
        this.accounts = Objects.requireNonNull(accounts, "accounts");
        this.disconnector = Objects.requireNonNull(disconnector, "disconnector");
        this.teleport = Objects.requireNonNull(teleport, "teleport");
        this.savePoints = Objects.requireNonNull(savePoints, "savePoints");
    }

    @Override
    public List<ConsoleCommand> commands() {
        return List.of(
                ConsoleCommand.of("KICK", "KICK <personnage> [motif]", "déconnecter un joueur, qui peut revenir",
                        this::kick, "EXCLURE"),
                ConsoleCommand.of("BAN", "BAN <personnage> [motif]",
                        "bannir le compte d'un personnage, en jeu ou non, et le déconnecter", this::ban, "BANNIR"),
                ConsoleCommand.of("UNBAN", "UNBAN <personnage>", "lever le bannissement du compte d'un personnage",
                        this::unban, "DEBANNIR"),
                ConsoleCommand.of("JAIL", "JAIL <personnage>",
                        "enfermer un personnage, en jeu ou non, dans la prison des maîtres du jeu", this::jail, "PRISON"),
                ConsoleCommand.of("UNJAIL", "UNJAIL <personnage>",
                        "sortir un personnage de cette prison, à son point de sauvegarde", this::unjail, "LIBERER"));
    }

    private ConsoleReply kick(OnlinePlayer admin, List<String> arguments) {
        if (arguments.isEmpty()) {
            return error("Usage : KICK <personnage> [motif]");
        }
        Optional<OnlinePlayer> target = presence.findByName(arguments.getFirst());
        if (target.isEmpty()) {
            return error(arguments.getFirst() + " n'est pas en jeu.");
        }
        AccountId account = target.get().character().accountId();
        if (account.equals(admin.character().accountId())) {
            return error("Tu ne peux pas t'exclure toi-même.");
        }
        disconnect(admin, account, reason(arguments));
        return success(target.get().character().name().value() + " est déconnecté.");
    }

    private ConsoleReply ban(OnlinePlayer admin, List<String> arguments) {
        if (arguments.isEmpty()) {
            return error("Usage : BAN <personnage> [motif]");
        }
        if (presence.findByName(arguments.getFirst()).filter(player -> player.character().id().isBot()).isPresent()) {
            // Sans compte à bannir, un bot s'en va, et son personnage ne revient jamais.
            return kick(admin, arguments);
        }
        Optional<Account> account = accountOf(arguments.getFirst());
        if (account.isEmpty()) {
            return notFound(arguments.getFirst());
        }
        if (account.get().id().equals(admin.character().accountId())) {
            return error("Tu ne peux pas te bannir toi-même.");
        }
        accounts.updateBanned(account.get().id(), true);
        disconnect(admin, account.get().id(), "Compte banni. " + reason(arguments));
        return success("Le compte " + account.get().nickname() + " (" + arguments.getFirst() + ") est banni.");
    }

    private ConsoleReply unban(OnlinePlayer admin, List<String> arguments) {
        if (arguments.size() != 1) {
            return error("Usage : UNBAN <personnage>");
        }
        Optional<Account> account = accountOf(arguments.getFirst());
        if (account.isEmpty()) {
            return notFound(arguments.getFirst());
        }
        if (!account.get().banned()) {
            return error("Le compte " + account.get().nickname() + " n'est pas banni.");
        }
        accounts.updateBanned(account.get().id(), false);
        return success("Le compte " + account.get().nickname() + " n'est plus banni.");
    }

    private ConsoleReply jail(OnlinePlayer admin, List<String> arguments) {
        if (arguments.size() != 1) {
            return error("Usage : JAIL <personnage>");
        }
        Optional<PlayerCharacter> target = find(arguments.getFirst());
        if (target.isEmpty()) {
            return notFound(arguments.getFirst());
        }
        String name = target.get().name().value();
        if (target.get().accountId().equals(admin.character().accountId())) {
            return error("Tu ne peux pas t'enfermer toi-même.");
        }
        if (!target.get().energy().isAlive()) {
            // En libérant son âme, il partirait au cimetière.
            return error(name + " est mort : rends-lui la vie avant (ENERGY MAX " + name + ").");
        }
        int cell = JAIL_CELLS.get(Math.floorMod(nextJailCell.getAndIncrement(), JAIL_CELLS.size()));
        return send(target.get(), new MapPosition(JAIL_MAP, cell), name + " est en prison.");
    }

    private ConsoleReply unjail(OnlinePlayer admin, List<String> arguments) {
        if (arguments.size() != 1) {
            return error("Usage : UNJAIL <personnage>");
        }
        Optional<PlayerCharacter> target = find(arguments.getFirst());
        if (target.isEmpty()) {
            return notFound(arguments.getFirst());
        }
        String name = target.get().name().value();
        if (target.get().position().mapId() != JAIL_MAP) {
            return error(name + " n'est pas en prison.");
        }
        return send(target.get(), savePoints.of(target.get().id()), name + " est libre.");
    }

    /** En jeu, il y va tout de suite ; sinon, il s'y trouvera en revenant. */
    private ConsoleReply send(PlayerCharacter target, MapPosition place, String done) {
        Optional<OnlinePlayer> online = presence.find(target.id());
        if (online.isEmpty()) {
            characters.updatePosition(target.id(), place);
            return success(done);
        }
        String name = target.name().value();
        if (online.get().fighting()) {
            return error(name + " est en combat.");
        }
        TeleportResult result = teleport.teleport(target.id(), place.mapId(), OptionalInt.of(place.cellId()));
        if (result instanceof TeleportResult.Teleported teleported) {
            online.get().connection().notify(new MapNotification.TeleportedAway(target.id(), teleported.map()));
            return success(done);
        }
        return error("Impossible de déplacer " + name + ".");
    }

    private void disconnect(OnlinePlayer admin, AccountId account, String reason) {
        presence.all().stream().filter(player -> player.character().accountId().equals(account))
                .forEach(player -> player.connection().notify(new ChatNotification.Kicked(
                        admin.character().name().value(), reason.strip())));
        disconnector.disconnect(account);
    }

    /** Sa position à jour s'il est en jeu. */
    private Optional<PlayerCharacter> find(String name) {
        return presence.findByName(name).map(OnlinePlayer::character).or(() -> characters.findByName(name));
    }

    private Optional<Account> accountOf(String characterName) {
        return find(characterName).flatMap(character -> accounts.findById(character.accountId()));
    }

    private static String reason(List<String> arguments) {
        return String.join(" ", arguments.subList(1, arguments.size()));
    }

    private static ConsoleReply notFound(String name) {
        return error("Aucun personnage nommé " + name + ".");
    }
}
