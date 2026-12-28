package fr.emu129.protocol.outgoing;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.OptionalLong;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import fr.emu129.protocol.codec.PathCodec;
import fr.emu129.protocol.incoming.GameRequest;

/** Messages du jeu une fois le personnage choisi : fiche, sorts, carte, personnages visibles. */
public sealed interface InGameResponse extends ServerMessage {

    /** Rx : part de l'expérience donnée à la monture, en pour cent. */
    record MountExperienceShare(int percent) implements InGameResponse {
        @Override
        public String encode() {
            return "Rx" + percent;
        }
    }

    /** ZS : sa place dans son camp (numéro de spécialisation, 0 pour un neutre). */
    record Alignment(int alignment) implements InGameResponse {
        @Override
        public String encode() {
            return "ZS" + alignment;
        }
    }

    /** ZC : sa place dans son camp vient de changer ; le client l'annonce dans une fenêtre. */
    record SpecializationChanged(int specializationId) implements InGameResponse {
        @Override
        public String encode() {
            return "ZC" + specializationId;
        }
    }

    /** GIP : honneur que coûterait de ranger ses ailes ; le client demande au joueur de confirmer. */
    record WingsLoss(int honour) implements InGameResponse {
        @Override
        public String encode() {
            return "GIP" + honour;
        }
    }

    /** Au : le personnage a verrouillé son expérience (1) ou non (0) (Dofus Retro). */
    record ExperienceLock(boolean locked) implements InGameResponse {
        @Override
        public String encode() {
            return "Au" + (locked ? '1' : '0');
        }
    }

    /** SL : sorts connus, « id~niveau~case; » ; la case est une lettre (b = 1, c = 2…), « _ » hors barre. */
    record SpellList(List<Spell> spells) implements InGameResponse {

        private static final char FIRST_BAR_POSITION = 'a';

        public SpellList {
            spells = List.copyOf(spells);
        }

        @Override
        public String encode() {
            StringBuilder message = new StringBuilder("SL");
            for (Spell spell : spells) {
                message.append(spell.id()).append('~').append(spell.level()).append('~')
                        .append(spell.position() > 0 ? (char) (FIRST_BAR_POSITION + spell.position()) : '_')
                        .append(';');
            }
            return message.toString();
        }

        public record Spell(int id, int level, int position) {
        }
    }

    /** AN : le personnage passe à ce niveau (le client affiche la fenêtre de passage de niveau). */
    record LevelChanged(int level) implements InGameResponse {
        @Override
        public String encode() {
            return "AN" + level;
        }
    }

    /** SUK id~niveau : le sort est monté à ce niveau. */
    record SpellBoosted(int spellId, int level) implements InGameResponse {
        @Override
        public String encode() {
            return "SUK" + spellId + '~' + level;
        }
    }

    /** SUE : le sort ne peut pas monter (points ou niveau insuffisants). */
    record SpellBoostRefused() implements InGameResponse {
        @Override
        public String encode() {
            return "SUE";
        }
    }

    /** SR&lt;case&gt; : cette case de la barre de sorts est vide (Dofus Retro). */
    record SpellRemoved(int position) implements InGameResponse {
        @Override
        public String encode() {
            return "SR" + position;
        }
    }

    /** eL : émoticônes débloquées (masque de bits), puis émoticône active. */
    record EmoteList(long unlocked, int active) implements InGameResponse {
        @Override
        public String encode() {
            return "eL" + unlocked + '|' + active;
        }
    }

    /** eA : annonce une attitude tout juste apprise ; le client relit la liste reçue juste avant. */
    record EmoteLearned(int emoteId) implements InGameResponse {
        @Override
        public String encode() {
            return "eA" + emoteId;
        }
    }

    /** AR : restrictions du personnage, en base 36 (6bk = aucune restriction particulière). */
    record Restrictions(String encoded) implements InGameResponse {
        @Override
        public String encode() {
            return "AR" + encoded;
        }
    }

    /** Ow : pods utilisés et maximum. */
    record Pods(int used, int max) implements InGameResponse {
        @Override
        public String encode() {
            return "Ow" + used + '|' + max;
        }
    }

    /** FO : être prévenu quand un ami se connecte. */
    record FriendConnectionAlerts(boolean enabled) implements InGameResponse {
        @Override
        public String encode() {
            return "FO" + (enabled ? '+' : '-');
        }
    }

    /** ILS : intervalle de régénération de la vie hors combat, en millisecondes. */
    record LifeRegeneration(int intervalMillis) implements InGameResponse {
        @Override
        public String encode() {
            return "ILS" + intervalMillis;
        }
    }

    /**
     * ILF points : le client arrête de faire remonter la vie et annonce les points regagnés s'il y en a. Sans
     * lui, le cœur continue de monter pendant un combat, jusqu'à la vie max, entre deux mises à jour du serveur.
     */
    record LifeRegenerationStopped(int restoredPoints) implements InGameResponse {
        @Override
        public String encode() {
            return "ILF" + restoredPoints;
        }
    }

    /** GCK|1|nom : contexte de jeu créé (1 = hors combat). */
    record GameContextCreated(String characterName) implements InGameResponse {
        @Override
        public String encode() {
            return "GCK|1|" + characterName;
        }
    }

    /** TB : cinématique d'introduction, puis fenêtre de bienvenue ; pour un nouveau personnage. */
    record Introduction() implements InGameResponse {
        @Override
        public String encode() {
            return "TB";
        }
    }

    /** As : fiche complète, dans l'ordre exact attendu par le client 1.29.1. */
    record Characteristics(CharacteristicsSheet sheet) implements InGameResponse {

        public Characteristics {
            Objects.requireNonNull(sheet, "sheet");
        }

        @Override
        public String encode() {
            CharacteristicsSheet s = sheet;
            StringBuilder message = new StringBuilder("As")
                    .append(s.experience()).append(',').append(s.experienceFloor()).append(',')
                    .append(s.experienceCeiling()).append('|')
                    .append(s.kamas()).append('|').append(s.characteristicPoints()).append('|')
                    .append(s.spellPoints()).append('|')
                    .append(s.allegiance().encode()).append('|')
                    .append(s.life()).append(',').append(s.maxLife()).append('|')
                    .append(s.energy()).append(',').append(s.maxEnergy()).append('|')
                    .append(s.initiative()).append('|')
                    .append(s.prospection()).append('|');
            for (CharacteristicsSheet.Line line : CharacteristicsSheet.Line.values()) {
                int base = s.base(line);
                int equipment = s.equipment(line);
                // base,équipement,dons,bonus|, suivis du total ou, comme dans le Retro, des points de parchemin
                message.append(base).append(',').append(equipment).append(",0,0");
                if (line.withTotal()) {
                    message.append(',').append(base + equipment);
                } else if (s.scrolled(line) > 0) {
                    message.append(',').append(s.scrolled(line));
                }
                message.append('|');
                if (line == CharacteristicsSheet.Line.PHYSICAL_DAMAGE) {
                    message.append("0,0,0,0|"); // maîtrise d'arme
                }
            }
            return message.toString();
        }
    }

    /** GDM|id|version|clé : le client charge data/maps/&lt;id&gt;_&lt;version&gt;X.swf avec cette clé. */
    record MapData(int mapId, String version, String key) implements InGameResponse {
        @Override
        public String encode() {
            return "GDM|" + mapId + '|' + version + '|' + key;
        }
    }

    /** fC : nombre de combats en cours sur la carte. */
    record FightCount(int fights) implements InGameResponse {
        @Override
        public String encode() {
            return "fC" + fights;
        }
    }

    /**
     * fL : combats de la carte, « numéro;début en millisecondes (-1 pendant le placement);équipe;équipe », où une
     * équipe est « sorte (0 joueurs, 1 monstres),alignement,nombre ».
     */
    record FightList(List<Entry> fights) implements InGameResponse {
        public FightList {
            fights = List.copyOf(fights);
        }

        @Override
        public String encode() {
            return "fL" + fights.stream()
                    .map(fight -> fight.id() + ";" + fight.startMillis() + ';' + fight.challengers().encode() + ';'
                            + fight.defenders().encode())
                    .collect(Collectors.joining("|"));
        }

        /** @param startMillis -1 pendant le placement */
        public record Entry(int id, long startMillis, Team challengers, Team defenders) {
        }

        public record Team(boolean monsters, int size) {
            String encode() {
                return (monsters ? "1" : "0") + ",0," + size;
            }
        }
    }

    /** fD : combattants d'un combat, « numéro|nom~niveau;…|nom~niveau;… » ; un monstre est nommé par son espèce. */
    record FightDetails(int fightId, List<Member> challengers, List<Member> defenders) implements InGameResponse {
        public FightDetails {
            challengers = List.copyOf(challengers);
            defenders = List.copyOf(defenders);
        }

        @Override
        public String encode() {
            return "fD" + fightId + '|' + encode(challengers) + '|' + encode(defenders);
        }

        private static String encode(List<Member> members) {
            return members.stream().map(member -> member.name() + '~' + member.level())
                    .collect(Collectors.joining(";"));
        }

        public record Member(String name, int level) {
        }
    }

    /** GDK : fin de la description de la carte. */
    record MapLoaded() implements InGameResponse {
        @Override
        public String encode() {
            return "GDK";
        }
    }

    /** GM|+... : joueurs, PNJ ou groupes de monstres ajoutés sur la carte, une entrée « + » chacun. */
    /** GM|~ : un acteur déjà sur la carte est redessiné (nouvelle allure). */
    record ActorRefreshed(ActorView actor) implements InGameResponse {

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
    record ActorReplaced(PlayerView actor) implements InGameResponse {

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

    record ActorsAdded(List<ActorView> actors) implements InGameResponse {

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
    record ActorRemoved(long actorId) implements InGameResponse {
        @Override
        public String encode() {
            return "GM|-" + actorId;
        }
    }

