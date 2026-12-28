package fr.emu129.network.game;

import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;

import fr.emu129.application.port.in.guild.GuildMemberSheet;
import fr.emu129.application.port.in.guild.GuildSheet;
import fr.emu129.application.port.in.house.GuildHouseUseCase;
import fr.emu129.application.port.in.mount.GuildParkUseCase;
import fr.emu129.application.port.out.GuildEvent;
import fr.emu129.application.port.out.ParkedMount;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.guild.GuildBoosts;
import fr.emu129.domain.guild.GuildCharacteristic;
import fr.emu129.domain.guild.GuildEstate;
import fr.emu129.domain.guild.GuildIdentity;
import fr.emu129.domain.guild.GuildText;
import fr.emu129.domain.guild.TaxCollector;
import fr.emu129.domain.mount.Mount;
import fr.emu129.protocol.outgoing.ChatResponse;
import fr.emu129.protocol.outgoing.GuildBadge;
import fr.emu129.protocol.outgoing.GuildResponse;
import fr.emu129.protocol.outgoing.ServerMessage;

/** Traduit les guildes du domaine en messages du protocole. */
final class GuildMapper {

    /** ERROR_4 : « Tu ne possèdes pas l'objet nécessaire. » */
    static final String ITEM_MISSING_MESSAGE_ID = "14";
    /** ERROR_199 : « Ton meneur a quitté la guilde %2, et c'est %1 qui a été désigné pour le remplacer. » */
    static final String LEADER_REPLACED_MESSAGE_ID = "1199";
    private static final int NEUTRAL = 0;

    private GuildMapper() {
    }

    static List<ServerMessage> toMessages(GuildEvent event) {
        return switch (event) {
            case GuildEvent.EstatesOpened opened ->
                    List.of(new GuildResponse.EstatesOpened(opened.estate() == GuildEstate.MOUNT_PARKS));
            case GuildEvent.CreationOpened opened -> List.of(new GuildResponse.CreationOpened());
            case GuildEvent.CreationItemMissing missing ->
                    List.of(new ChatResponse.InfoMessage(ITEM_MISSING_MESSAGE_ID, ""));
            case GuildEvent.AlreadyInGuild already -> List.of(new GuildResponse.CreationRefused(
                    GuildResponse.CreationRefused.Reason.ALREADY_IN_GUILD));
            case GuildEvent.MembershipShown shown ->
                    List.of(new GuildResponse.Membership(toBadge(shown.guild()), shown.rights().mask()));
            case GuildEvent.RanksRenamed renamed -> renamed.names().isEmpty() ? List.of()
                    : List.of(new GuildResponse.RankNames(renamed.names()));
            case GuildEvent.InvitationSent sent -> List.of(new GuildResponse.InvitationSent(sent.invitedName()));
            case GuildEvent.InvitationReceived received -> List.of(new GuildResponse.InvitationReceived(
                    received.inviterId(), received.inviterName(), received.guildName()));
            case GuildEvent.InvitationAccepted accepted ->
                    List.of(new GuildResponse.InvitationAccepted(accepted.invitedName()));
            case GuildEvent.InvitationRefused refused ->
                    List.of(new GuildResponse.InvitationRefused(refused.invitedName()));
            case GuildEvent.InvitationClosed closed -> List.of(new GuildResponse.InvitationClosed());
            case GuildEvent.Welcomed welcomed -> List.of(new GuildResponse.Welcomed());
            case GuildEvent.MemberChanged changed ->
                    List.of(new GuildResponse.Members(List.of(toMember(changed.member()))));
            case GuildEvent.MemberGone gone -> List.of(new GuildResponse.MemberRemoved(gone.characterId()));
            case GuildEvent.Banished banished -> List.of(new GuildResponse.Banished(banished.authorName()));
            case GuildEvent.LeaderReplaced replaced -> List.of(new ChatResponse.InfoMessage(
                    LEADER_REPLACED_MESSAGE_ID, replaced.leaderName() + "~" + replaced.guildName()));
            case GuildEvent.TaxCollectorListed listed ->
                    TaxCollectorMapper.listed(listed.count(), List.of(listed.sheet()));
            case GuildEvent.TaxCollectorUnlisted unlisted -> List.of(new GuildResponse.TaxCollectorUnlisted(
                    TaxCollectorMapper.toCount(unlisted.count()), unlisted.id().value()));
            case GuildEvent.DefenderEnrolled enrolled ->
                    List.of(TaxCollectorMapper.toDefender(enrolled.id(), enrolled.defender()));
            case GuildEvent.DefenderGone gone ->
                    List.of(new GuildResponse.DefenderGone(gone.id().value(), gone.defenderId().value()));
            case GuildEvent.AttackerJoined joined ->
                    List.of(TaxCollectorMapper.toAttacker(joined.id(), joined.attacker()));
            case GuildEvent.AttackerGone gone ->
                    List.of(new GuildResponse.AttackerGone(gone.id().value(), gone.attackerId().value()));
            case GuildEvent.TaxCollectorMoved moved -> List.of(new GuildResponse.TaxCollectorMoved(moved.hired(),
                    TaxCollectorMapper.toPlace(moved.name(), moved.place()), moved.memberName()));
            case GuildEvent.TaxCollectorCollected collected -> List.of(new GuildResponse.TaxCollectorCollected(
                    TaxCollectorMapper.toPlace(collected.name(), collected.place()), collected.memberName(),
                    collected.experience(), collected.items(), collected.kamas()));
            case GuildEvent.TaxCollectorAlert alert -> List.of(new GuildResponse.TaxCollectorAlert(
                    TaxCollectorMapper.toFate(alert.fate()), TaxCollectorMapper.toPlace(alert.name(), alert.place())));
        };
    }

