package fr.emu129.application.service.world;

import java.util.Objects;
import java.util.function.UnaryOperator;

import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.world.Appearance;

/** Les transformations que subissent les joueurs : malédiction, potion, enveloppe de fantôme. Elles tombent à la déconnexion. */
public final class Disguises {

    private final PresenceRegistry presence;

    public Disguises(PresenceRegistry presence) {
        this.presence = Objects.requireNonNull(presence, "presence");
    }

    /** @param gfxId dessin que prend le joueur ; 0 pour lui rendre le sien */
    public void change(CharacterId characterId, int gfxId) {
        presence.find(characterId).ifPresent(player -> change(player,
                gfxId == 0 ? appearance -> Appearance.NORMAL : appearance -> appearance.morphedInto(gfxId)));
    }

    /** Change l'allure du joueur sous les yeux de ceux qui sont sur sa carte. */
    public void change(OnlinePlayer player, UnaryOperator<Appearance> change) {
        OnlinePlayer changed = player.appearing(change.apply(player.appearance()));
        presence.place(changed);
        if (!changed.fighting()) {
            GameNotification notification = new GameNotification.AppearanceChanged(changed.toActor());
            presence.playersOn(changed.mapId()).forEach(witness -> witness.connection().notify(notification));
        }
    }
}