    /** GA&lt;action&gt;;1;&lt;id&gt;;a&lt;départ&gt;&lt;trajet&gt; : un personnage se déplace. */
    record MovementStarted(int actionId, long actorId, int startCell, List<PathCodec.Segment> path)
            implements InGameResponse {

        public MovementStarted {
            path = List.copyOf(path);
        }

        @Override
        public String encode() {
            return "GA" + actionId + ";1;" + actorId + ";a" + PathCodec.encodeCell(startCell) + PathCodec.encode(path);
        }
    }

    /** GA;0 : action refusée, le client reste sur place. */
    record ActionRefused() implements InGameResponse {
        @Override
        public String encode() {
            return "GA;0";
        }
    }

    /** GA;2;id; : le personnage quitte la carte (écran de transition). */
    record MapChangeStarted(long actorId, OptionalInt cinematicId) implements InGameResponse {

        public MapChangeStarted(long actorId) {
            this(actorId, OptionalInt.empty());
        }

        @Override
        public String encode() {
            return "GA;2;" + actorId + ';' + (cinematicId.isPresent() ? cinematicId.getAsInt() : "");
        }
    }

    /** BN : accusé de réception sans contenu. */
    record Acknowledged() implements InGameResponse {
        @Override
        public String encode() {
            return "BN";
        }
    }

    /**
     * BD : date du calendrier du jeu. L'année du jeu est l'année réelle moins 1370, le mois commence à 0.
     */
    record ServerDate(LocalDate date) implements InGameResponse {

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
    record ServerTime(long localMillis) implements InGameResponse {
        @Override
        public String encode() {
            return "BT" + localMillis;
        }
    }

    /** DCK : le dialogue avec ce PNJ s'ouvre. */
    record DialogOpened(int npcActorId) implements InGameResponse {
        @Override
        public String encode() {
            return "DCK" + npcActorId;
        }
    }

    /** DQ question;paramètres|réponse;réponse : le texte vient du fichier lang « dialog ». Sans réponse, pas de « | ». */
    record DialogQuestion(int questionId, List<String> parameters, List<Integer> answers) implements InGameResponse {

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
    record DialogClosed() implements InGameResponse {
        @Override
        public String encode() {
            return "DV";
        }
    }

    /** DCE : pas de dialogue possible. */
    record DialogRefused() implements InGameResponse {
        @Override
        public String encode() {
            return "DCE";
        }
    }

    /** WC carte de sauvegarde|carte;coût|… : la liste des zaaps s'ouvre. */
    record ZaapList(int savedMapId, List<ZaapDestination> destinations) implements InGameResponse {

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
    record ZaapClosed() implements InGameResponse {
        @Override
        public String encode() {
            return "WV";
        }
    }

    /** WS carte : le personnage est désormais sauvegardé au zaap de cette carte. */
    record ZaapSaved(int mapId) implements InGameResponse {
        @Override
        public String encode() {
            return "WS" + mapId;
        }
    }

    /** WUE : voyage impossible. */
    record ZaapRefused() implements InGameResponse {
        @Override
        public String encode() {
            return "WUE";
        }
    }

    /** Wc carte actuelle|carte;coût|… : la liste des zaapis de la cité s'ouvre. */
    record ZaapiList(int currentMapId, List<Integer> destinationMapIds, int cost) implements InGameResponse {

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
    record ZaapiClosed() implements InGameResponse {
        @Override
        public String encode() {
            return "Wv";
        }
    }

    /** WuE : trajet impossible. */
    record ZaapiRefused() implements InGameResponse {
        @Override
        public String encode() {
            return "WuE";
        }
    }

    /**
     * Une ligne de la liste d'amis ou d'ennemis, comme dans Dofus Retro : pseudo,note. En ligne s'ajoute le personnage,
     * avec son niveau et son état seulement si le lien est réciproque (« ? » sinon, comme sur les serveurs officiels).
     */
    record ContactEntry(String accountNickname, String note, Optional<OnlineContact> online) {

        public ContactEntry {
            Objects.requireNonNull(accountNickname, "accountNickname");
            Objects.requireNonNull(note, "note");
            Objects.requireNonNull(online, "online");
        }

        String encode() {
            String account = note.isEmpty() ? accountNickname : accountNickname + ',' + note;
            return online.map(character -> account + ";" + character.encode()).orElse(account);
        }
    }

    /**
     * état (1 : hors combat, 2 : en combat, ? : inconnu);nom;niveau;alignement;guilde;genre;dessin;collection;identifiant
     *
     * @param skin dessin du personnage (classe × 10 + genre)
     */
    record OnlineContact(long id, String name, int level, int gender, int skin, boolean mutual, boolean fighting) {

        private String encode() {
            String state = fighting ? "2" : "1";
            return (mutual ? state : "?") + ';' + name + ';' + (mutual ? String.valueOf(level) : "?")
                    + ";-1;;" + gender + ';' + skin + ";0;" + id;
        }
    }

    /** FL|ami|ami ou iL|ennemi|ennemi */
    record ContactList(GameRequest.ContactListKind kind, List<ContactEntry> contacts) implements InGameResponse {

        public ContactList {
            contacts = List.copyOf(contacts);
        }

        @Override
        public String encode() {
            StringBuilder message = new StringBuilder(prefix(kind)).append("L");
            contacts.forEach(contact -> message.append('|').append(contact.encode()));
            return message.length() == 2 ? message.append('|').toString() : message.toString();
        }
    }

    /** FAK ou iAK suivi du contact ajouté. */
    record ContactAdded(GameRequest.ContactListKind kind, ContactEntry contact) implements InGameResponse {
        @Override
        public String encode() {
            return prefix(kind) + "AK" + contact.encode();
        }
    }

    /**
     * FAE ou iAE suivi de la raison : f (introuvable), y (soi-même), a (déjà dans la liste), m (liste pleine).
     */
    record ContactNotAdded(GameRequest.ContactListKind kind, char reason) implements InGameResponse {
        @Override
        public String encode() {
            return prefix(kind) + "AE" + reason;
        }
    }

    /** FDK ou iDK : retiré ; FDEf ou iDEf : pas dans la liste. */
    record ContactRemoved(GameRequest.ContactListKind kind, boolean removed) implements InGameResponse {
        @Override
        public String encode() {
            return prefix(kind) + (removed ? "DK" : "DEf");
        }
    }

    /** eUK acteur|attitude : le personnage joue l'attitude ; sans attitude, il reprend sa pose normale. */
    record EmotePlayed(long actorId, OptionalInt emoteId) implements InGameResponse {
        @Override
        public String encode() {
            return "eUK" + actorId + "|" + (emoteId.isPresent() ? String.valueOf(emoteId.getAsInt()) : "");
        }
    }

    /** eUE : attitude refusée. */
    record EmoteRefused() implements InGameResponse {
        @Override
        public String encode() {
            return "eUE";
        }
    }

    /** cS acteur|smiley : un smiley apparaît au-dessus du personnage. */
    record SmileyShown(long actorId, int smileyId) implements InGameResponse {
        @Override
        public String encode() {
            return "cS" + actorId + "|" + smileyId;
        }
    }

    /** eD acteur|direction : le personnage se tourne. */
    record DirectionChanged(long actorId, int direction) implements InGameResponse {
        @Override
        public String encode() {
            return "eD" + actorId + "|" + direction;
        }
    }

    private static String prefix(GameRequest.ContactListKind kind) {
        return kind == GameRequest.ContactListKind.FRIENDS ? "F" : "i";
    }

    /** OAKO : un objet apparaît dans l'inventaire. */
    record ItemAdded(ItemView item) implements InGameResponse {
        public ItemAdded {
            Objects.requireNonNull(item, "item");
        }

        @Override
        public String encode() {
            return "OAKO" + item.encode();
        }
    }

    /** OCK : un objet de l'inventaire change (effets d'un objet vivant…) ; le client le remplace. */
    record ItemChanged(ItemView item) implements InGameResponse {
        public ItemChanged {
            Objects.requireNonNull(item, "item");
        }

        @Override
        public String encode() {
            return "OCK" + item.encode();
        }
    }

    /** OQ id|quantité : le nombre d'exemplaires d'un objet change. */
    record ItemQuantityChanged(long itemId, int quantity) implements InGameResponse {
        @Override
        public String encode() {
            return "OQ" + itemId + '|' + quantity;
        }
    }

    /** OM id|position : un objet change de place ; position vide pour le sac. */
    record ItemMoved(long itemId, int position) implements InGameResponse {
        @Override
        public String encode() {
            return "OM" + itemId + '|' + (position < 0 ? "" : String.valueOf(position));
        }
    }

    /** OR id : un objet disparaît de l'inventaire. */
    record ItemRemoved(long itemId) implements InGameResponse {
        @Override
        public String encode() {
            return "OR" + itemId;
        }
    }

    /**
     * OS : panoplie dont le personnage porte des objets. « OS+id|modèles portés séparés par ;|bonus » (effets comme
     * ceux d'un objet), ou « OS-id » quand il n'en porte plus aucun.
     */
    record ItemSetChanged(int setId, List<Integer> wornTemplateIds, List<ItemView.Effect> bonus)
            implements InGameResponse {
        public ItemSetChanged {
            wornTemplateIds = List.copyOf(wornTemplateIds);
            bonus = List.copyOf(bonus);
        }

        @Override
        public String encode() {
            if (wornTemplateIds.isEmpty()) {
                return "OS-" + setId;
            }
            StringBuilder message = new StringBuilder("OS+").append(setId).append('|');
            for (int i = 0; i < wornTemplateIds.size(); i++) {
                if (i > 0) {
                    message.append(';');
                }
                message.append(wornTemplateIds.get(i));
            }
            return message.append('|').append(ItemView.encodeEffects(bonus)).toString();
        }
    }

    /** OAE : action sur un objet refusée. */
    record ItemRefused(Reason reason) implements InGameResponse {

