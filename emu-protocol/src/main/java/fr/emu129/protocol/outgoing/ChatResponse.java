package fr.emu129.protocol.outgoing;

import java.util.List;
import java.util.Objects;

/** Discussion et messages d'information. */
public sealed interface ChatResponse extends ServerMessage {

    /** cC+ : canaux activés, une lettre ou un symbole par canal. */
    record ChannelsEnabled(String channels) implements ChatResponse {
        @Override
        public String encode() {
            return "cC+" + channels;
        }
    }

    /** cC- : canaux coupés. */
    record ChannelsDisabled(String channels) implements ChatResponse {
        @Override
        public String encode() {
            return "cC-" + channels;
        }
    }

    /** cMEf : message privé non remis, le joueur n'est pas connecté. */
    record RecipientOffline(String name) implements ChatResponse {
        @Override
        public String encode() {
            return "cMEf" + name;
        }
    }

    /**
     * BWK : où se trouve un joueur.
     *
     * @param areaId zone, ou -1 si on ne la lui dit pas
     */
    record PlayerLocated(String accountNickname, boolean fighting, String characterName, int areaId)
            implements ChatResponse {
        @Override
        public String encode() {
            return "BWK" + accountNickname + '|' + (fighting ? 2 : 1) + '|' + characterName + '|' + areaId;
        }
    }

    /** BWE : ce joueur n'est pas en jeu. */
    record PlayerNotLocated(String name) implements ChatResponse {
        @Override
        public String encode() {
            return "BWE" + name;
        }
    }

    /** cMK : message reçu. Le canal général s'écrit sans symbole. */
    record ChatMessage(String channel, long speakerId, String speakerName, String text, String attachments)
            implements ChatResponse {

        public ChatMessage {
            Objects.requireNonNull(channel, "channel");
            Objects.requireNonNull(speakerName, "speakerName");
            Objects.requireNonNull(text, "text");
            Objects.requireNonNull(attachments, "attachments");
        }

        @Override
        public String encode() {
            return "cMK" + channel + '|' + speakerId + '|' + speakerName + '|' + text + '|' + attachments;
        }
    }

    /**
     * YdK : résultat d'un lancer de dés.
     *
     * @param channelKey texte du fichier lang qui nomme le canal ; vide pour le canal général
     */
    record DiceRolled(long rollerId, String rollerName, int count, int faces, int total, String channelKey)
            implements ChatResponse {
        @Override
        public String encode() {
            return "YdK|" + rollerId + '|' + rollerName + '|' + count + '|' + faces + '|' + total
                    + (channelKey.isEmpty() ? "" : "|" + channelKey);
        }
    }

    /** YdE : lancer de dés refusé, avec le texte du fichier lang et sa limite. */
    record DiceRefused(String textKey, int limit) implements ChatResponse {
        @Override
        public String encode() {
            return "YdE|" + textKey + '|' + limit;
        }
    }

    /** Im : message d'information du fichier lang (ex. 189 = bienvenue), avec ses paramètres. */
    record InfoMessage(String id, String parameters) implements ChatResponse {
        @Override
        public String encode() {
            return "Im" + id + (parameters.isEmpty() ? "" : ";" + parameters);
        }
    }

    /** M1 numéro|paramètres|fenêtre : message du serveur dans une fenêtre (12 propose de libérer son âme). */
    record ServerDialog(int messageId, String parameters) implements ChatResponse {
        @Override
        public String encode() {
            return "M1" + messageId + '|' + parameters + '|';
        }
    }

    /** M0 numéro|paramètres : message que le client affiche quand le serveur ferme la connexion. */
    record ClosingMessage(int messageId, List<String> parameters) implements ChatResponse {

        public ClosingMessage {
            // « ; » et « | » séparent les paramètres : le client couperait le texte.
            parameters = parameters.stream().map(text -> text.replace(';', ',').replace('|', '/')).toList();
        }

        @Override
        public String encode() {
            return "M0" + messageId + '|' + String.join(";", parameters);
        }
    }

    /** cs : message du serveur affiché en couleur (RGB hexadécimal, sans #). */
    record ServerNotice(String text, String color) implements ChatResponse {
        @Override
        public String encode() {
            return "cs<font color='#" + color + "'>" + text + "</font>";
        }
    }

    /**
     * BAT : ligne de la console des maîtres du jeu. Type 0 information, 1 erreur, 2 réussite.
     * Le client ajoute la ligne telle quelle au HTML de la console : &lt;, &gt; et &amp; sont échappés. Sans cela, les
     * usages comme « ITEMSET &lt;numéro|nom&gt; » disparaissaient, et sous Ruffle la console ne montrait plus rien
     * (son analyseur HTML s'arrête à la première balise qu'il ne comprend pas).
     */
    record ConsoleMessage(int type, String text) implements ChatResponse {

        public ConsoleMessage {
            Objects.requireNonNull(text, "text");
        }

        @Override
        public String encode() {
            return "BAT" + type + escapeHtml(text);
        }

        private static String escapeHtml(String text) {
            return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        }
    }
}
