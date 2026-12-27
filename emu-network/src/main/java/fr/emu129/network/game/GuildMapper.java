package fr.emu129.network.game;

import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;

import fr.emu129.application.port.in.guild.GuildMemberSheet;
import fr.emu129.application.port.in.guild.GuildSheet;
import fr.emu129.application.port.out.GuildEvent;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.guild.Guild;
import fr.emu129.domain.guild.GuildBoosts;
import fr.emu129.domain.guild.GuildCharacteristic;
import fr.emu129.domain.guild.GuildIdentity;
import fr.emu129.domain.guild.GuildText;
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
    /** Un percepteur a cent points de vie par niveau de la guilde. */
    private static final int LIFE_PER_LEVEL = 100;

    private GuildMapper() {
    }

    static List<ServerMessage> toMessages(GuildEvent event) {
        return switch (event) {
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
        return new GuildResponse.Boosts(LIFE_PER_LEVEL * sheet.level(), sheet.level(),
                boosts.valueOf(GuildCharacteristic.PODS), boosts.valueOf(GuildCharacteristic.PROSPECTING),
                boosts.valueOf(GuildCharacteristic.WISDOM), boosts.valueOf(GuildCharacteristic.TAX_COLLECTORS),
                sheet.boostPoints(), GuildBoosts.SPELLS.stream()
                        .collect(Collectors.toMap(Function.identity(), boosts::levelOf)));
    }

    static GuildResponse toTaxCollectors(GuildSheet sheet) {
        return sheet.valid()
                ? new GuildResponse.TaxCollectors(0,
                        sheet.guild().boosts().valueOf(GuildCharacteristic.TAX_COLLECTORS),
                        Guild.hireCostAt(sheet.level()))
                : new GuildResponse.TabUnavailable(GuildResponse.TabUnavailable.Tab.TAX_COLLECTORS);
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
