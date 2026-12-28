package fr.emu129.protocol.outgoing;

import java.util.List;

/** Les dialogues avec les habitants et les listes de zaaps et de zaapis. */
public sealed interface DialogResponse extends ServerMessage {

    /** DCK : le dialogue avec ce PNJ s'ouvre. */
    record DialogOpened(int npcActorId) implements DialogResponse {
        @Override
        public String encode() {
            return "DCK" + npcActorId;
        }
    }

    /** DQ question;paramètres|réponse;réponse : le texte vient du fichier lang « dialog ». Sans réponse, pas de « | ». */
    record DialogQuestion(int questionId, List<String> parameters, List<Integer> answers) implements DialogResponse {

        public DialogQuestion {
            parameters = List.copyOf(parameters);
            answers = List.copyOf(answers);
        }

        @Override
        public String encode() {
            StringBuilder message = new StringBuilder("DQ").append(questionId);
            if (!parameters.isEmpty()) {
                message.append(';').append(String.join(",", parameters));
            }
            for (int i = 0; i < answers.size(); i++) {
                message.append(i == 0 ? '|' : ';').append(answers.get(i));
            }
            return message.toString();
        }
    }

    /** DV : le dialogue se ferme. */
    record DialogClosed() implements DialogResponse {
        @Override
        public String encode() {
            return "DV";
        }
    }

    /** DCE : pas de dialogue possible. */
    record DialogRefused() implements DialogResponse {
        @Override
        public String encode() {
            return "DCE";
        }
    }

    /** WC carte de sauvegarde|carte;coût|… : la liste des zaaps s'ouvre. */
    record ZaapList(int savedMapId, List<ZaapDestination> destinations) implements DialogResponse {

        public ZaapList {
            destinations = List.copyOf(destinations);
        }

        @Override
        public String encode() {
            StringBuilder message = new StringBuilder("WC").append(savedMapId);
            destinations.forEach(destination -> message.append('|').append(destination.mapId()).append(';')
                    .append(destination.cost()));
            return message.toString();
        }

        public record ZaapDestination(int mapId, int cost) {
        }
    }

    /** WV : la liste des zaaps se ferme. */
    record ZaapClosed() implements DialogResponse {
        @Override
        public String encode() {
            return "WV";
        }
    }

    /** WS carte : le personnage est désormais sauvegardé au zaap de cette carte. */
    record ZaapSaved(int mapId) implements DialogResponse {
        @Override
        public String encode() {
            return "WS" + mapId;
        }
    }

    /** WUE : voyage impossible. */
    record ZaapRefused() implements DialogResponse {
        @Override
        public String encode() {
            return "WUE";
        }
    }

    /** Wc carte actuelle|carte;coût|… : la liste des zaapis de la cité s'ouvre. */
    record ZaapiList(int currentMapId, List<Integer> destinationMapIds, int cost) implements DialogResponse {

        public ZaapiList {
            destinationMapIds = List.copyOf(destinationMapIds);
        }

        @Override
        public String encode() {
            StringBuilder list = new StringBuilder("Wc").append(currentMapId);
            destinationMapIds.forEach(mapId -> list.append('|').append(mapId).append(';').append(cost));
            return list.toString();
        }
    }

    /** Wv : la liste des zaapis se ferme. */
    record ZaapiClosed() implements DialogResponse {
        @Override
        public String encode() {
            return "Wv";
        }
    }

    /** WuE : trajet impossible. */
    record ZaapiRefused() implements DialogResponse {
        @Override
        public String encode() {
            return "WuE";
        }
    }
}
