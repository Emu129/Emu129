package fr.emu129.protocol.outgoing;

import java.util.List;
import java.util.OptionalLong;
import java.util.stream.Collectors;

/** Le groupe de joueurs. */
public sealed interface PartyResponse extends ServerMessage {

    /** PIK celui qui invite|invité : la fenêtre d'invitation s'ouvre chez les deux. */
    record PartyInvited(String inviterName, String invitedName) implements PartyResponse {
        @Override
        public String encode() {
            return "PIK" + inviterName + '|' + invitedName;
        }
    }

    /** PIE : l'invitation échoue (a : déjà en groupe, f : groupe complet, n : personne de ce nom). */
    record PartyInvitationFailed(Reason reason, String name) implements PartyResponse {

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
    record PartyInvitationClosed() implements PartyResponse {
        @Override
        public String encode() {
            return "PR";
        }
    }

    /** PCK chef : le joueur entre dans un groupe. */
    record PartyCreated(String leaderName) implements PartyResponse {
        @Override
        public String encode() {
            return "PCK" + leaderName;
        }
    }

    /** PL identifiant : le chef du groupe. */
    record PartyLeader(long leaderId) implements PartyResponse {
        @Override
        public String encode() {
            return "PL" + leaderId;
        }
    }

    /** PM+ membre|membre… : des membres arrivent dans le groupe. */
    record PartyMembersAdded(List<PartyMemberView> members) implements PartyResponse {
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
    record PartyMemberChanged(PartyMemberView member) implements PartyResponse {
        @Override
        public String encode() {
            return "PM~" + member.encode();
        }
    }

    /** PFK, suivi de l'identifiant du membre que le joueur suit ; seul, il ne suit plus personne. */
    record PartyMemberFollowed(OptionalLong memberId) implements PartyResponse {
        @Override
        public String encode() {
            return memberId.isPresent() ? "PFK" + memberId.getAsLong() : "PFK";
        }
    }

    /** IH x;y;carte;2;identifiant;nom|… : où sont les membres du groupe, sur la carte du monde. */
    record PartyLocated(List<MemberLocation> members) implements PartyResponse {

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

    record MemberLocation(long id, String name, int mapId, MapResponse.MapPoint point) {
    }

    /** PM- identifiant : un membre quitte le groupe. */
    record PartyMemberRemoved(long memberId) implements PartyResponse {
        @Override
        public String encode() {
            return "PM-" + memberId;
        }
    }

    /** PV, ou PV suivi de l'identifiant du chef qui l'exclut : le joueur n'est plus dans le groupe. */
    record PartyLeft(OptionalLong kickerId) implements PartyResponse {
        @Override
        public String encode() {
            return kickerId.isPresent() ? "PV" + kickerId.getAsLong() : "PV";
        }
    }

    /**
     * Un membre du groupe : id;nom;apparence;couleur1;couleur2;couleur3;objets portés;vie,vie max;niveau;initiative;
     * prospection;alignement. Le client lit ici les couleurs en décimal (Number), pas en hexadécimal comme dans GM :
     * « ff0000 » y donne un personnage tout noir.
     */
    record PartyMemberView(long id, String name, int gfxId, int primaryColor, int secondaryColor, int tertiaryColor,
                           ItemView.Accessories accessories, int life, int maxLife, int level, int initiative,
                           int prospection) {

        private static final int NEUTRAL = 0;

        public String encode() {
            return String.valueOf(id) + ';' + name + ';' + gfxId
                    + ';' + primaryColor
                    + ';' + secondaryColor
                    + ';' + tertiaryColor
                    + ';' + accessories.encode()
                    + ';' + life + ',' + maxLife
                    + ';' + level + ';' + initiative + ';' + prospection + ';' + NEUTRAL;
        }
    }
}