        public enum Reason {
            /** Niveau insuffisant pour porter l'objet. */
            LEVEL_TOO_LOW("L"),
            /** Objet déjà porté (Dofus en double…). */
            ALREADY_EQUIPPED("A"),
            /** Plus assez de pods. */
            INVENTORY_FULL("F"),
            /** Toute autre impossibilité. */
            OTHER("");

            private final String code;

            Reason(String code) {
                this.code = code;
            }
        }

        public ItemRefused {
            Objects.requireNonNull(reason, "reason");
        }

        @Override
        public String encode() {
            return "OAE" + reason.code;
        }
    }

    /** ODE : l'objet ne se pose pas au sol. */
    record DropRefused(boolean noRoom) implements InGameResponse {
        @Override
        public String encode() {
            return noRoom ? "ODEF" : "ODEE";
        }
    }

    /** GDO+cellule;modèle;0|… : des objets posés au sol. */
    record GroundItemsShown(List<GroundItemView> items) implements InGameResponse {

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
    record GroundItemGone(int cellId) implements InGameResponse {
        @Override
        public String encode() {
            return "GDO-" + cellId;
        }
    }

    /** Oa id|arme,coiffe,cape,familier,bouclier : les objets visibles d'un personnage changent. */
    record AccessoriesChanged(long actorId, ItemView.Accessories accessories) implements InGameResponse {
        public AccessoriesChanged {
            Objects.requireNonNull(accessories, "accessories");
        }

        @Override
        public String encode() {
            return "Oa" + actorId + '|' + accessories.encode();
        }
    }

    /** ERK initiateur|invité|1 : un échange est proposé (montré aux deux joueurs). */
    record TradeRequested(long initiatorId, long targetId) implements InGameResponse {
        @Override
        public String encode() {
            return "ERK" + initiatorId + '|' + targetId + "|1";
        }
    }

    /** ERE raison : demande d'échange impossible ; E (joueur introuvable), O (occupé). */
    record ExchangeRequestRefused(char reason) implements InGameResponse {
        @Override
        public String encode() {
            return "ERE" + reason;
        }
    }

    /** ECK0|PNJ : l'étal d'un PNJ s'ouvre. */
    record ShopOpened(int npcActorId) implements InGameResponse {
        @Override
        public String encode() {
            return "ECK0|" + npcActorId;
        }
    }

    /** ECK3|cases;compétence : la fenêtre de fabrication d'un atelier s'ouvre. */
    record WorkshopOpened(int slots, int skillId) implements InGameResponse {
        @Override
        public String encode() {
            return "ECK3|" + slots + ';' + skillId;
        }
    }

    /**
     * Issue d'une recette : EcK;modèle (objet fabriqué), EcEF (recette ratée) ou EcEI (la recette ne donne rien).
     */
    record CraftResult(Outcome outcome, int templateId) implements InGameResponse {

        public enum Outcome {
            CRAFTED,
            FAILED,
            NO_RECIPE
        }

        public CraftResult {
            Objects.requireNonNull(outcome, "outcome");
        }

        @Override
        public String encode() {
            return switch (outcome) {
                case CRAFTED -> "EcK;" + templateId;
                case FAILED -> "EcEF";
                case NO_RECIPE -> "EcEI";
            };
        }
    }

    /** EQ&lt;nombre&gt; : combien de fois la recette posée sera faite. */
    record CraftQuantity(int quantity) implements InGameResponse {
        @Override
        public String encode() {
            return "EQ" + quantity;
        }
    }

    /** Ed&lt;nombre&gt; : la recette va être faite autant de fois à la suite. */
    record CraftLoopStart(int total) implements InGameResponse {
        @Override
        public String encode() {
            return "Ed" + total;
        }
    }

    /** EA&lt;faites&gt;;&lt;total&gt; : une recette de la série est faite. */
    record CraftLoopProgress(int done, int total) implements InGameResponse {
        @Override
        public String encode() {
            return "EA" + done + ';' + total;
        }
    }

    /** Ea&lt;raison&gt; : fin des recettes refaites (1 toutes faites, 2 arrêt, 3 plus d'ingrédients, 4 rien). */
    record CraftLoopEnd(int reason) implements InGameResponse {
        @Override
        public String encode() {
            return "Ea" + reason;
        }
    }

    /** ECK1 : la table d'échange entre joueurs s'ouvre. */
    record TradeOpened() implements InGameResponse {
        @Override
        public String encode() {
            return "ECK1";
        }
    }

    /** ECK2|PNJ : la table de troc d'un PNJ s'ouvre. */
    record BarterOpened(int npcActorId) implements InGameResponse {
        @Override
        public String encode() {
            return "ECK2|" + npcActorId;
        }
    }

    /** ECK9|PNJ : la table où un PNJ garde ou ressuscite un familier s'ouvre. */
    record PetTableOpened(int npcActorId) implements InGameResponse {
        @Override
        public String encode() {
            return "ECK9|" + npcActorId;
        }
    }

    /** EL modèle;fourchettes|… : ce que vend le PNJ. */
    record ShopItems(List<ShopItem> items) implements InGameResponse {

        public ShopItems {
            items = List.copyOf(items);
        }

        @Override
        public String encode() {
            StringBuilder text = new StringBuilder("EL");
            for (int i = 0; i < items.size(); i++) {
                if (i > 0) {
                    text.append('|');
                }
                text.append(items.get(i).templateId()).append(';')
                        .append(ItemView.encodeEffects(items.get(i).effects()));
            }
            return text.toString();
        }

        /** Un objet de l'étal, avec les fourchettes de ses effets. */
        public record ShopItem(int templateId, List<ItemView.Effect> effects) {
            public ShopItem {
                effects = List.copyOf(effects);
            }
        }
    }

    /** EBK : achat réussi ; EBE : achat refusé. */
    record ShopBought(boolean done) implements InGameResponse {
        @Override
        public String encode() {
            return done ? "EBK" : "EBE";
        }
    }

    /** ESK : vente réussie ; ESE : vente refusée. */
    record ShopSold(boolean done) implements InGameResponse {
        @Override
        public String encode() {
            return done ? "ESK" : "ESE";
        }
    }

    /**
     * EMKO+objet|quantité (le sien) ou EmKO+objet|quantité|modèle|effets (celui de l'autre joueur) ; EMKO-objet
     * ou EmKO-objet quand il quitte la table.
     */
    record TradeItemChanged(boolean own, ItemView item, int quantity) implements InGameResponse {
        public TradeItemChanged {
            Objects.requireNonNull(item, "item");
        }

        @Override
        public String encode() {
            String prefix = own ? "EMKO" : "EmKO";
            if (quantity <= 0) {
                return prefix + '-' + item.id();
            }
            return prefix + '+' + item.id() + '|' + quantity
                    + (own ? "" : "|" + item.templateId() + '|' + ItemView.encodeEffects(item.effects()));
        }
    }

    /** EMKG montant (les siens) ou EmKG montant (ceux de l'autre joueur) : kamas sur la table. */
    record TradeKamasChanged(boolean own, long kamas) implements InGameResponse {
        @Override
        public String encode() {
            return (own ? "EMKG" : "EmKG") + kamas;
        }
    }

    /** EK1joueur ou EK0joueur : un joueur valide ou dévalide l'échange. */
    record TradeReadinessChanged(long characterId, boolean ready) implements InGameResponse {
        @Override
        public String encode() {
            return "EK" + (ready ? '1' : '0') + characterId;
        }
    }

    /** EVa : échange conclu ; EV : étal fermé, échange refusé ou annulé. */
    record ExchangeClosed(boolean completed) implements InGameResponse {
        @Override
        public String encode() {
            return completed ? "EVa" : "EV";
        }
    }

    /** ECK5 : le coffre en banque s'ouvre. */
    record BankOpened() implements InGameResponse {
        @Override
        public String encode() {
            return "ECK5";
        }
    }

    /** ECK8|percepteur : la fenêtre de sa récolte s'ouvre. */
    record TaxCollectorChestOpened(long actorId) implements InGameResponse {
        @Override
        public String encode() {
            return "ECK8|" + actorId;
        }
    }

    /** EL Oobjet;…;Gkamas : contenu du coffre (objets au format de l'inventaire, kamas s'il y en a). */
    record StorageContent(List<ItemView> items, long kamas) implements InGameResponse {

        public StorageContent {
            items = List.copyOf(items);
        }

        @Override
        public String encode() {
            StringBuilder text = new StringBuilder("EL");
            items.forEach(item -> text.append('O').append(item.encode()).append(';'));
            if (kamas != 0) {
                text.append('G').append(kamas);
            }
            return text.toString();
        }
    }

    /** EsKO+objet|quantité|modèle|effets : un objet du coffre apparaît ou change de quantité. */
    record StorageItemChanged(ItemView item) implements InGameResponse {
        public StorageItemChanged {
            Objects.requireNonNull(item, "item");
        }

        @Override
        public String encode() {
            return "EsKO+" + item.id() + '|' + item.quantity() + '|' + item.templateId() + '|'
                    + ItemView.encodeEffects(item.effects());
        }
    }

    /** EsKO-objet : un objet quitte le coffre. */
    record StorageItemRemoved(long itemId) implements InGameResponse {
        @Override
        public String encode() {
            return "EsKO-" + itemId;
        }
    }

    /** EsKG montant : kamas dans le coffre. */
    record StorageKamas(long kamas) implements InGameResponse {
        @Override
        public String encode() {
            return "EsKG" + kamas;
        }
    }

    // ------------------------------------------------------------------ combats

    /**
     * GJK : le client passe en mode combat, phase de placement. Champs : état (2 = placement), bouton
     * d'abandon, défi, spectateur, temps de placement en millisecondes, type de combat (0 = défi, 1 = agression,
     * 4 = contre des monstres).
     */
    record FightJoined(int placementMillis, int fightType) implements InGameResponse {

