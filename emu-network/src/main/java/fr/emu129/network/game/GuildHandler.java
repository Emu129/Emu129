package fr.emu129.network.game;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.in.guild.GuildRequestedLook;
import fr.emu129.application.port.in.guild.GuildUseCase;
import fr.emu129.application.port.in.house.GuildHouseUseCase;
import fr.emu129.application.port.in.mount.GuildParkUseCase;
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

    private final MessageSink sink;
    private final GuildUseCase guilds;
    private final TaxCollectorHandler taxCollectors;
    private final GuildParkUseCase parks;
    private final GuildHouseUseCase houses;
    private final CharacterId characterId;

    GuildHandler(MessageSink sink, GuildUseCase guilds, TaxCollectorHandler taxCollectors, GuildParkUseCase parks,
                 GuildHouseUseCase houses, CharacterId characterId) {
        this.sink = Objects.requireNonNull(sink, "sink");
        this.guilds = Objects.requireNonNull(guilds, "guilds");
        this.taxCollectors = Objects.requireNonNull(taxCollectors, "taxCollectors");
        this.parks = Objects.requireNonNull(parks, "parks");
        this.houses = Objects.requireNonNull(houses, "houses");
        this.characterId = Objects.requireNonNull(characterId, "characterId");
    }

    /**
     * Sa guilde, les noms de ses rangs et ses informations, que le client oublie à chaque sélection de personnage. Sans
     * elles, il cache les réglages de la maison de guilde tant que la fenêtre de la guilde n'a pas été ouverte.
     */
    void welcome() {
        guilds.guildOf(characterId).ifPresent(sheet -> {
            Guild guild = sheet.guild();
            GuildMapper.toMessages(new GuildEvent.MembershipShown(guild.identity(), sheet.member().rights()))
                    .forEach(sink::send);
            GuildMapper.toMessages(new GuildEvent.RanksRenamed(guild.rankNames())).forEach(sink::send);
            sink.send(GuildMapper.toGeneral(sheet));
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
            case GameRequest.TaxCollectorRequest collector -> taxCollectors.handle(collector);
            case GameRequest.GuildTravelRequest.ToMountPark travel -> parks.travel(characterId, travel.mapId());
            case GameRequest.GuildTravelRequest.ToHouse travel -> houses.travel(characterId, travel.houseId());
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
        if (tab == GameRequest.GuildRequest.Tab.TAX_COLLECTORS) {
            taxCollectors.showList();
            return;
        }
        guilds.guildOf(characterId).ifPresent(sheet -> sink.send(switch (tab) {
            case GENERAL -> GuildMapper.toGeneral(sheet);
            case MEMBERS -> new GuildResponse.Members(
                    guilds.membersFor(characterId).stream().map(GuildMapper::toMember).toList());
            case INFORMATION -> GuildMapper.toInformation(sheet);
            case BOOSTS -> GuildMapper.toBoosts(sheet);
            case TAX_COLLECTORS -> throw new IllegalStateException("Shown by the tax collectors themselves");
            case MOUNT_PARKS -> GuildMapper.toMountParks(sheet.maxMountParks(),
                    parks.parksOf(characterId), characterId);
            case HOUSES -> GuildMapper.toHouses(houses.housesOf(characterId));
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
