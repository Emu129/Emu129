package fr.emu129.protocol.outgoing;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/** Travail à deux dans un atelier : l'artisan (type 12) et son client (type 13). */
public sealed interface JointCraftResponse extends ServerMessage {

    /** Type d'échange du client Dofus : ce que le joueur est dans l'atelier. */
    enum Role {
        CRAFTER(12),
        CLIENT(13);

        private final int exchangeType;

        Role(int exchangeType) {
            this.exchangeType = exchangeType;
        }
    }

    /** EW+ ou EW- : mode public du joueur. */
    record PublicMode(boolean enabled) implements JointCraftResponse {
        @Override
        public String encode() {
            return enabled ? "EW+" : "EW-";
        }
    }

    /** EW+joueur|compétence;… : ce que propose un artisan de la carte ; EW-joueur : plus rien. */
    record CrafterSkills(long crafterId, List<Integer> skillIds) implements JointCraftResponse {
        public CrafterSkills {
            skillIds = List.copyOf(skillIds);
        }

        @Override
        public String encode() {
            return skillIds.isEmpty() ? "EW-" + crafterId
                    : "EW+" + crafterId + '|' + skillIds.stream().map(String::valueOf).collect(Collectors.joining(";"));
        }
    }

    /** ERK demandeur|demandé|rôle de celui qui reçoit le message. */
    record Requested(long initiatorId, long targetId, Role role) implements JointCraftResponse {
        public Requested {
            Objects.requireNonNull(role, "role");
        }

        @Override
        public String encode() {
            return "ERK" + initiatorId + '|' + targetId + '|' + role.exchangeType;
        }
    }

    /** ECK rôle|cases;compétence : l'atelier partagé s'ouvre. */
    record Opened(Role role, int slots, int skillId) implements JointCraftResponse {
        public Opened {
            Objects.requireNonNull(role, "role");
        }

        @Override
        public String encode() {
            return "ECK" + role.exchangeType + '|' + slots + ';' + skillId;
        }
    }

    /**
     * Ep barre;O+objet|quantité, suivi de |modèle|effets pour l'artisan qui le découvre, ou Ep barre;O-objet ; barre 1 :
     * toujours dû, 2 : dû en cas de réussite.
     */
    record PaymentItem(int bar, boolean own, ItemView item, int quantity) implements JointCraftResponse {
        public PaymentItem {
            Objects.requireNonNull(item, "item");
        }

        @Override
        public String encode() {
            if (quantity <= 0) {
                return "Ep" + bar + ";O-" + item.id();
            }
            return "Ep" + bar + ";O+" + item.id() + '|' + quantity
                    + (own ? "" : "|" + item.templateId() + '|' + ItemView.encodeEffects(item.effects()));
        }
    }

    /** Ep barre;G montant. */
    record PaymentKamas(int bar, long kamas) implements JointCraftResponse {
        @Override
        public String encode() {
            return "Ep" + bar + ";G" + kamas;
        }
    }

    /** ErKO+objet|1|modèle|effets : l'objet obtenu, que le client range dans son sac. */
    record Result(ItemView item) implements JointCraftResponse {
        public Result {
            Objects.requireNonNull(item, "item");
        }

        @Override
        public String encode() {
            return "ErKO+" + item.id() + "|1|" + item.templateId() + '|' + ItemView.encodeEffects(item.effects());
        }
    }

    /** EcK;modèle;T client;effets pour l'artisan, EcK;modèle;B artisan;effets pour le client. */
    record Succeeded(ItemView item, String partner, Role role) implements JointCraftResponse {
        public Succeeded {
            Objects.requireNonNull(item, "item");
            Objects.requireNonNull(partner, "partner");
            Objects.requireNonNull(role, "role");
        }

        @Override
        public String encode() {
            return "EcK;" + item.templateId() + ';' + (role == Role.CRAFTER ? 'T' : 'B') + partner + ';'
                    + ItemView.encodeEffects(item.effects());
        }
    }
}
