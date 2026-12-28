package fr.emu129.application.service.world;

import java.util.List;
import java.util.Objects;
import java.util.function.UnaryOperator;

import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.MapNotification;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.item.UseAction;
import fr.emu129.domain.world.Appearance;

/**
 * Les transformations que subissent les joueurs : malédiction, potion, camouflage. Elles tombent au premier combat, les
 * camouflages au premier pas, et toutes à la déconnexion.
 */
public final class Disguises {

    private final PresenceRegistry presence;

    public Disguises(PresenceRegistry presence) {
        this.presence = Objects.requireNonNull(presence, "presence");
    }

    /** @param gfxId dessin que prend le joueur ; 0 pour lui rendre le sien */
    public void change(CharacterId characterId, int gfxId) {
        presence.find(characterId).ifPresent(player -> change(player,
                gfxId == 0 ? appearance -> Appearance.NORMAL : appearance -> appearance.morphedInto(gfxId,
                        Appearance.End.FIGHT)));
    }

    /** Cache le joueur, ou le fait passer pour un objet. */
    public void camouflage(CharacterId characterId, UseAction.Camouflage camouflage) {
        presence.find(characterId).ifPresent(player -> change(player,
                appearance -> appearance.morphedInto(camouflage.gfxId(), camouflage.end())));
    }

    /** Ceux que le camouflage cache sur cette carte. */
    public List<OnlinePlayer> camouflagedOn(int mapId) {
        return presence.playersOn(mapId).stream().filter(player -> player.appearance().camouflaged()).toList();
    }

    public void revealAllOn(int mapId) {
        camouflagedOn(mapId).forEach(player -> change(player, Appearance::revealed));
    }

    /** Il va bouger : ce qui ne tenait qu'à son immobilité tombe. */
    public void step(CharacterId characterId) {
        presence.find(characterId).filter(player -> player.appearance().end() == Appearance.End.STEP)
                .ifPresent(player -> change(player, Appearance::afterStep));
    }

    /** Change l'allure du joueur sous les yeux de ceux qui sont sur sa carte. */
    public void change(OnlinePlayer player, UnaryOperator<Appearance> change) {
        OnlinePlayer changed = player.appearing(change.apply(player.appearance()));
        presence.place(changed);
        if (!changed.fighting()) {
            GameNotification notification = new MapNotification.AppearanceChanged(changed.toActor());
            GameNotification ownView = new MapNotification.AppearanceChanged(changed.seenByHimself());
            presence.playersOn(changed.mapId()).forEach(witness -> witness.connection().notify(
                    witness.character().id().equals(changed.character().id()) ? ownView : notification));
        }
    }
}