        private static final int PLACEMENT_STATE = 2;
        public static final int MONSTER_FIGHT = 4;

        public FightJoined(int placementMillis) {
            this(placementMillis, MONSTER_FIGHT);
        }

        @Override
        public String encode() {
            return "GJK" + PLACEMENT_STATE + "|0|1|0|" + placementMillis + '|' + fightType;
        }
    }

    /** GJK : le joueur entre dans un combat déjà commencé, en spectateur (quatrième champ). */
    record FightWatched(int fightType) implements InGameResponse {
        @Override
        public String encode() {
            return "GJK2|0|0|1|0|" + fightType;
        }
    }

    /** dCK document_version : ouvre le fichier data/docs du client qui porte ce nom. */
    record DocumentOpened(int documentId, String version) implements InGameResponse {
        @Override
        public String encode() {
            return "dCK" + documentId + '_' + version;
        }
    }

    /** dV : ferme le document. */
    record DocumentClosed() implements InGameResponse {
        @Override
        public String encode() {
            return "dV";
        }
    }

    /** Go : les épées de ce meneur montrent, ou non, que le combat est fermé aux spectateurs. */
    record SpectatorsBlocked(long leaderId, boolean blocked) implements InGameResponse {
        @Override
        public String encode() {
            return "Go" + (blocked ? '+' : '-') + 'S' + leaderId;
        }
    }

    /** Go : les épées de ce meneur montrent, ou non, une option de son équipe. */
    record FlagOption(long leaderId, Option option, boolean enabled) implements InGameResponse {

        /** Codes du client. */
        public enum Option {
            CLOSED('A'),
            PARTY_ONLY('P'),
            HELP_WANTED('H');

            private final char code;

            Option(char code) {
                this.code = code;
            }
        }

        public FlagOption {
            Objects.requireNonNull(option, "option");
        }

        @Override
        public String encode() {
            return "Go" + (enabled ? '+' : '-') + option.code + leaderId;
        }
    }

    /** GA;903;;motif : le joueur ne peut pas rejoindre l'équipe ; « f », elle est fermée ou réservée à un groupe. */
    record TeamClosed() implements InGameResponse {
        @Override
        public String encode() {
            return "GA;903;;f";
        }
    }

    /** GA;617;fiancé;fiancé,l'autre,prêtre : le prêtre demande au fiancé s'il veut épouser l'autre. */
    record MarriageAsked(long askedId, long otherId, int priestActorId) implements InGameResponse {
        @Override
        public String encode() {
            return "GA;617;" + askedId + ';' + askedId + ',' + otherId + ',' + priestActorId;
        }
    }

    /** GA;618;fiancé;fiancé,l'autre,prêtre (mariés) ou GA;619;… (l'un des deux a dit non). */
    record MarriageConcluded(long firstId, long secondId, int priestActorId, boolean married)
            implements InGameResponse {
        @Override
        public String encode() {
            return "GA;" + (married ? "618" : "619") + ';' + firstId + ';' + firstId + ',' + secondId + ','
                    + priestActorId;
        }
    }

    /**
     * FS nom|apparence|couleurs|carte|niveau|en combat|suivi|identifiant : le conjoint, dans la fenêtre des amis.
     * Sans carte ni la suite, il n'est pas en jeu.
     */
    record Spouse(long id, String name, int gfxId, List<Integer> colors, int level, OptionalInt mapId,
                  boolean fighting, boolean followed) implements InGameResponse {
        public Spouse {
            colors = List.copyOf(colors);
        }

        @Override
        public String encode() {
            String look = "FS" + name + '|' + gfxId + '|'
                    + colors.stream().map(String::valueOf).collect(Collectors.joining("|")) + '|';
            return mapId.isEmpty() ? look
                    : look + mapId.getAsInt() + '|' + level + '|' + (fighting ? 1 : 0) + '|' + (followed ? 1 : 0)
                            + '|' + id;
        }
    }

    /** GA;900;celui qui défie;défié : un défi est lancé, le défié peut accepter ou refuser. */
    record ChallengeProposed(long challengerId, long targetId) implements InGameResponse {
        @Override
        public String encode() {
            return "GA;900;" + challengerId + ';' + targetId;
        }
    }

    /** GA;901;défié;celui qui défie (accepté) ou GA;902;… (refusé ou annulé). */
    record ChallengeAnswered(long challengerId, long targetId, boolean accepted) implements InGameResponse {
        @Override
        public String encode() {
            return "GA;" + (accepted ? "901;" : "902;") + targetId + ';' + challengerId;
        }
    }

    /** GA;906;agresseur;agressé : une agression, le combat commence. */
    record PlayerAggressed(long attackerId, long targetId) implements InGameResponse {
        @Override
        public String encode() {
            return "GA;906;" + attackerId + ';' + targetId;
        }
    }

    /** GA;909 : un joueur attaque un percepteur ou un prisme de la carte. */
    record DefendedActorAttacked(long attackerId, long targetId) implements InGameResponse {
        @Override
        public String encode() {
            return "GA;909;" + attackerId + ';' + targetId;
        }
    }

    /**
     * GP : cellules de placement des deux équipes (2 caractères par cellule), puis celle du joueur (0 ou 1).
     */
    record FightPlaces(List<Integer> firstTeam, List<Integer> secondTeam, int team) implements InGameResponse {

        public FightPlaces {
            firstTeam = List.copyOf(firstTeam);
            secondTeam = List.copyOf(secondTeam);
        }

        @Override
        public String encode() {
            StringBuilder message = new StringBuilder("GP");
            firstTeam.forEach(cell -> message.append(PathCodec.encodeCell(cell)));
            message.append('|');
            secondTeam.forEach(cell -> message.append(PathCodec.encodeCell(cell)));
            return message.append('|').append(team).toString();
        }
    }

    /** GIC|id;cellule;1|… : combattants posés sur leurs cellules. */
    record FightersPlaced(List<FighterCell> fighters) implements InGameResponse {

        public FightersPlaced {
            fighters = List.copyOf(fighters);
        }

        @Override
        public String encode() {
            StringBuilder message = new StringBuilder("GIC|");
            fighters.forEach(fighter -> message.append(fighter.id()).append(';').append(fighter.cellId())
                    .append(";1|"));
            return message.toString();
        }

        public record FighterCell(long id, int cellId) {
        }
    }

    /** GR : un combattant est prêt (1) ou ne l'est plus (0) pendant le placement. */
    record FighterReady(long fighterId, boolean ready) implements InGameResponse {
        @Override
        public String encode() {
            return "GR" + (ready ? '1' : '0') + fighterId;
        }
    }

    /** GS : fin du placement, le combat commence. */
    record FightStarted() implements InGameResponse {
        @Override
        public String encode() {
            return "GS";
        }
    }

    /** GTL|id|id… : ordre de jeu. */
    record TurnOrder(List<Long> fighterIds) implements InGameResponse {

        public TurnOrder {
            fighterIds = List.copyOf(fighterIds);
        }

        @Override
        public String encode() {
            StringBuilder message = new StringBuilder("GTL");
            fighterIds.forEach(id -> message.append('|').append(id));
            return message.toString();
        }
    }

    /** GTM|id;0;vie;PA;PM;cellule;;vie max|… (un combattant hors de combat : id;1). */
    record FightersState(List<FighterState> fighters) implements InGameResponse {

        public FightersState {
            fighters = List.copyOf(fighters);
        }

        @Override
        public String encode() {
            StringBuilder message = new StringBuilder("GTM");
            for (FighterState fighter : fighters) {
                message.append('|').append(fighter.id()).append(';');
                if (fighter.dead()) {
                    message.append('1');
                } else {
                    message.append("0;").append(fighter.life()).append(';').append(fighter.actionPoints())
                            .append(';').append(fighter.movementPoints()).append(';').append(fighter.cellId())
                            .append(";;").append(fighter.maxLife());
                }
            }
            return message.toString();
        }

        public record FighterState(long id, boolean dead, int life, int actionPoints, int movementPoints,
                                   int cellId, int maxLife) {
        }
    }

    /** GTS id|temps|tour de table : début du tour de ce combattant, qui a tant de millisecondes pour jouer. */
    record TurnStarted(long fighterId, int turnMillis, int round) implements InGameResponse {
        @Override
        public String encode() {
            return "GTS" + fighterId + '|' + turnMillis + '|' + round;
        }
    }

    /** GTF id : fin du tour de ce combattant. */
    record TurnEnded(long fighterId) implements InGameResponse {
        @Override
        public String encode() {
            return "GTF" + fighterId;
        }
    }

    /** GTR id : le client doit confirmer (GT) qu'il a affiché la fin de ce tour. */
    record TurnReady(long fighterId) implements InGameResponse {
        @Override
        public String encode() {
            return "GTR" + fighterId;
        }
    }

    /** GAS id : une action de ce combattant commence (le client bloque les autres en attendant). */
    record FightActionStarted(long fighterId) implements InGameResponse {
        @Override
        public String encode() {
            return "GAS" + fighterId;
        }
    }

    /** GA;129;id;id,-n : le combattant a dépensé n PM. */
    record MovementPointsUsed(long fighterId, int used) implements InGameResponse {
        @Override
        public String encode() {
            return "GA;129;" + fighterId + ';' + fighterId + ",-" + used;
        }
    }

    /** GAF2|id : l'action en cours de ce combattant est terminée. */
    record FightActionFinished(long fighterId) implements InGameResponse {
        @Override
        public String encode() {
            return "GAF2|" + fighterId;
        }
    }

    /** GAF0|id : le sort de ce combattant a fini de s'appliquer. */
    record SpellActionFinished(long fighterId) implements InGameResponse {
        @Override
        public String encode() {
            return "GAF0|" + fighterId;
        }
    }

