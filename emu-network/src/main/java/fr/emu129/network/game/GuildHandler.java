package fr.emu129.network.game;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import fr.emu129.application.port.in.guild.GuildRequestedLook;
import fr.emu129.application.port.in.guild.GuildUseCase;
import fr.emu129.application.port.out.GuildEvent;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.guild.Guild;
import fr.emu129.domain.guild.GuildCharacteristic;
import fr.emu129.domain.guild.GuildRights;
import fr.emu129.network.transport.MessageSink;
import fr.emu129.protocol.incoming.GameRequest;
import fr.emu129.protocol.outgoing.ChatResponse;
import fr.emu129.protocol.outgoing.GuildResponse;
import fr.emu129.protocol.outgoing.ServerMessage;

/** Les messages de guilde, pour le personnage en jeu. */
final class GuildHandler {

    /** ERROR_55 : « Le niveau de ta guilde ne te permet pas d'avoir plus de %1 membres. » */
    static final String GUILD_FULL_MESSAGE_ID = "155";
    static final String LEADER_STAYS_NOTICE =
            "Tu es le meneur : donne d'abord ce rang à un autre membre pour quitter la guilde.";
    static final String NO_TAX_COLLECTOR_NOTICE = "Les percepteurs arrivent bientôt.";
    private static final Logger LOGGER = LoggerFactory.getLogger(GuildHandler.class);

    private final MessageSink sink;
    private final GuildUseCase guilds;
    private final CharacterId characterId;

    GuildHandler(MessageSink sink, GuildUseCase guilds, CharacterId characterId) {
        this.sink = Objects.requireNonNull(sink, "sink");
        this.guilds = Objects.requireNonNull(guilds, "guilds");
        this.characterId = Objects.requireNonNull(characterId, "characterId");
    }

    /** Sa guilde et les noms de ses rangs, que le client oublie à chaque sélection de personnage. */
    void welcome() {
        guilds.guildOf(characterId).ifPresent(sheet -> {
            Guild guild = sheet.guild();
            GuildMapper.toMessages(new GuildEvent.MembershipShown(guild.identity(), sheet.member().rights()))
                    .forEach(sink::send);
            GuildMapper.toMessages(new GuildEvent.RanksRenamed(guild.rankNames())).forEach(sink::send);
        });
    }

    void handle(GameRequest.GuildRequest request) {
        switch (request) {
            case GameRequest.GuildRequest.Creation creation -> create(creation);
            case GameRequest.GuildRequest.CreationCancel cancel -> {
                guilds.cancelCreation(characterId);
                sink.send(new GuildResponse.CreationClosed());
            }
            case GameRequest.GuildRequest.Consultation consultation -> show(consultation.tab());
            case GameRequest.GuildRequest.TaxCollectorsClosed closed -> LOGGER.trace("Tax collectors closed");
            case GameRequest.GuildRequest.Invite invite -> invite(invite.name());
            case GameRequest.GuildRequest.Accept accept -> guilds.acceptInvitation(characterId);
            case GameRequest.GuildRequest.Refuse refuse -> guilds.refuseInvitation(characterId);
            case GameRequest.GuildRequest.Dismissal dismissal -> dismiss(dismissal.name());
            case GameRequest.GuildRequest.MemberProfile profile -> guilds.changeMember(characterId,
                    new CharacterId(profile.memberId()), profile.rank(), profile.experiencePercent(),
                    GuildRights.granted(profile.rights()));
            case GameRequest.GuildRequest.NoteEdition edition -> {
                guilds.writeNote(characterId, edition.text());
                show(GameRequest.GuildRequest.Tab.GENERAL);
            }
            case GameRequest.GuildRequest.InformationEdition edition -> {
                guilds.writeInformation(characterId, edition.text());
                show(GameRequest.GuildRequest.Tab.INFORMATION);
            }
            case GameRequest.GuildRequest.RankNamesEdition edition ->
                    guilds.renameRanks(characterId, edition.names());
            case GameRequest.GuildRequest.RankNamesReset reset -> guilds.resetRankNames(characterId);
            case GameRequest.GuildRequest.Improvement improvement -> {
                GuildCharacteristic.ofCode(improvement.characteristic())
                        .ifPresent(characteristic -> guilds.improve(characterId, characteristic));
                show(GameRequest.GuildRequest.Tab.BOOSTS);
            }
            case GameRequest.GuildRequest.SpellImprovement improvement -> {
                guilds.improveSpell(characterId, improvement.spellId());
                show(GameRequest.GuildRequest.Tab.BOOSTS);
            }
            case GameRequest.GuildRequest.TaxCollectorHire hire ->
                    sink.send(new ChatResponse.ServerNotice(NO_TAX_COLLECTOR_NOTICE, InGameHandler.COMMAND_COLOR));
        }
    }

