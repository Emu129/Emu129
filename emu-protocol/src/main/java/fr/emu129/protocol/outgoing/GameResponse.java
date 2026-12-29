package fr.emu129.protocol.outgoing;

import java.util.List;

/** Réponses du serveur de jeu. */
public sealed interface GameResponse extends ServerMessage {

    /** HG : accueil du serveur de jeu. */
    record Hello() implements GameResponse {
        @Override
        public String encode() {
            return "HG";
        }
    }

    /** ATK0 : ticket accepté, sans chiffrement des échanges. */
    record TicketAccepted() implements GameResponse {
        @Override
        public String encode() {
            return "ATK0";
        }
    }

    /** ATE : ticket refusé. */
    record TicketRejected() implements GameResponse {
        @Override
        public String encode() {
            return "ATE";
        }
    }

    /** AV : région du compte. */
    record Region(int regionId) implements GameResponse {
        @Override
        public String encode() {
            return "AV" + regionId;
        }
    }

    /** Af : position dans la file d'attente. */
    record QueuePosition(int position) implements GameResponse {
        @Override
        public String encode() {
            return "Af" + position + "|1|0|1|1";
        }
    }

    /** Av : temps restant de l'abonnement VIP en millisecondes, -1 sans limite, 0 sans abonnement. */
    record VipMembership(long remainingMillis) implements GameResponse {
        @Override
        public String encode() {
            return "Av" + remainingMillis;
        }
    }

    /**
     * ALK : abonnement|nombre|id;nom;niveau;apparence;c1;c2;c3;équipement;marchand;serveur;morts;niveauMax;
     * L'équipement est arme,coiffe,cape,familier,bouclier (modèles en hexadécimal).
     */
    record CharacterList(long subscriptionMillis, int serverId, List<CharacterSummary> characters)
            implements GameResponse {
        public CharacterList {
            characters = List.copyOf(characters);
        }

        @Override
        public String encode() {
            StringBuilder message = new StringBuilder("ALK").append(subscriptionMillis).append('|').append(characters.size());
            for (CharacterSummary character : characters) {
                message.append('|').append(character.id())
                        .append(';').append(character.name())
                        .append(';').append(character.level())
                        .append(';').append(character.skin())
                        .append(';').append(character.colors(";"))
                        .append(';').append(character.accessories().encode())
                        .append(';').append(character.merchant() ? 1 : 0)
                        .append(';').append(serverId)
                        .append(";;;");
            }
            return message.toString();
        }
    }

    /** APK : nom aléatoire proposé. */
    record RandomName(String name) implements GameResponse {
        @Override
        public String encode() {
            return "APK" + name;
        }
    }

    /** AAK : personnage créé. */
    record CharacterCreated() implements GameResponse {
        @Override
        public String encode() {
            return "AAK";
        }
    }

    /** AAE : création refusée. */
    record CharacterCreationFailed(Reason reason) implements GameResponse {

        public enum Reason {
            /** Nom pris ou invalide : le client affiche « nom déjà utilisé ». */
            NAME_REJECTED("a"),
            ACCOUNT_FULL("f"),
            OTHER("F");

            private final String code;

            Reason(String code) {
                this.code = code;
            }
        }

        @Override
        public String encode() {
            return "AAE" + reason.code;
        }
    }

    /** ADE : suppression refusée. */
    record CharacterDeletionFailed() implements GameResponse {
        @Override
        public String encode() {
            return "ADE";
        }
    }

    /** ASK|id|nom|niveau|classe|genre|apparence|c1|c2|c3|objets, chaque objet suivi d'un « ; ». */
    record CharacterSelected(CharacterSummary character, List<ItemView> items) implements GameResponse {

        public CharacterSelected {
            items = List.copyOf(items);
        }

        @Override
        public String encode() {
            return "ASK|" + character.id() + '|' + character.name() + '|' + character.level()
                    + '|' + character.breedId() + '|' + character.genderId() + '|' + character.skin()
                    + '|' + character.colors("|") + '|' + ItemView.encodeAll(items);
        }
    }

    /** ASE : sélection refusée. */
    record CharacterSelectionFailed() implements GameResponse {
        @Override
        public String encode() {
            return "ASE";
        }
    }

    /** pong / qpong. */
    record Pong(boolean quick) implements GameResponse {
        @Override
        public String encode() {
            return quick ? "qpong" : "pong";
        }
    }
}
