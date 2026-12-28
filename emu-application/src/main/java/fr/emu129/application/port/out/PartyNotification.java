package fr.emu129.application.port.out;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalLong;

import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.item.Accessories;
import fr.emu129.domain.world.MapCoordinates;

/** Le groupe, sa boussole et le mariage. */
public sealed interface PartyNotification extends GameNotification {

    /** Une invitation dans un groupe, vue par celui qui invite et par l'invité. */
    record PartyInvited(String inviterName, String invitedName) implements PartyNotification {
    }

    /** L'invitation est refusée, annulée ou acceptée : la fenêtre se ferme. */
    record PartyInvitationClosed() implements PartyNotification {
    }

    /** Le joueur entre dans un groupe : son chef, puis tous les membres. */
    record PartyJoined(String leaderName, long leaderId, List<PartyMember> members) implements PartyNotification {
        public PartyJoined {
            members = List.copyOf(members);
        }
    }

    /** Un nouveau membre arrive dans le groupe. */
    record PartyMemberJoined(PartyMember member) implements PartyNotification {
    }

    /** Un membre quitte le groupe. */
    record PartyMemberLeft(long memberId) implements PartyNotification {
    }

    /** La vie, le niveau ou l'allure d'un membre du groupe a changé. */
    record PartyMemberChanged(PartyMember member) implements PartyNotification {
        public PartyMemberChanged {
            Objects.requireNonNull(member, "member");
        }
    }

    /** La boussole du joueur suit un membre du groupe ; vide quand il arrête de suivre. */
    record PartyMemberFollowed(OptionalLong memberId, Optional<MapCoordinates> position) implements PartyNotification {
        public PartyMemberFollowed {
            Objects.requireNonNull(memberId, "memberId");
            Objects.requireNonNull(position, "position");
        }
    }

    /** Le membre du groupe que le joueur suit est arrivé sur une autre carte. */
    record FollowedMemberMoved(MapCoordinates position) implements PartyNotification {
        public FollowedMemberMoved {
            Objects.requireNonNull(position, "position");
        }
    }

    /** La boussole du joueur ne montre plus rien. */
    record CompassCleared() implements PartyNotification {
    }

    /** Devant toute la carte, le prêtre demande à un personnage s'il veut épouser l'autre ; lui seul peut répondre. */
    record MarriageAsked(long askedId, long otherId, int priestActorId) implements PartyNotification {
    }

    /** Devant toute la carte, le prêtre déclare deux personnages mariés, ou renonce à les marier. */
    record MarriageConcluded(long firstId, long secondId, int priestActorId, boolean married)
            implements PartyNotification {
    }

    /** Le mariage du joueur est défait. */
    record Divorced(String formerSpouse) implements PartyNotification {
        public Divorced {
            Objects.requireNonNull(formerSpouse, "formerSpouse");
        }
    }

    /** Un personnage indique un lieu : la boussole du joueur le montre. */
    record CompassPointed(MapCoordinates position) implements PartyNotification {
        public CompassPointed {
            Objects.requireNonNull(position, "position");
        }
    }

    /** Où sont les membres du groupe du joueur. */
    record PartyLocated(List<MemberLocation> members) implements PartyNotification {
        public PartyLocated {
            members = List.copyOf(members);
        }
    }

    record MemberLocation(long id, String name, int mapId, MapCoordinates position) {
        public MemberLocation {
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(position, "position");
        }
    }

    /** Le groupe a un nouveau chef. */
    record PartyLeaderChanged(long leaderId) implements PartyNotification {
    }

    /** Le joueur n'est plus dans le groupe : parti, exclu par le chef ({@code kickerId}) ou groupe dissous. */
    record PartyLeft(OptionalLong kickerId) implements PartyNotification {
    }

    /** Ce que le groupe montre d'un membre. */
    record PartyMember(PlayerCharacter character, Accessories accessories, int life, int maxLife, int initiative,
                       int prospection) {
        public PartyMember {
            Objects.requireNonNull(character, "character");
            Objects.requireNonNull(accessories, "accessories");
        }
    }
}
