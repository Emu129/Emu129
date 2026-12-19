package fr.emu129.application.port.in.exchange;

import java.util.Objects;

/** Se mettre au travail à un atelier (scier, faire du pain, forger une épée…). */
public sealed interface WorkshopOpening {

    /** La fenêtre de fabrication s'ouvre, avec autant de cases que son niveau de métier le permet. */
    record Opened(int skillId, int slots) implements WorkshopOpening {
    }

    record Refused(Reason reason) implements WorkshopOpening {
        public Refused {
            Objects.requireNonNull(reason, "reason");
        }
    }

    enum Reason {
        /** Ce n'est pas une compétence d'atelier, ou le serveur ne sait pas encore s'en servir. */
        NOT_A_WORKSHOP,
        /** Il n'exerce pas le métier de l'atelier. */
        JOB_REQUIRED,
        /** Il exerce le métier mais n'en porte pas l'outil. */
        TOOL_REQUIRED,
        /** Il commerce déjà, ou n'est pas en jeu. */
        BUSY
    }
}