    /**
     * GA;300;lanceur;sort,cellule,dessin,niveau,paramètres du dessin : un sort part, le client joue son
     * animation (aucune pour le dessin -1).
     */
    record SpellCastShown(long casterId, int spellId, int cellId, int spriteId, int spellLevel, String spriteInfos)
            implements InGameResponse {
        public SpellCastShown {
            Objects.requireNonNull(spriteInfos, "spriteInfos");
        }

        @Override
        public String encode() {
            return "GA;300;" + casterId + ';' + spellId + ',' + cellId + ',' + spriteId + ',' + spellLevel + ','
                    + spriteInfos;
        }
    }

    /** GA;301;lanceur;sort : coup critique. */
    record CriticalHit(long casterId, int spellId) implements InGameResponse {
        @Override
        public String encode() {
            return "GA;301;" + casterId + ';' + spellId;
        }
    }

    /** GA;302;lanceur;sort : échec critique, le sort ne fait rien. */
    record CriticalFailure(long casterId, int spellId) implements InGameResponse {
        @Override
        public String encode() {
            return "GA;302;" + casterId + ';' + spellId;
        }
    }

    /**
     * nT&lt;porté&gt;|&lt;titre&gt;:&lt;titre&gt;*&lt;paramètre&gt;,… : les titres du personnage pour la fenêtre Titres du client
     * Dofus Retro (format de son module NameCustomization). Le premier nombre d'une entrée est ce que le client
     * renvoie dans nt pour la porter : c'est ici le numéro du titre. 0 : il n'en porte aucun.
     */
    record TitleList(OptionalInt worn, List<TitleEntry> titles) implements InGameResponse {

        public TitleList {
            Objects.requireNonNull(worn, "worn");
            titles = List.copyOf(titles);
        }

        @Override
        public String encode() {
            return "nT" + worn.orElse(0) + "|" + titles.stream()
                    .map(title -> title.id() + ":" + title.id() + "*" + title.parameter())
                    .collect(Collectors.joining(","));
        }

        /** Un titre qu'il possède, avec le texte qui remplace son « %1 » (vide sinon). */
        public record TitleEntry(int id, String parameter) {

            public TitleEntry {
                Objects.requireNonNull(parameter, "parameter");
            }
        }
    }

    /**
     * xC&lt;ensemble&gt;|&lt;icône&gt;|&lt;nom&gt;|&lt;objets&gt; : un ensemble d'équipement rapide (format du module
     * RapidStuff de Dofus Retro). Les objets s'écrivent comme dans l'inventaire.
     */
    record EquipmentSetContent(int number, int icon, String name, List<ItemView> items) implements InGameResponse {

        public EquipmentSetContent {
            Objects.requireNonNull(name, "name");
            items = List.copyOf(items);
        }

        @Override
        public String encode() {
            return "xC" + number + '|' + icon + '|' + name + '|' + ItemView.encodeAll(items);
        }
    }

    /** xC&lt;ensemble&gt;|0 : cet emplacement d'ensemble est vide. */
    record EquipmentSetEmpty(int number) implements InGameResponse {
        @Override
        public String encode() {
            return "xC" + number + "|0";
        }
    }

    /**
     * xL&lt;ensemble&gt;|&lt;modèle&gt;,… : l'ensemble vient d'être équipé, sauf les objets de ces modèles (propre au client
     * Emu129).
     */
    record EquipmentSetEquipped(int number, List<Integer> missingTemplates) implements InGameResponse {

        public EquipmentSetEquipped {
            missingTemplates = List.copyOf(missingTemplates);
        }

        @Override
        public String encode() {
            return "xL" + number + '|' + missingTemplates.stream().map(String::valueOf)
                    .collect(Collectors.joining(","));
        }
    }

    /**
     * OrA&lt;case&gt;;&lt;modèle&gt;;0;&lt;effets&gt; : une case de la barre d'objets (Dofus Retro). Le 0 est le type du
     * raccourci, un objet.
     */
    record ItemShortcutContent(int position, int templateId, List<ItemView.Effect> effects)
            implements InGameResponse {

        public ItemShortcutContent {
            effects = List.copyOf(effects);
        }

        @Override
        public String encode() {
            return "OrA" + position + ';' + templateId + ";0;" + ItemView.encodeEffects(effects);
        }
    }

    /** OrR&lt;case&gt; : cette case de la barre d'objets est vide. */
    record ItemShortcutRemoved(int position) implements InGameResponse {
        @Override
        public String encode() {
            return "OrR" + position;
        }
    }

    /** jS : le total de ses points de succès. */
    record AchievementScore(int score) implements InGameResponse {
        @Override
        public String encode() {
            return "jS" + score;
        }
    }

    /**
     * jI : où il en est de ses succès, séparés par « | ». Un succès obtenu : « numéro;moment en millisecondes;1 si sa
     * récompense a été reçue, sinon 0 ». Un succès commencé : « numéro;-1;0;objectif:progression,… ».
     */
    record AchievementList(List<Earned> earned, Map<Integer, Map<Integer, Integer>> started)
            implements InGameResponse {

        public AchievementList {
            earned = List.copyOf(earned);
            started = Map.copyOf(started);
        }

        @Override
        public String encode() {
            Stream<String> done = earned.stream().map(achievement -> achievement.achievementId() + ";"
                    + achievement.at() + ';' + (achievement.claimed() ? 1 : 0));
            Stream<String> ongoing = new TreeMap<>(started).entrySet().stream().map(achievement ->
                    achievement.getKey() + ";-1;0;" + new TreeMap<>(achievement.getValue()).entrySet().stream()
                            .map(objective -> objective.getKey() + ":" + objective.getValue())
                            .collect(Collectors.joining(",")));
            return "jI" + Stream.concat(done, ongoing).collect(Collectors.joining("|"));
        }

        /** @param at moment où il a été obtenu, en millisecondes depuis 1970 */
        public record Earned(int achievementId, long at, boolean claimed) {
        }
    }

    /** jO : un objectif de succès avance. */
    record AchievementProgress(int achievementId, int objectiveId, int progress) implements InGameResponse {
        @Override
        public String encode() {
            return "jO" + achievementId + ';' + objectiveId + ';' + progress;
        }
    }

    /** jC : un succès vient d'être obtenu, à ce moment (en millisecondes depuis 1970). */
    record AchievementCompleted(int achievementId, long at) implements InGameResponse {
        @Override
        public String encode() {
            return "jC" + achievementId + ';' + at;
        }
    }

    /** jR : la récompense d'un succès a été reçue (1), ou attend de l'être (0). */
    record AchievementReward(int achievementId, boolean claimed) implements InGameResponse {
        @Override
        public String encode() {
            return "jR" + achievementId + ';' + (claimed ? 1 : 0);
        }
    }

    /**
     * QL|quête;terminée;ordre|… : les quêtes du journal (le client saute le caractère qui suit QL). L'ordre trie la
     * liste du journal.
     */
    record QuestList(List<QuestEntry> quests) implements InGameResponse {

        public QuestList {
            quests = List.copyOf(quests);
        }

        @Override
        public String encode() {
            StringBuilder text = new StringBuilder("QL");
            for (int index = 0; index < quests.size(); index++) {
                QuestEntry quest = quests.get(index);
                text.append('|').append(quest.questId()).append(';').append(quest.finished() ? 1 : 0).append(';')
                        .append(index);
            }
            return quests.isEmpty() ? "QL|" : text.toString();
        }

        /** Une quête du journal. */
        public record QuestEntry(int questId, boolean finished) {
        }
    }

    /**
     * QSquête|étape|objectif,rempli;…|étapes faites;…|étapes à venir;… : l'étape en cours d'une quête. Les étapes
     * faites vont de la plus récente à la plus ancienne (le client les remet dans l'ordre).
     */
    record QuestStep(int questId, int stepId, List<Objective> objectives,
                     List<Integer> previousSteps, List<Integer> nextSteps) implements InGameResponse {

        public QuestStep {
            objectives = List.copyOf(objectives);
            previousSteps = List.copyOf(previousSteps);
            nextSteps = List.copyOf(nextSteps);
        }

        @Override
        public String encode() {
            return "QS" + questId + '|' + stepId + '|'
                    + objectives.stream().map(objective -> objective.id() + "," + (objective.completed() ? 1 : 0))
                            .collect(Collectors.joining(";"))
                    + '|' + previousSteps.stream().map(String::valueOf).collect(Collectors.joining(";"))
                    + '|' + nextSteps.stream().map(String::valueOf).collect(Collectors.joining(";"));
        }

        /** Un objectif de l'étape, rempli ou non. */
        public record Objective(int id, boolean completed) {
        }
    }

    /** SBeffet;sort;valeur : bonus des objets portés sur un sort (portée, coût, relance…), valeur totale. */
    record GearSpellBoost(int effectId, int spellId, int value) implements InGameResponse {
        @Override
        public String encode() {
            return "SB" + effectId + ';' + spellId + ';' + value;
        }
    }

    /** GA;303;lanceur;cellule : un coup d'arme (ou à mains nues) part vers cette cellule. */
    record CloseCombatShown(long casterId, int cellId) implements InGameResponse {
        @Override
        public String encode() {
            return "GA;303;" + casterId + ';' + cellId;
        }
    }

    /** GA;304;lanceur; : coup critique sur un coup d'arme. */
    record CloseCombatCriticalHit(long casterId) implements InGameResponse {
        @Override
        public String encode() {
            return "GA;304;" + casterId + ';';
        }
    }

    /** GA;305;lanceur; : échec critique sur un coup d'arme, qui ne fait rien et termine le tour. */
    record CloseCombatCriticalFailure(long casterId) implements InGameResponse {
        @Override
        public String encode() {
            return "GA;305;" + casterId + ';';
        }
    }

