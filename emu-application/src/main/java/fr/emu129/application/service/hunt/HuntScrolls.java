package fr.emu129.application.service.hunt;

import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.domain.item.UseAction;

/** Ce que font les parchemins de recherche. */
public interface HuntScrolls {

    /** Les traques n'existent pas : aucun parchemin ne sert. */
    HuntScrolls NONE = new HuntScrolls() {
        @Override
        public boolean mark(OnlinePlayer user, OnlinePlayer target, UseAction.MarkTarget scroll, Runnable consume) {
            return false;
        }

        @Override
        public boolean locate(OnlinePlayer user, String name, Runnable consume) {
            return false;
        }
    };

    /**
     * Inscrit ce joueur sur des parchemins.
     *
     * @param consume retire le parchemin vierge, appelé seulement s'il sert
     * @return faux si ce joueur ne peut pas être recherché ; l'utilisateur sait pourquoi
     */
    boolean mark(OnlinePlayer user, OnlinePlayer target, UseAction.MarkTarget scroll, Runnable consume);

    /** Indique où est ce joueur ; faux, et l'utilisateur le sait, s'il est introuvable. */
    boolean locate(OnlinePlayer user, String name, Runnable consume);
}