    private void create(GameRequest.GuildRequest.Creation creation) {
        List<ServerMessage> answer = switch (guilds.create(characterId, new GuildRequestedLook(creation.name(),
                creation.background(), creation.backgroundColor(), creation.symbol(), creation.symbolColor()))) {
            case CREATED -> List.of(new GuildResponse.Created(), new GuildResponse.CreationClosed());
            case ALREADY_IN_GUILD -> refused(GuildResponse.CreationRefused.Reason.ALREADY_IN_GUILD);
            case NAME_REFUSED -> refused(GuildResponse.CreationRefused.Reason.NAME);
            case EMBLEM_REFUSED -> refused(GuildResponse.CreationRefused.Reason.EMBLEM);
            case ITEM_MISSING -> List.of(new ChatResponse.InfoMessage(GuildMapper.ITEM_MISSING_MESSAGE_ID, ""),
                    new GuildResponse.CreationClosed());
            case NOT_CREATING -> List.of(new GuildResponse.CreationClosed());
        };
        answer.forEach(sink::send);
    }

    private static List<ServerMessage> refused(GuildResponse.CreationRefused.Reason reason) {
        return List.of(new GuildResponse.CreationRefused(reason));
    }

    private void show(GameRequest.GuildRequest.Tab tab) {
        guilds.guildOf(characterId).ifPresent(sheet -> sink.send(switch (tab) {
            case GENERAL -> GuildMapper.toGeneral(sheet);
            case MEMBERS -> new GuildResponse.Members(
                    guilds.membersFor(characterId).stream().map(GuildMapper::toMember).toList());
            case INFORMATION -> GuildMapper.toInformation(sheet);
            case BOOSTS -> GuildMapper.toBoosts(sheet);
            case TAX_COLLECTORS -> GuildMapper.toTaxCollectors(sheet);
            case MOUNT_PARKS -> new GuildResponse.MountParks(sheet.maxMountParks());
            case HOUSES -> new GuildResponse.Houses();
        }));
    }

    private void invite(String name) {
        Optional<ServerMessage> failure = switch (guilds.invite(characterId, name)) {
            case SENT -> Optional.empty();
            case NOT_FOUND -> failed(GuildResponse.InvitationFailed.Reason.UNKNOWN);
            case ALREADY_IN_GUILD -> failed(GuildResponse.InvitationFailed.Reason.ALREADY_IN_GUILD);
            case BUSY -> failed(GuildResponse.InvitationFailed.Reason.BUSY);
            case NOT_ALLOWED -> failed(GuildResponse.InvitationFailed.Reason.NOT_ALLOWED);
            case FULL -> guilds.guildOf(characterId).map(sheet -> new ChatResponse.InfoMessage(
                    GUILD_FULL_MESSAGE_ID, String.valueOf(Guild.maxMembersAt(sheet.level()))));
        };
        failure.ifPresent(sink::send);
    }

    private static Optional<ServerMessage> failed(GuildResponse.InvitationFailed.Reason reason) {
        return Optional.of(new GuildResponse.InvitationFailed(reason));
    }

    private void dismiss(String name) {
        GuildUseCase.Departure departure = guilds.dismiss(characterId, name);
        sink.send(switch (departure.outcome()) {
            case DONE -> new GuildResponse.Dismissed(departure.authorName(), departure.memberName());
            case NOT_ALLOWED -> new GuildResponse.DismissalFailed(
                    GuildResponse.DismissalFailed.Reason.NOT_ALLOWED);
            case NOT_A_MEMBER -> new GuildResponse.DismissalFailed(
                    GuildResponse.DismissalFailed.Reason.NOT_A_MEMBER);
            case LEADER_STAYS -> new ChatResponse.ServerNotice(LEADER_STAYS_NOTICE, InGameHandler.COMMAND_COLOR);
        });
    }
}
