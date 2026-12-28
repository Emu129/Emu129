package fr.emu129.protocol.outgoing;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import fr.emu129.protocol.codec.PathCodec;

/** La carte : entrée en jeu, acteurs, déplacements, objets interactifs et boussole. */
public sealed interface MapResponse extends ServerMessage {

    /** GCK|1|nom : contexte de jeu créé (1 = hors combat). */
    record GameContextCreated(String characterName) implements MapResponse {
        @Override
        public String encode() {
            return "GCK|1|" + characterName;
        }
    }

    /** TB : cinématique d'introduction, puis fenêtre de bienvenue ; pour un nouveau personnage. */
    record Introduction() implements MapResponse {
        @Override
        public String encode() {
            return "TB";
        }
    }

    /**
     * GDM|id|version|clé : le client charge data/maps/&lt;id&gt;_&lt;version&gt;X.swf avec cette clé. Il en lit les
     * octets, puis leur applique unescape, qui change un « + » en espace : la carte s'afficherait avec un décor
     * mélangé. Le « + » part donc sous la forme %2B.
     */
    record MapData(int mapId, String version, String key) implements MapResponse {
        private static final Pattern BYTE = Pattern.compile("..");
        private static final String PLUS = "2b";
        private static final String ESCAPED_PLUS = "253242";

        @Override
        public String encode() {
            return "GDM|" + mapId + '|' + version + '|' + BYTE.matcher(key).replaceAll(found ->
                    found.group().equalsIgnoreCase(PLUS) ? ESCAPED_PLUS : found.group());
        }
    }

    /** GDK : fin de la description de la carte. */
    record MapLoaded() implements MapResponse {
        @Override
        public String encode() {
            return "GDK";
        }
    }

    /** GM|+... : joueurs, PNJ ou groupes de monstres ajoutés sur la carte, une entrée « + » chacun. */
    /** GM|~ : un acteur déjà sur la carte est redessiné (nouvelle allure). */
    record ActorRefreshed(ActorView actor) implements MapResponse {

        public ActorRefreshed {
            Objects.requireNonNull(actor, "actor");
        }

        @Override
        public String encode() {
            StringBuilder message = new StringBuilder("GM|~");
            actor.appendTo(message);
            return message.toString();
        }
    }

    /**
     * GM|-&lt;id&gt;|+&lt;personnage&gt; : retire un personnage et l'ajoute de nouveau. Le client ne relit son titre
     * qu'à sa création.
     */
    record ActorReplaced(PlayerView actor) implements MapResponse {

        public ActorReplaced {
            Objects.requireNonNull(actor, "actor");
        }

        @Override
        public String encode() {
            StringBuilder message = new StringBuilder("GM|-").append(actor.id()).append("|+");
            actor.appendTo(message);
            return message.toString();
        }
    }

    record ActorsAdded(List<ActorView> actors) implements MapResponse {

        public ActorsAdded {
            actors = List.copyOf(actors);
        }

        @Override
        public String encode() {
            StringBuilder message = new StringBuilder("GM");
            for (ActorView actor : actors) {
                message.append("|+");
                actor.appendTo(message);
            }
            return message.toString();
        }
    }

    /** GM|-id : personnage retiré de la carte. */
    record ActorRemoved(long actorId) implements MapResponse {
        @Override
        public String encode() {
            return "GM|-" + actorId;
        }
    }

    /** GA&lt;action&gt;;1;&lt;id&gt;;a&lt;départ&gt;&lt;trajet&gt; : un personnage se déplace. */
    record MovementStarted(int actionId, long actorId, int startCell, List<PathCodec.Segment> path)
            implements MapResponse {

        public MovementStarted {
            path = List.copyOf(path);
        }

        @Override
        public String encode() {
            return "GA" + actionId + ";1;" + actorId + ";a" + PathCodec.encodeCell(startCell) + PathCodec.encode(path);
        }
    }