    /**
     * GA;100;source;cible,±n[,élément] : la cible gagne (+) ou perd (-) n points de vie. L'élément, ajouté par
     * Dofus Retro, donne la couleur des dégâts dans le chat ; le client 1.29 d'origine l'ignore.
     *
     * @param element 0 neutre, 1 terre, 2 feu, 3 eau, 4 air
     */
    record LifeChanged(long sourceId, long targetId, int delta, Optional<Integer> element) implements InGameResponse {
        @Override
        public String encode() {
            return "GA;100;" + sourceId + ';' + targetId + ',' + (delta >= 0 ? "+" : "") + delta
                    + element.map(id -> "," + id).orElse("");
        }
    }

    /** GA;103;source;cible : la cible tombe. */
    record FighterDied(long sourceId, long targetId) implements InGameResponse {
        @Override
        public String encode() {
            return "GA;103;" + sourceId + ';' + targetId;
        }
    }

    /** GA;102;id;id,-n : le combattant a dépensé n PA. */
    record ActionPointsUsed(long fighterId, int used) implements InGameResponse {
        @Override
        public String encode() {
            return "GA;102;" + fighterId + ';' + fighterId + ",-" + used;
        }
    }

    /**
     * GA;effet;source;cible,±n,tours : une valeur de la cible change pour tant de tours (PA, PM, portée,
     * caractéristique, résistance…), sous le numéro d'effet du sort.
     */
    record StatChanged(int effectId, long sourceId, long targetId, int value, int turns) implements InGameResponse {
        @Override
        public String encode() {
            return "GA;" + effectId + ';' + sourceId + ';' + targetId + ',' + value + ',' + turns;
        }
    }

    /** GA;308 (PA) ou GA;309 (PM);source;cible,n : la cible esquive n points d'un retrait. */
    record PointsDodged(boolean actionPoints, long sourceId, long targetId, int amount) implements InGameResponse {
        @Override
        public String encode() {
            return "GA;" + (actionPoints ? "308;" : "309;") + sourceId + ';' + targetId + ',' + amount;
        }
    }

    /** GA;950;source;cible,état,1 (ou 0) : la cible entre dans un état (ou en sort). */
    record StateChanged(long sourceId, long targetId, int stateId, boolean active) implements InGameResponse {
        @Override
        public String encode() {
            return "GA;950;" + sourceId + ';' + targetId + ',' + stateId + ',' + (active ? 1 : 0);
        }
    }

    /** GA;132;source;cible : désenvoûtement, la cible perd ses effets qui duraient. */
    record BuffsRemoved(long sourceId, long targetId) implements InGameResponse {
        @Override
        public String encode() {
            return "GA;132;" + sourceId + ';' + targetId;
        }
    }

    /** GA;140;source;cible : la cible passera son prochain tour. */
    record TurnSkipped(long sourceId, long targetId) implements InGameResponse {
        @Override
        public String encode() {
            return "GA;140;" + sourceId + ';' + targetId;
        }
    }

    /** GA;105;cible;cible,n : une armure de la cible réduit le coup de n. */
    record DamageReduced(long targetId, int amount) implements InGameResponse {
        @Override
        public String encode() {
            return "GA;105;" + targetId + ';' + targetId + ',' + amount;
        }
    }

    /**
     * GIEeffet;cible;p1;p2;p3;p4;tours;sort : un effet qui dure s'affiche sur la cible (dans la liste de ses
     * effets, au survol). Un paramètre vide quand l'effet n'en a pas.
     */
    record BuffShown(int effectId, long targetId, String param1, String param2, String param3, int turns,
                     int spellId) implements InGameResponse {
        public BuffShown {
            Objects.requireNonNull(param1, "param1");
            Objects.requireNonNull(param2, "param2");
            Objects.requireNonNull(param3, "param3");
        }

        @Override
        public String encode() {
            return "GIE" + effectId + ';' + targetId + ';' + param1 + ';' + param2 + ';' + param3 + ";;" + turns + ';'
                    + spellId;
        }
    }

    /** GA;5;source;cible,cellule : la cible glisse jusqu'à cette cellule (poussée, attirance). */
    record FighterSlid(long sourceId, long targetId, int cellId) implements InGameResponse {
        @Override
        public String encode() {
            return "GA;5;" + sourceId + ';' + targetId + ',' + cellId;
        }
    }

    /** GA;4;source;cible,cellule : la cible apparaît sur cette cellule (téléportation, échange de places). */
    record FighterTeleported(long sourceId, long targetId, int cellId) implements InGameResponse {
        @Override
        public String encode() {
            return "GA;4;" + sourceId + ';' + targetId + ',' + cellId;
        }
    }

    /** GA;181;lanceur;+combattant : une invocation entre dans le combat (entrée comme dans GM). */
    record FighterSummoned(long summonerId, ActorView summon) implements InGameResponse {
        public FighterSummoned {
            Objects.requireNonNull(summon, "summon");
        }

        @Override
        public String encode() {
            StringBuilder message = new StringBuilder("GA;181;").append(summonerId).append(";+");
            summon.appendTo(message);
            return message.toString();
        }
    }

    /** GDZ|+cellule;taille;couleur (ou |-) : une zone de piège ou de glyphe apparaît (ou disparaît) au sol. */
    record ZoneMarked(boolean added, int cellId, int size, int color) implements InGameResponse {
        @Override
        public String encode() {
            return "GDZ|" + (added ? '+' : '-') + cellId + ';' + size + ';' + color;
        }
    }

    /** GA;306;cible;sort,cellule,0,niveau,1,lanceur : la cible déclenche un piège. */
    record TrapTriggered(long targetId, int spellId, int cellId, int spellLevel, long casterId)
            implements InGameResponse {
        @Override
        public String encode() {
            return "GA;306;" + targetId + ';' + spellId + ',' + cellId + ",0," + spellLevel + ",1," + casterId;
        }
    }

    /**
     * GA;149;source;cible,apparence de base,nouvelle apparence,tours : la cible change d'apparence pour tant de
     * tours (de retour à celle de base : tours 0).
     */
    record AppearanceChanged(long sourceId, long targetId, int defaultGfxId, int gfxId, int turns)
            implements InGameResponse {
        @Override
        public String encode() {
            return "GA;149;" + sourceId + ';' + targetId + ',' + defaultGfxId + ',' + gfxId + ',' + turns;
        }
    }

    /**
     * GA;effet;source;cible,valeur : les PA (101 en moins, 111 en plus) ou PM (127 en moins, 128 en plus)
     * affichés de la cible changent, sans nouvel effet dans sa liste.
     */
    record PointsChanged(int effectId, long sourceId, long targetId, int value) implements InGameResponse {
        @Override
        public String encode() {
            return "GA;" + effectId + ';' + sourceId + ';' + targetId + ',' + value;
        }
    }

    /** GA;150;source;cible,tours : la cible devient invisible pour tant de tours (0 : de nouveau visible). */
    record Invisibility(long sourceId, long targetId, int turns) implements InGameResponse {
        @Override
        public String encode() {
            return "GA;150;" + sourceId + ';' + targetId + ',' + turns;
        }
    }

    /** GA;50;porteur;porté : le porteur soulève la cible. */
    record FighterCarried(long carrierId, long carriedId) implements InGameResponse {
        @Override
        public String encode() {
            return "GA;50;" + carrierId + ';' + carriedId;
        }
    }

    /** GA;51;porteur;cellule : le porteur jette celui qu'il porte sur cette cellule. */
    record FighterThrown(long carrierId, int cellId) implements InGameResponse {
        @Override
        public String encode() {
            return "GA;51;" + carrierId + ';' + cellId;
        }
    }

    /** GA;104;id;id : le combattant est taclé et reste sur place. */
    record FighterTackled(long fighterId) implements InGameResponse {
        @Override
        public String encode() {
            return "GA;104;" + fighterId + ';' + fighterId;
        }
    }

    /**
     * Gd : un challenge du combat. « numéro;cible montrée (1/0);cible;bonus d'expérience;bonus d'équipe;bonus de
     * butin;bonus d'équipe ». Le client affiche son nom et sa description d'après le lang.
     */
    record FightChallengeShown(int challengeId, OptionalLong targetId, int experienceBonus, int dropBonus)
            implements InGameResponse {

        public FightChallengeShown {
            Objects.requireNonNull(targetId, "targetId");
        }

        @Override
        public String encode() {
            return "Gd" + challengeId + ';' + (targetId.isPresent() ? '1' : '0') + ';'
                    + (targetId.isPresent() ? String.valueOf(targetId.getAsLong()) : "") + ';'
                    + experienceBonus + ";0;" + dropBonus + ";0";
        }
    }

    /**
     * Gd : un challenge de succès contre un gardien de donjon, comme dans le client Retro : « numéro;cible montrée
     * (1/0);cible;2;0;succès ». La catégorie 2 est celle des challenges de succès ; il n'a pas de bonus.
     */
    record FightTrialShown(int challengeId, OptionalLong targetId, int achievementId) implements InGameResponse {

        public FightTrialShown {
            Objects.requireNonNull(targetId, "targetId");
        }

        @Override
        public String encode() {
            return "Gd" + challengeId + ';' + (targetId.isPresent() ? '1' : '0') + ';'
                    + (targetId.isPresent() ? String.valueOf(targetId.getAsLong()) : "") + ";2;0;" + achievementId;
        }
    }

    /** GdOK (réussi) ou GdKO (raté) suivi du numéro du challenge. */
    record FightChallengeResolved(int challengeId, boolean succeeded) implements InGameResponse {
        @Override
        public String encode() {
            return (succeeded ? "GdOK" : "GdKO") + challengeId;
        }
    }

    /** Gf : un drapeau sur la cible d'un challenge ou sur une case montrée par un allié, « combattant|cellule ». */
    record ChallengeTargetShown(long fighterId, int cellId) implements InGameResponse {
        @Override
        public String encode() {
            return "Gf" + fighterId + '|' + cellId;
        }
    }

