package fr.emu129.application.service.mount;

import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.out.MountMessage;
import fr.emu129.application.port.out.OwnedParkRepository;
import fr.emu129.application.service.guild.GuildDirectory;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.guild.GuildMember;
import fr.emu129.domain.guild.GuildRight;
import fr.emu129.domain.mount.MountPark;
import fr.emu129.domain.mount.OwnedPark;

/** Ce que chacun peut faire dans un enclos : tout le monde se sert des publics, la guilde du sien selon ses droits. */
public final class ParkAccess {

    private final OwnedParkRepository owned;
    private final GuildDirectory guilds;

    public ParkAccess(OwnedParkRepository owned, GuildDirectory guilds) {
        this.owned = Objects.requireNonNull(owned, "owned");
        this.guilds = Objects.requireNonNull(guilds, "guilds");
    }

    /** Il peut ouvrir l'étable de cet enclos et y laisser ses dragodindes en liberté. */
    boolean opensTo(CharacterId characterId, MountPark park) {
        return refusal(characterId, park).isEmpty();
    }

    /** Pourquoi l'étable de cet enclos ne s'ouvre pas pour lui ; vide si elle s'ouvre. */
    Optional<MountMessage> refusal(CharacterId characterId, MountPark park) {
        if (park.isPublic()) {
            return Optional.empty();
        }
        Optional<GuildMember> member = memberOf(characterId, park);
        if (member.isEmpty()) {
            return Optional.of(MountMessage.WRONG_GUILD);
        }
        return member.get().can(GuildRight.USE_MOUNT_PARKS) ? Optional.empty()
                : Optional.of(MountMessage.MISSING_RIGHT);
    }

    /** Pourquoi il ne peut ni poser ni reprendre d'objet dans cet enclos de guilde. */
    Optional<MountMessage> arrangingRefusal(CharacterId characterId, MountPark park) {
        Optional<GuildMember> member = memberOf(characterId, park);
        if (member.isEmpty()) {
            return Optional.of(MountMessage.PARK_NOT_YOURS);
        }
        return member.get().can(GuildRight.ARRANGE_MOUNT_PARKS) ? Optional.empty()
                : Optional.of(MountMessage.MISSING_RIGHT);
    }

    /** Il s'occupe aussi des dragodindes que les autres y ont laissées en liberté. */
    boolean managesOthersIn(CharacterId characterId, MountPark park) {
        return memberOf(characterId, park).filter(member -> member.can(GuildRight.MANAGE_OTHER_MOUNTS)).isPresent();
    }

    /** Ce qu'il est dans la guilde qui possède l'enclos ; vide s'il n'en est pas, ou si l'enclos n'est à personne. */
    private Optional<GuildMember> memberOf(CharacterId characterId, MountPark park) {
        return owned.find(park.mapId()).map(OwnedPark::guildId)
                .flatMap(guild -> guilds.membershipOf(characterId)
                        .filter(membership -> membership.guild().id().equals(guild)))
                .map(GuildDirectory.Membership::member);
    }
}