    /** GA;0 : action refusée, le client reste sur place. */
    record ActionRefused() implements MapResponse {
        @Override
        public String encode() {
            return "GA;0";
        }
    }

    /** GA;2;id; : le personnage quitte la carte (écran de transition). */
    record MapChangeStarted(long actorId, OptionalInt cinematicId) implements MapResponse {

        public MapChangeStarted(long actorId) {
            this(actorId, OptionalInt.empty());
        }

        @Override
        public String encode() {
            return "GA;2;" + actorId + ';' + (cinematicId.isPresent() ? cinematicId.getAsInt() : "");
        }
    }

    /** BN : accusé de réception sans contenu. */
    record Acknowledged() implements MapResponse {
        @Override
        public String encode() {
            return "BN";
        }
    }

    /**
     * BD : date du calendrier du jeu. L'année du jeu est l'année réelle moins 1370, le mois commence à 0.
     */
    record ServerDate(LocalDate date) implements MapResponse {

        private static final int GAME_YEAR_OFFSET = 1370;

        public ServerDate {
            Objects.requireNonNull(date, "date");
        }

        @Override
        public String encode() {
            return "BD" + (date.getYear() - GAME_YEAR_OFFSET) + '|' + (date.getMonthValue() - 1) + '|'
                    + date.getDayOfMonth();
        }
    }

    /** BT : heure du serveur, en millisecondes depuis 1970 décalées du fuseau local (le client l'affiche telle quelle). */
    record ServerTime(long localMillis) implements MapResponse {
        @Override
        public String encode() {
            return "BT" + localMillis;
        }
    }

    /** eD acteur|direction : le personnage se tourne. */
    record DirectionChanged(long actorId, int direction) implements MapResponse {
        @Override
        public String encode() {
            return "eD" + actorId + "|" + direction;
        }
    }

    /** GDO+cellule;modèle;0|… : des objets posés au sol. */
    record GroundItemsShown(List<GroundItemView> items) implements MapResponse {

        public GroundItemsShown {
            items = List.copyOf(items);
        }

        public record GroundItemView(int cellId, int templateId) {
        }

        @Override
        public String encode() {
            return "GDO+" + items.stream().map(item -> item.cellId() + ";" + item.templateId() + ";0")
                    .collect(Collectors.joining("|"));
        }
    }

    /** GDO-cellule : l'objet n'est plus au sol. */
    record GroundItemGone(int cellId) implements MapResponse {
        @Override
        public String encode() {
            return "GDO-" + cellId;
        }
    }

    /** Oa id|arme,coiffe,cape,familier,bouclier : les objets visibles d'un personnage changent. */
    record AccessoriesChanged(long actorId, ItemView.Accessories accessories) implements MapResponse {
        public AccessoriesChanged {
            Objects.requireNonNull(accessories, "accessories");
        }

        @Override
        public String encode() {
            return "Oa" + actorId + '|' + accessories.encode();
        }
    }

    /** dCK document_version : ouvre le fichier data/docs du client qui porte ce nom. */
    record DocumentOpened(int documentId, String version) implements MapResponse {
        @Override
        public String encode() {
            return "dCK" + documentId + '_' + version;
        }
    }

    /** dV : ferme le document. */
    record DocumentClosed() implements MapResponse {
        @Override
        public String encode() {
            return "dV";
        }
    }

    /** TC scénario|version : le client joue ce scénario (« data/tutorials/scénario_version.swf »), puis répond TV. */
    record ScenarioStarted(int scenarioId) implements MapResponse {

        /** Version des scénarios livrés avec le client 1.29.1. */
        private static final String VERSION = "7001010000";

        @Override
        public String encode() {
            return "TC" + scenarioId + '|' + VERSION;
        }
    }

    /** TT astuce : une bulle s'affiche, si le joueur ne l'a jamais vue et n'a pas coupé les astuces. */
    record TipShown(Tip tip) implements MapResponse {
        @Override
        public String encode() {
            return "TT" + tip.id();
        }
    }