    static GuildBadge toBadge(GuildIdentity guild) {
        return new GuildBadge(guild.name().value(), guild.emblem().background(), guild.emblem().backgroundColor(),
                guild.emblem().symbol(), guild.emblem().symbolColor());
    }

    static GuildResponse.General toGeneral(GuildSheet sheet) {
        GuildText note = sheet.guild().note();
        return new GuildResponse.General(sheet.valid(), sheet.level(), sheet.experienceFloor(),
                sheet.guild().experience(), sheet.experienceCeiling(), note.writtenAt().toEpochMilli(),
                note.author(), note.text());
    }

    static GuildResponse.Information toInformation(GuildSheet sheet) {
        GuildText information = sheet.guild().information();
        return new GuildResponse.Information(information.writtenAt().toEpochMilli(), information.author(),
                information.text());
    }

    static GuildResponse toBoosts(GuildSheet sheet) {
        if (!sheet.valid()) {
            return new GuildResponse.TabUnavailable(GuildResponse.TabUnavailable.Tab.BOOSTS);
        }
        GuildBoosts boosts = sheet.guild().boosts();
        return new GuildResponse.Boosts(TaxCollector.LIFE_PER_LEVEL * sheet.level(), sheet.level(),
                boosts.valueOf(GuildCharacteristic.PODS), boosts.valueOf(GuildCharacteristic.PROSPECTING),
                boosts.valueOf(GuildCharacteristic.WISDOM), boosts.valueOf(GuildCharacteristic.TAX_COLLECTORS),
                sheet.boostPoints(), GuildBoosts.SPELLS.stream()
                        .collect(Collectors.toMap(Function.identity(), boosts::levelOf)));
    }

    /** @param viewer le client met à part ses propres dragodindes */
    static GuildResponse.MountParks toMountParks(int maximum, List<GuildParkUseCase.GuildPark> parks,
                                                 CharacterId viewer) {
        return new GuildResponse.MountParks(maximum, parks.stream()
                .map(owned -> new GuildResponse.MountParks.Park(owned.park().mapId(), owned.park().size(),
                        owned.laidObjects(), owned.park().maxLaidObjects(),
                        owned.mounts().stream().map(parked -> toParkedMount(parked, viewer)).toList()))
                .toList());
    }

    private static GuildResponse.MountParks.ParkedMount toParkedMount(ParkedMount parked, CharacterId viewer) {
        Mount mount = parked.mount();
        return new GuildResponse.MountParks.ParkedMount(mount.model().id(), mount.name(),
                mount.owner().equals(viewer), parked.ownerName(), mount.gender().id());
    }

    static GuildResponse.Houses toHouses(List<GuildHouseUseCase.GuildHouse> houses) {
        return new GuildResponse.Houses(houses.stream().map(house -> new GuildResponse.Houses.House(house.houseId(),
                house.ownerName(), house.coordinates().x(), house.coordinates().y(), house.workshopSkills(),
                house.rights().mask())).toList());
    }

    static GuildResponse.MemberView toMember(GuildMemberSheet sheet) {
        PlayerCharacter character = sheet.character();
        return new GuildResponse.MemberView(character.id().value(), character.name().value(),
                character.level().value(), character.skin(), sheet.member().rank(),
                sheet.member().experienceGiven(), sheet.member().experiencePercent(), sheet.member().rights().mask(),
                switch (sheet.presence()) {
                    case OFFLINE -> 0;
                    case ONLINE -> 1;
                    case FIGHTING -> 2;
                }, NEUTRAL, sheet.hoursAway(), InGameMapper.rgb(character.colors().primary()),
                InGameMapper.rgb(character.colors().secondary()), InGameMapper.rgb(character.colors().tertiary()),
                InGameMapper.toAccessories(sheet.accessories()), sheet.achievementScore());
    }
}
