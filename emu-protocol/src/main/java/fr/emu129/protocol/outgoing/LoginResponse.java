package fr.emu129.protocol.outgoing;

import java.util.List;
import java.util.stream.Collectors;

import fr.emu129.protocol.codec.AddressCipher;

/** Réponses du serveur de connexion. */
public sealed interface LoginResponse extends ServerMessage {

    /** HC : clé de connexion. */
    record ConnectionKey(String key) implements LoginResponse {
        @Override
        public String encode() {
            return "HC" + key;
        }
    }

    /** AlEv : version du client refusée. */
    record VersionRequired(String version) implements LoginResponse {
        @Override
        public String encode() {
            return "AlEv" + version;
        }
    }

    /** AlEf : identifiants incorrects. */
    record InvalidCredentials() implements LoginResponse {
        @Override
        public String encode() {
            return "AlEf";
        }
    }

    /** AlEb : compte banni. */
    record AccountBanned() implements LoginResponse {
        @Override
        public String encode() {
            return "AlEb";
        }
    }

    /**
     * AlEd : le compte était déjà connecté ailleurs, cette autre connexion vient d'être fermée. Le client affiche
     * « Tu viens de déconnecter un personnage utilisant déjà ce compte. » et revient à l'écran de connexion.
     */
    record PreviousConnectionClosed() implements LoginResponse {
        @Override
        public String encode() {
            return "AlEd";
        }
    }

    /** Ad : pseudo affiché. */
    record Nickname(String nickname) implements LoginResponse {
        @Override
        public String encode() {
            return "Ad" + nickname;
        }
    }

    /** Ac : communauté du compte (0 = francophone). */
    record Community(int communityId) implements LoginResponse {
        @Override
        public String encode() {
            return "Ac" + communityId;
        }
    }

    /** AH : serveurs disponibles. */
    record ServerList(List<ServerStatus> servers) implements LoginResponse {
        public ServerList {
            servers = List.copyOf(servers);
        }

        @Override
        public String encode() {
            return "AH" + servers.stream().map(ServerStatus::encode).collect(Collectors.joining("|"));
        }
    }

    /** AlK : droits d'administration (console). */
    record AdminRights(boolean granted) implements LoginResponse {
        @Override
        public String encode() {
            return "AlK" + (granted ? 1 : 0);
        }
    }

    /** AQ : question secrète, espaces remplacés par +. */
    record SecretQuestion(String question) implements LoginResponse {
        @Override
        public String encode() {
            return "AQ" + question.replace(' ', '+');
        }
    }

    /** Af : position dans la file d'attente. */
    record QueuePosition(int position, int subscribers, int nonSubscribers, boolean subscriber, int queueId)
            implements LoginResponse {
        @Override
        public String encode() {
            return "Af" + position + "|" + subscribers + "|" + nonSubscribers + "|" + (subscriber ? 1 : 0) + "|" + queueId;
        }
    }

    /** Av : temps restant de l'abonnement VIP en millisecondes, -1 sans limite, 0 sans abonnement. */
    record VipMembership(long remainingMillis) implements LoginResponse {
        @Override
        public String encode() {
            return "Av" + remainingMillis;
        }
    }

    /** AxK : durée d'abonnement puis, par serveur, le nombre de personnages. */
    record ServerCharacterCounts(long subscriptionMillis, List<CharacterCount> servers) implements LoginResponse {
        public ServerCharacterCounts {
            servers = List.copyOf(servers);
        }

        @Override
        public String encode() {
            return "AxK" + subscriptionMillis + servers.stream().filter(server -> server.characters() > 0)
                    .map(server -> "|" + server.serverId() + "," + server.characters()).collect(Collectors.joining());
        }
    }

    /** Nombre de personnages du compte sur un serveur. */
    record CharacterCount(int serverId, int characters) {
    }

    /** AXK : adresse chiffrée du serveur de jeu puis ticket. */
    record EncryptedGameServerAddress(String ip, int port, String ticket) implements LoginResponse {
        @Override
        public String encode() {
            return "AXK" + AddressCipher.encryptIp(ip)
                    + AddressCipher.encryptPort(port) + ticket;
        }
    }

    /** AXEd : le serveur choisi n'est pas disponible. */
    record GameServerDown() implements LoginResponse {
        @Override
        public String encode() {
            return "AXEd";
        }
    }

    /** AYK : adresse en clair du serveur de jeu puis ticket. */
    record PlainGameServerAddress(String ip, int port, String ticket) implements LoginResponse {
        @Override
        public String encode() {
            return "AYK" + ip + ":" + port + ";" + ticket;
        }
    }
}