    /**
     * GE : tableau de fin de combat. En-tête « durée;bonus;tours|initiateur|0| », puis une entrée par combattant :
     * 2 (gagnant) ou 0 (perdant);id;nom;niveau;hors de combat;expérience du niveau;expérience;expérience du
     * niveau suivant;gains (expérience, guilde, monture, objets « modèle~quantité » séparés par des virgules,
     * kamas), puis l'apparence, le multiplicateur d'expérience (toujours 1) et 1 si son expérience est verrouillée.
     * Un monstre est nommé par son numéro. L'entrée 5 est ce qu'a récolté le percepteur de la carte.
     */
    record FightEnded(long durationMillis, int starBonus, int rounds, long initiatorId, List<FightResultLine> lines,
                      Optional<FightResultLine> harvest) implements InGameResponse {

        private static final char WINNER = '2';
        private static final char LOSER = '0';
        private static final char HARVESTER = '5';

        public FightEnded {
            lines = List.copyOf(lines);
            Objects.requireNonNull(harvest, "harvest");
        }

        /** Sans percepteur sur la carte. */
        public FightEnded(long durationMillis, int starBonus, int rounds, long initiatorId,
                          List<FightResultLine> lines) {
            this(durationMillis, starBonus, rounds, initiatorId, lines, Optional.empty());
        }

        @Override
        public String encode() {
            StringBuilder message = new StringBuilder("GE").append(durationMillis).append(';').append(starBonus)
                    .append(';').append(rounds).append('|')
                    .append(initiatorId).append("|0|");
            lines.forEach(line -> append(message, line.winner() ? WINNER : LOSER, line));
            harvest.ifPresent(line -> append(message, HARVESTER, line));
            return message.toString();
        }

        private static void append(StringBuilder message, char code, FightResultLine line) {
            message.append(code).append(';').append(line.id()).append(';')
                    .append(line.name()).append(';').append(line.level()).append(';')
                    .append(line.dead() ? '1' : '0').append(';').append(line.experienceFloor()).append(';')
                    .append(line.experience()).append(';').append(line.experienceCeiling());
            if (line.winner()) {
                message.append(';').append(line.experienceWon() > 0 ? String.valueOf(line.experienceWon()) : "")
                        .append(';')
                        .append(line.guildExperience() > 0 ? String.valueOf(line.guildExperience()) : "")
                        .append(';')
                        .append(line.mountExperience() > 0 ? String.valueOf(line.mountExperience()) : "")
                        .append(';').append(line.items()).append(';')
                        .append(line.kamasWon() > 0 ? String.valueOf(line.kamasWon()) : "");
            } else {
                message.append(";;;;;");
            }
            message.append(';').append(line.gfxId()).append(";1;").append(line.experienceLocked() ? '1' : '0')
                    .append('|');
        }

        /** @param items objets gagnés, « modèle~quantité » séparés par des virgules, vide sans objet */
        public record FightResultLine(boolean winner, long id, String name, int level, boolean dead,
                                      long experienceFloor, long experience, long experienceCeiling,
                                      long experienceWon, long guildExperience, long mountExperience,
                                      String items, long kamasWon,
                                      int gfxId, boolean experienceLocked) {
            public FightResultLine {
                Objects.requireNonNull(name, "name");
                Objects.requireNonNull(items, "items");
            }

            /** Sans rien pour la guilde. */
            public FightResultLine(boolean winner, long id, String name, int level, boolean dead,
                                   long experienceFloor, long experience, long experienceCeiling,
                                   long experienceWon, long mountExperience, String items, long kamasWon, int gfxId,
                                   boolean experienceLocked) {
                this(winner, id, name, level, dead, experienceFloor, experience, experienceCeiling, experienceWon,
                        0, mountExperience, items, kamasWon, gfxId, experienceLocked);
            }
        }
    }

    /**
     * GE d'une agression : en-tête « durée;bonus;tours|initiateur|1| », puis une entrée par combattant : 2 (gagnant) ou
     * 0 (perdant);id;nom;niveau;hors de combat;honneur du grade;honneur;honneur du grade suivant;honneur
     * gagné;grade;déshonneur;déshonneur gagné;objets;kamas;expérience du niveau;expérience;expérience du niveau
     * suivant;expérience gagnée;apparence;1;expérience verrouillée;alignement.
     */
    record AggressionEnded(long durationMillis, int rounds, long initiatorId, List<Line> lines)
            implements InGameResponse {

        public AggressionEnded {
            lines = List.copyOf(lines);
        }

        @Override
        public String encode() {
            StringBuilder message = new StringBuilder("GE").append(durationMillis).append(";0;").append(rounds)
                    .append('|').append(initiatorId).append("|1|");
            for (Line line : lines) {
                message.append(line.winner() ? '2' : '0').append(';').append(line.id()).append(';')
                        .append(line.name()).append(';').append(line.level()).append(';')
                        .append(line.dead() ? '1' : '0').append(';').append(line.honourFloor()).append(';')
                        .append(line.honour()).append(';').append(line.honourCeiling()).append(';')
                        .append(line.honourWon()).append(';').append(line.grade()).append(';')
                        .append(line.disgrace()).append(';').append(line.disgraceWon()).append(';')
                        .append(line.items()).append(';').append(line.kamasWon()).append(';')
                        .append(line.experienceFloor()).append(';').append(line.experience()).append(';')
                        .append(line.experienceCeiling()).append(';').append(line.experienceWon()).append(';')
                        .append(line.gfxId()).append(";1;")
                        .append(line.experienceLocked() ? '1' : '0').append(';').append(line.alignment()).append('|');
            }
            return message.toString();
        }

        /**
         * @param grade 0 pour un neutre, dont le client ne montre pas l'honneur
         * @param items objets gagnés, « modèle~quantité » séparés par des virgules
         */
        public record Line(boolean winner, long id, String name, int level, boolean dead, int honourFloor, int honour,
                           int honourCeiling, int honourWon, int grade, int disgrace, int disgraceWon,
                           String items, long kamasWon,
                           long experienceFloor, long experience, long experienceCeiling, long experienceWon,
                           int gfxId, boolean experienceLocked, int alignment) {
            public Line {
                Objects.requireNonNull(name, "name");
                Objects.requireNonNull(items, "items");
            }
        }
    }

    /** GV : le joueur quitte le combat avant la fin ; le client revient hors combat. */
    record FightLeft() implements InGameResponse {
        @Override
        public String encode() {
            return "GV";
        }
    }

    // ------------------------------------------------------------------ groupe

    /** PIK celui qui invite|invité : la fenêtre d'invitation s'ouvre chez les deux. */
    record PartyInvited(String inviterName, String invitedName) implements InGameResponse {
        @Override
        public String encode() {
            return "PIK" + inviterName + '|' + invitedName;
        }
    }

    /** PIE : l'invitation échoue (a : déjà en groupe, f : groupe complet, n : personne de ce nom). */
    record PartyInvitationFailed(Reason reason, String name) implements InGameResponse {

        public enum Reason { ALREADY_IN_PARTY, FULL, NOT_FOUND }

        @Override
        public String encode() {
            return switch (reason) {
                case ALREADY_IN_PARTY -> "PIEa";
                case FULL -> "PIEf";
                case NOT_FOUND -> "PIEn" + name;
            };
        }
    }

    /** PR : l'invitation est close. */
    record PartyInvitationClosed() implements InGameResponse {
        @Override
        public String encode() {
            return "PR";
        }
    }

    /** PCK chef : le joueur entre dans un groupe. */
    record PartyCreated(String leaderName) implements InGameResponse {
        @Override
        public String encode() {
            return "PCK" + leaderName;
        }
    }

    /** PL identifiant : le chef du groupe. */
    record PartyLeader(long leaderId) implements InGameResponse {
        @Override
        public String encode() {
            return "PL" + leaderId;
        }
    }

    /** PM+ membre|membre… : des membres arrivent dans le groupe. */
    record PartyMembersAdded(List<PartyMemberView> members) implements InGameResponse {
        public PartyMembersAdded {
            members = List.copyOf(members);
        }

        @Override
        public String encode() {
            StringBuilder packet = new StringBuilder("PM+");
            for (int i = 0; i < members.size(); i++) {
                if (i > 0) {
                    packet.append('|');
                }
                packet.append(members.get(i).encode());
            }
            return packet.toString();
        }
    }

    /** PM~ membre : la vie, le niveau ou l'allure d'un membre du groupe a changé. */
    record PartyMemberChanged(PartyMemberView member) implements InGameResponse {
        @Override
        public String encode() {
            return "PM~" + member.encode();
        }
    }

    /** PFK, suivi de l'identifiant du membre que le joueur suit ; seul, il ne suit plus personne. */
    record PartyMemberFollowed(OptionalLong memberId) implements InGameResponse {
        @Override
        public String encode() {
            return memberId.isPresent() ? "PFK" + memberId.getAsLong() : "PFK";
        }
    }

    /** TC scénario|version : le client joue ce scénario (« data/tutorials/scénario_version.swf »), puis répond TV. */
    record ScenarioStarted(int scenarioId) implements InGameResponse {

        /** Version des scénarios livrés avec le client 1.29.1. */
        private static final String VERSION = "7001010000";

        @Override
        public String encode() {
            return "TC" + scenarioId + '|' + VERSION;
        }
    }

    /** TT astuce : une bulle s'affiche, si le joueur ne l'a jamais vue et n'a pas coupé les astuces. */
    record TipShown(Tip tip) implements InGameResponse {
        @Override
        public String encode() {
            return "TT" + tip.id();
        }
    }

    /** SF+ : la fenêtre « Oublier un sort » s'ouvre ; le client y montre les sorts de sa classe au-dessus du niveau 1. */
    record SpellForgettingOpened() implements InGameResponse {
        @Override
        public String encode() {
            return "SF+";
        }
    }