    /** IC x|y : la boussole montre cette carte ; IC| : elle ne montre plus rien. */
    record CompassPointed(Optional<MapPoint> target) implements MapResponse {
        @Override
        public String encode() {
            return target.map(point -> "IC" + point.x() + '|' + point.y()).orElse("IC|");
        }
    }

    /** Coordonnées d'une carte du monde. */
    record MapPoint(int x, int y) {
    }

    /**
     * GA&lt;action&gt;;501;&lt;id&gt;;&lt;cellule&gt;,&lt;durée&gt;[,&lt;animation&gt;] : un personnage se sert
     * d'un objet du décor ; il se tourne vers l'objet et s'anime pendant la durée (en millisecondes). Sans
     * animation, le client joue celle de l'outil que porte le personnage (récoltes).
     */
    record InteractiveObjectUsed(int actionId, long actorId, int cellId, int durationMillis, OptionalInt animation)
            implements MapResponse {

        public InteractiveObjectUsed {
            Objects.requireNonNull(animation, "animation");
        }

        public InteractiveObjectUsed(int actionId, long actorId, int cellId, int durationMillis, int animation) {
            this(actionId, actorId, cellId, durationMillis, OptionalInt.of(animation));
        }

        @Override
        public String encode() {
            String packet = "GA" + actionId + ";501;" + actorId + ';' + cellId + ',' + durationMillis;
            return animation.isPresent() ? packet + ',' + animation.getAsInt() : packet;
        }
    }

    /** IQ&lt;id&gt;|&lt;quantité&gt; : le nombre d'exemplaires récoltés, au-dessus de la tête du personnage. */
    record HarvestedQuantity(long actorId, int quantity) implements MapResponse {
        @Override
        public String encode() {
            return "IQ" + actorId + '|' + quantity;
        }
    }

    /**
     * GA0;228;acteur;cellule,fichier,11,8,taille : le personnage lance une fée d'artifice. Le client joue le
     * fichier clips/spells/fichier.swf sur la cellule (affichage 11) pendant que le lanceur prend la pose anim8.
     */
    record FireworkLaunched(long actorId, int cellId, int gfx, int size) implements MapResponse {
        @Override
        public String encode() {
            return "GA0;228;" + actorId + ';' + cellId + ',' + gfx + ",11,8," + size;
        }
    }

    /** GDCcellule;données;1|… : ces cellules se traversent désormais, ou ne se traversent plus, sans changer de dessin. */
    record PassagesChanged(List<Integer> cellIds, boolean open) implements MapResponse {

        /** Praticable ou non dans les données d'une cellule, puis ce que le client doit en retenir. */
        private static final String OPEN_CELL = ";aaGaaaaaaa801;1";
        private static final String CLOSED_CELL = ";aaaaaaaaaa801;1";

        public PassagesChanged {
            cellIds = List.copyOf(cellIds);
        }

        @Override
        public String encode() {
            return cellIds.stream().map(cellId -> cellId + (open ? OPEN_CELL : CLOSED_CELL))
                    .collect(Collectors.joining("|", "GDC", ""));
        }
    }

    /** GDF|cellule;image;cliquable… : image d'objets du décor (puits vide…), et si l'on peut cliquer dessus. */
    record InteractiveObjectFrames(List<Frame> frames) implements MapResponse {

        public InteractiveObjectFrames {
            frames = List.copyOf(frames);
        }

        public record Frame(int cellId, int frame, boolean usable) {
        }

        @Override
        public String encode() {
            StringBuilder packet = new StringBuilder("GDF");
            frames.forEach(frame -> packet.append('|').append(frame.cellId()).append(';').append(frame.frame())
                    .append(';').append(frame.usable() ? '1' : '0'));
            return packet.toString();
        }
    }
}
