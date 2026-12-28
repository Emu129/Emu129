package fr.emu129.application.port.out;

import java.util.Objects;
import java.util.Optional;

import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Title;
import fr.emu129.domain.guild.GuildIdentity;
import fr.emu129.domain.item.Accessories;
import fr.emu129.domain.mount.MountLook;
import fr.emu129.domain.world.Appearance;
import fr.emu129.domain.world.MapActor;
import fr.emu129.domain.world.MovementPath;
import fr.emu129.domain.world.Orientation;

/**
 * Un personnage en jeu, avec le lien vers son client.
 *
 * @param movement    déplacement annoncé mais pas encore terminé (le client anime, puis confirme par GKK)
 * @param gameMaster  compte maître du jeu : canal administrateur et console
 * @param accessories objets portés visibles des autres joueurs
 * @param fighting    en combat : il a quitté la carte aux yeux des autres joueurs, qui ne le voient plus
 * @param mount       dragodinde qu'il chevauche, vue par tous ; vide s'il est à pied
 * @param appearance  allure donnée par un maître du jeu (MORPH, SIZE), jusqu'à la déconnexion
 * @param title       titre qu'il porte, vu par tous sur la carte ; vide s'il n'en porte pas
 * @param guild       sa guilde, dont tous voient le nom et le blason ; vide s'il n'en a pas
 */
public record OnlinePlayer(PlayerCharacter character, Orientation orientation, PlayerConnection connection,
                           Optional<MovementPath> movement, boolean gameMaster, Accessories accessories,
                           boolean fighting, Optional<MountLook> mount, Appearance appearance, Optional<Title> title,
                           Optional<GuildIdentity> guild) {

    public OnlinePlayer {
        Objects.requireNonNull(character, "character");
        Objects.requireNonNull(orientation, "orientation");
        Objects.requireNonNull(connection, "connection");
        Objects.requireNonNull(movement, "movement");
        Objects.requireNonNull(accessories, "accessories");
        Objects.requireNonNull(mount, "mount");
        Objects.requireNonNull(appearance, "appearance");
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(guild, "guild");
    }

    /** Sans guilde. */
    public OnlinePlayer(PlayerCharacter character, Orientation orientation, PlayerConnection connection,
                        Optional<MovementPath> movement, boolean gameMaster, Accessories accessories,
                        boolean fighting, Optional<MountLook> mount, Appearance appearance, Optional<Title> title) {
        this(character, orientation, connection, movement, gameMaster, accessories, fighting, mount, appearance,
                title, Optional.empty());
    }

    /** Sans titre. */
    public OnlinePlayer(PlayerCharacter character, Orientation orientation, PlayerConnection connection,
                        Optional<MovementPath> movement, boolean gameMaster, Accessories accessories,
                        boolean fighting, Optional<MountLook> mount, Appearance appearance) {
        this(character, orientation, connection, movement, gameMaster, accessories, fighting, mount, appearance,
                Optional.empty());
    }

    public OnlinePlayer(PlayerCharacter character, Orientation orientation, PlayerConnection connection,
                        Optional<MovementPath> movement, boolean gameMaster, Accessories accessories,
                        boolean fighting, Optional<MountLook> mount) {
        this(character, orientation, connection, movement, gameMaster, accessories, fighting, mount,
                Appearance.NORMAL);
    }

    public OnlinePlayer(PlayerCharacter character, Orientation orientation, PlayerConnection connection,
                        Optional<MovementPath> movement, boolean gameMaster, Accessories accessories,
                        boolean fighting) {
        this(character, orientation, connection, movement, gameMaster, accessories, fighting, Optional.empty());
    }

    public OnlinePlayer(PlayerCharacter character, Orientation orientation, PlayerConnection connection) {
        this(character, orientation, connection, Optional.empty(), false, Accessories.NONE, false);
    }

    public OnlinePlayer(PlayerCharacter character, Orientation orientation, PlayerConnection connection,
                        Optional<MovementPath> movement, boolean gameMaster, Accessories accessories) {
        this(character, orientation, connection, movement, gameMaster, accessories, false);
    }

    public OnlinePlayer(PlayerCharacter character, Orientation orientation, PlayerConnection connection,
                        boolean gameMaster) {
        this(character, orientation, connection, Optional.empty(), gameMaster, Accessories.NONE, false);
    }

    public int mapId() {
        return character.position().mapId();
    }

    public int cellId() {
        return character.position().cellId();
    }

    public MapActor toActor() {
        return new MapActor(character, orientation, accessories, mount, appearance, title, guild);
    }

    /** Caché aux yeux des autres, il se voit encore. */
    public MapActor seenByHimself() {
        return appearance.hidden() ? appearing(appearance.revealed()).toActor() : toActor();
    }

    public OnlinePlayer moving(MovementPath path) {
        return new OnlinePlayer(character, orientation, connection, Optional.of(path), gameMaster, accessories,
                fighting, mount, appearance, title, guild);
    }

    /** Position finale, déplacement terminé. */
    public OnlinePlayer standingAt(MapPosition position, Orientation newOrientation) {
        return new OnlinePlayer(character.movedTo(position), newOrientation, connection, Optional.empty(), gameMaster,
                accessories, fighting, mount, appearance, title, guild);
    }

    public OnlinePlayer withCharacter(PlayerCharacter updated) {
        return new OnlinePlayer(updated, orientation, connection, movement, gameMaster, accessories, fighting, mount,
                appearance, title, guild);
    }

    public OnlinePlayer wearing(Accessories worn) {
        return new OnlinePlayer(character, orientation, connection, movement, gameMaster, worn, fighting, mount,
                appearance, title, guild);
    }

    /** Prend part à un combat : sa transformation ne résiste pas au premier choc. */
    public OnlinePlayer enteringFight() {
        return inFight(true).appearing(appearance.afterFight());
    }

    /** Entre en combat (ou en sort) ; un déplacement hors combat en cours est abandonné. */
    public OnlinePlayer inFight(boolean inFight) {
        return new OnlinePlayer(character, orientation, connection, Optional.empty(), gameMaster, accessories,
                inFight, mount, appearance, title, guild);
    }

    /** Monte sur une dragodinde (vue comme ceci), ou en descend. */
    public OnlinePlayer riding(Optional<MountLook> mountLook) {
        return new OnlinePlayer(character, orientation, connection, movement, gameMaster, accessories, fighting,
                mountLook, appearance, title, guild);
    }

    /** Change d'allure (MORPH, SIZE). */
    public OnlinePlayer appearing(Appearance changed) {
        return new OnlinePlayer(character, orientation, connection, movement, gameMaster, accessories, fighting,
                mount, changed, title, guild);
    }

    /** Porte un autre titre, ou plus aucun. */
    public OnlinePlayer titled(Optional<Title> worn) {
        return new OnlinePlayer(character, orientation, connection, movement, gameMaster, accessories, fighting,
                mount, appearance, worn, guild);
    }

    /** Entre dans une guilde, ou n'en a plus. */
    public OnlinePlayer inGuild(Optional<GuildIdentity> joined) {
        return new OnlinePlayer(character, orientation, connection, movement, gameMaster, accessories, fighting,
                mount, appearance, title, joined);
    }
}