    /** IC x|y : la boussole montre cette carte ; IC| : elle ne montre plus rien. */
    record CompassPointed(Optional<MapPoint> target) implements InGameResponse {
        @Override
        public String encode() {
            return target.map(point -> "IC" + point.x() + '|' + point.y()).orElse("IC|");
        }
    }

    /** Coordonnées d'une carte du monde. */
    record MapPoint(int x, int y) {
    }

    /** IH x;y;carte;2;identifiant;nom|… : où sont les membres du groupe, sur la carte du monde. */
    record PartyLocated(List<MemberLocation> members) implements InGameResponse {

        /** Repères du groupe, par opposition à ceux d'un phénix ou d'une quête. */
        private static final int PARTY_MARK = 2;

        public PartyLocated {
            members = List.copyOf(members);
        }

        @Override
        public String encode() {
            return members.stream().map(member -> String.valueOf(member.point().x()) + ';' + member.point().y() + ';'
                            + member.mapId() + ';' + PARTY_MARK + ';' + member.id() + ';' + member.name())
                    .collect(Collectors.joining("|", "IH", ""));
        }
    }

    record MemberLocation(long id, String name, int mapId, MapPoint point) {
    }

    /** PM- identifiant : un membre quitte le groupe. */
    record PartyMemberRemoved(long memberId) implements InGameResponse {
        @Override
        public String encode() {
            return "PM-" + memberId;
        }
    }

    /** PV, ou PV suivi de l'identifiant du chef qui l'exclut : le joueur n'est plus dans le groupe. */
    record PartyLeft(OptionalLong kickerId) implements InGameResponse {
        @Override
        public String encode() {
            return kickerId.isPresent() ? "PV" + kickerId.getAsLong() : "PV";
        }
    }

    /**
     * Un membre du groupe : id;nom;apparence;couleur1;couleur2;couleur3;objets portés;vie,vie max;niveau;initiative;
     * prospection;alignement.
     */
    record PartyMemberView(long id, String name, int gfxId, int primaryColor, int secondaryColor, int tertiaryColor,
                           ItemView.Accessories accessories, int life, int maxLife, int level, int initiative,
                           int prospection) {

        private static final int NEUTRAL = 0;

        public String encode() {
            return String.valueOf(id) + ';' + name + ';' + gfxId
                    + ';' + CharacterSummary.color(primaryColor)
                    + ';' + CharacterSummary.color(secondaryColor)
                    + ';' + CharacterSummary.color(tertiaryColor)
                    + ';' + accessories.encode()
                    + ';' + life + ',' + maxLife
                    + ';' + level + ';' + initiative + ';' + prospection + ';' + NEUTRAL;
        }
    }

    // ------------------------------------------------------------------ combats visibles sur la carte

    /**
     * Gc+combat;type|meneur;cellule;genre;alignement|… : les épées d'un combat sur la carte, une par équipe (genre 0 pour
     * des joueurs, 1 pour des monstres, 3 pour un percepteur).
     */
    record FightFlagShown(int fightId, int fightType, List<Flag> flags) implements InGameResponse {

        private static final int NO_ALIGNMENT = -1;

        public FightFlagShown {
            flags = List.copyOf(flags);
        }

        /** Qui se bat sous ces épées, avec son numéro pour le client. */
        public enum Side {
            PLAYERS(0),
            MONSTERS(1),
            TAX_COLLECTOR(3);

            private final int code;

            Side(int code) {
                this.code = code;
            }
        }

        /** @param alignment camp de l'équipe dans une agression ; vide sinon */
        public record Flag(long leaderId, int cellId, Side side, OptionalInt alignment) {
        }

        @Override
        public String encode() {
            StringBuilder packet = new StringBuilder("Gc+").append(fightId).append(';').append(fightType);
            for (Flag flag : flags) {
                packet.append('|').append(flag.leaderId()).append(';').append(flag.cellId()).append(';')
                        .append(flag.side().code).append(';').append(flag.alignment().orElse(NO_ALIGNMENT));
            }
            return packet.toString();
        }
    }

    /** Gc-combat : le combat a commencé ou s'est terminé, ses épées disparaissent. */
    record FightFlagRemoved(int fightId) implements InGameResponse {
        @Override
        public String encode() {
            return "Gc-" + fightId;
        }
    }

    /** Gt meneur|+id;nom;niveau|-id… : qui est dans une équipe (survol des épées). */
    record FightTeamChanged(long leaderId, List<Member> added, List<Long> removed) implements InGameResponse {

        public FightTeamChanged {
            added = List.copyOf(added);
            removed = List.copyOf(removed);
        }

        /** @param name le nom d'un joueur, l'identifiant du modèle pour un monstre */
        public record Member(long id, String name, int level) {
        }

        @Override
        public String encode() {
            StringBuilder packet = new StringBuilder("Gt").append(leaderId);
            added.forEach(member -> packet.append("|+").append(member.id()).append(';').append(member.name())
                    .append(';').append(member.level()));
            removed.forEach(id -> packet.append("|-").append(id));
            return packet.toString();
        }
    }

    /**
     * GA&lt;action&gt;;501;&lt;id&gt;;&lt;cellule&gt;,&lt;durée&gt;[,&lt;animation&gt;] : un personnage se sert
     * d'un objet du décor ; il se tourne vers l'objet et s'anime pendant la durée (en millisecondes). Sans
     * animation, le client joue celle de l'outil que porte le personnage (récoltes).
     */
    record InteractiveObjectUsed(int actionId, long actorId, int cellId, int durationMillis, OptionalInt animation)
            implements InGameResponse {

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

    /** OT&lt;métier&gt; : le métier que le joueur exerce, celui de l'outil qu'il porte ; OT seul : aucun. */
    record CurrentJob(OptionalInt jobId) implements InGameResponse {
        public CurrentJob {
            Objects.requireNonNull(jobId, "jobId");
        }

        @Override
        public String encode() {
            return jobId.isPresent() ? "OT" + jobId.getAsInt() : "OT";
        }
    }

    /** IQ&lt;id&gt;|&lt;quantité&gt; : le nombre d'exemplaires récoltés, au-dessus de la tête du personnage. */
    record HarvestedQuantity(long actorId, int quantity) implements InGameResponse {
        @Override
        public String encode() {
            return "IQ" + actorId + '|' + quantity;
        }
    }

    /**
     * GA0;228;acteur;cellule,fichier,11,8,taille : le personnage lance une fée d'artifice. Le client joue le
     * fichier clips/spells/fichier.swf sur la cellule (affichage 11) pendant que le lanceur prend la pose anim8.
     */
    record FireworkLaunched(long actorId, int cellId, int gfx, int size) implements InGameResponse {
        @Override
        public String encode() {
            return "GA0;228;" + actorId + ';' + cellId + ',' + gfx + ",11,8," + size;
        }
    }

    /** GDCcellule;données;1|… : ces cellules se traversent désormais, ou ne se traversent plus, sans changer de dessin. */
    record PassagesChanged(List<Integer> cellIds, boolean open) implements InGameResponse {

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
    record InteractiveObjectFrames(List<Frame> frames) implements InGameResponse {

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

    /**
     * JS|métier;compétence~a~b~0~c,…|… : les compétences de chaque métier, pour le livre des métiers et les
     * objets interactifs. Récolte : a et b les exemplaires récoltés au moins et au plus, c la durée en
     * millisecondes. Atelier : a les cases de la fenêtre de fabrication, b 0, c la chance de réussite en
     * remplissant toutes les cases.
     */
    record JobSkills(List<KnownJob> jobs) implements InGameResponse {

        public JobSkills {
            jobs = List.copyOf(jobs);
        }

        public record KnownJob(int jobId, List<Skill> skills) {
            public KnownJob {
                skills = List.copyOf(skills);
            }
        }

        public record Skill(int skillId, int first, int second, int third) {
        }

        @Override
        public String encode() {
            StringBuilder packet = new StringBuilder("JS");
            for (KnownJob job : jobs) {
                packet.append('|').append(job.jobId()).append(';');
                for (int index = 0; index < job.skills().size(); index++) {
                    Skill skill = job.skills().get(index);
                    packet.append(index == 0 ? "" : ",").append(skill.skillId()).append('~').append(skill.first())
                            .append('~').append(skill.second()).append("~0~").append(skill.third());
                }
            }
            return packet.toString();
        }
    }

    /** JX|métier;niveau;xp du niveau;xp;xp du niveau suivant;|… : niveau et expérience de chaque métier. */
    record JobExperience(List<Progress> jobs) implements InGameResponse {

        public JobExperience {
            jobs = List.copyOf(jobs);
        }

        public record Progress(int jobId, int level, long floor, long experience, long ceiling) {
        }

        @Override
        public String encode() {
            StringBuilder packet = new StringBuilder("JX");
            jobs.forEach(job -> packet.append('|').append(job.jobId()).append(';').append(job.level()).append(';')
                    .append(job.floor()).append(';').append(job.experience()).append(';').append(job.ceiling())
                    .append(';'));
            return packet.toString();
        }
    }

    /**
     * JO&lt;place&gt;|options|cases minimales : options d'artisan d'un métier, désigné par sa place dans le livre
     * des métiers.
     */
    record JobOptions(int index, int options, int minSlots) implements InGameResponse {
        @Override
        public String encode() {
            return "JO" + index + '|' + options + '|' + minSlots;
        }
    }

    /** JN&lt;métier&gt;|niveau : fenêtre « Ton métier %1 passe niveau %2. ». */
    record JobLevelReached(int jobId, int level) implements InGameResponse {
        @Override
        public String encode() {
            return "JN" + jobId + '|' + level;
        }
    }

    /** JR&lt;métier&gt; : le métier est retiré du livre (« Tu as désappris le métier %1. »). */
    record JobRemoved(int jobId) implements InGameResponse {
        @Override
        public String encode() {
            return "JR" + jobId;
        }
    }
}
