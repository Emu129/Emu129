package fr.emu129.protocol.outgoing;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.stream.Collectors;

import fr.emu129.protocol.incoming.GameRequest;

/** Les liens entre joueurs : amis, ennemis, émotes, smileys et mariage. */
public sealed interface SocialResponse extends ServerMessage {

    /** eL : émoticônes débloquées (masque de bits), puis émoticône active. */
    record EmoteList(long unlocked, int active) implements SocialResponse {
        @Override
        public String encode() {
            return "eL" + unlocked + '|' + active;
        }
    }

    /** eA : annonce une attitude tout juste apprise ; le client relit la liste reçue juste avant. */
    record EmoteLearned(int emoteId) implements SocialResponse {
        @Override
        public String encode() {
            return "eA" + emoteId;
        }
    }

    /** FO : être prévenu quand un ami se connecte. */
    record FriendConnectionAlerts(boolean enabled) implements SocialResponse {
        @Override
        public String encode() {
            return "FO" + (enabled ? '+' : '-');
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
    record ContactList(GameRequest.ContactListKind kind, List<ContactEntry> contacts) implements SocialResponse {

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
    record ContactAdded(GameRequest.ContactListKind kind, ContactEntry contact) implements SocialResponse {
        @Override
        public String encode() {
            return prefix(kind) + "AK" + contact.encode();
        }
    }

    /**
     * FAE ou iAE suivi de la raison : f (introuvable), y (soi-même), a (déjà dans la liste), m (liste pleine).
     */
    record ContactNotAdded(GameRequest.ContactListKind kind, char reason) implements SocialResponse {
        @Override
        public String encode() {
            return prefix(kind) + "AE" + reason;
        }
    }

    /** FDK ou iDK : retiré ; FDEf ou iDEf : pas dans la liste. */
    record ContactRemoved(GameRequest.ContactListKind kind, boolean removed) implements SocialResponse {
        @Override
        public String encode() {
            return prefix(kind) + (removed ? "DK" : "DEf");
        }
    }

    /** eUK acteur|attitude : le personnage joue l'attitude ; sans attitude, il reprend sa pose normale. */
    record EmotePlayed(long actorId, OptionalInt emoteId) implements SocialResponse {
        @Override
        public String encode() {
            return "eUK" + actorId + "|" + (emoteId.isPresent() ? String.valueOf(emoteId.getAsInt()) : "");
        }
    }

    /** eUE : attitude refusée. */
    record EmoteRefused() implements SocialResponse {
        @Override
        public String encode() {
            return "eUE";
        }
    }

    /** cS acteur|smiley : un smiley apparaît au-dessus du personnage. */
    record SmileyShown(long actorId, int smileyId) implements SocialResponse {
        @Override
        public String encode() {
            return "cS" + actorId + "|" + smileyId;
        }
    }

    private static String prefix(GameRequest.ContactListKind kind) {
        return kind == GameRequest.ContactListKind.FRIENDS ? "F" : "i";
    }

    /** GA;617;fiancé;fiancé,l'autre,prêtre : le prêtre demande au fiancé s'il veut épouser l'autre. */
    record MarriageAsked(long askedId, long otherId, int priestActorId) implements SocialResponse {
        @Override
        public String encode() {
            return "GA;617;" + askedId + ';' + askedId + ',' + otherId + ',' + priestActorId;
        }
    }

    /** GA;618;fiancé;fiancé,l'autre,prêtre (mariés) ou GA;619;… (l'un des deux a dit non). */
    record MarriageConcluded(long firstId, long secondId, int priestActorId, boolean married)
            implements SocialResponse {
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
                  boolean fighting, boolean followed) implements SocialResponse {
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
}
