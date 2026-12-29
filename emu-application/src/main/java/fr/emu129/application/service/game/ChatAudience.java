package fr.emu129.application.service.game;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.UnaryOperator;

import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.chat.ChatChannel;

/**
 * Qui entend un joueur sur chaque canal.
 */
public final class ChatAudience {

    private final PresenceRegistry presence;
    private final Function<CharacterId, List<CharacterId>> partyOf;
    private final Function<CharacterId, List<CharacterId>> teamOf;
    private final UnaryOperator<List<OnlinePlayer>> vipsAmong;

    /** Sans joueur VIP. */
    public ChatAudience(PresenceRegistry presence, Function<CharacterId, List<CharacterId>> partyOf,
                        Function<CharacterId, List<CharacterId>> teamOf) {
        this(presence, partyOf, teamOf, players -> List.of());
    }

    /**
     * @param partyOf les membres du groupe d'un joueur, lui compris ; vide s'il n'a pas de groupe
     * @param teamOf  les joueurs de son équipe en combat, lui compris ; vide s'il ne combat pas
     * @param vipsAmong ne garde que les joueurs VIP
     */
    public ChatAudience(PresenceRegistry presence, Function<CharacterId, List<CharacterId>> partyOf,
                        Function<CharacterId, List<CharacterId>> teamOf,
                        UnaryOperator<List<OnlinePlayer>> vipsAmong) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.partyOf = Objects.requireNonNull(partyOf, "partyOf");
        this.teamOf = Objects.requireNonNull(teamOf, "teamOf");
        this.vipsAmong = Objects.requireNonNull(vipsAmong, "vipsAmong");
    }

    /** Vide si le canal est fermé à ce joueur. Un message privé n'a pas d'auditoire : il a un destinataire. */
    public Optional<List<OnlinePlayer>> listeners(ChatChannel channel, OnlinePlayer speaker) {
        return switch (channel) {
            case MAP -> Optional.of(presence.playersOn(speaker.mapId()));
            case TRADE, RECRUITMENT -> Optional.of(presence.all());
            case ADMIN -> speaker.gameMaster()
                    ? Optional.of(presence.all().stream().filter(OnlinePlayer::gameMaster).toList())
                    : Optional.empty();
            case PARTY -> online(partyOf.apply(speaker.character().id()));
            case TEAM -> online(teamOf.apply(speaker.character().id()));
            case ALIGNMENT -> speaker.character().allegiance().mayUseAlignmentChannel()
                    ? Optional.of(presence.all().stream().filter(player -> isAllyOf(player, speaker)).toList())
                    : Optional.empty();
            case GUILD -> speaker.guild().map(guild -> presence.all().stream()
                    .filter(player -> player.guild().filter(guild::equals).isPresent()).toList());
            case VIP -> vipsAmong.apply(List.of(speaker)).isEmpty()
                    ? Optional.empty()
                    : Optional.of(vipsAmong.apply(presence.all().stream().toList()));
            case PRIVATE -> Optional.empty();
        };
    }

    private static boolean isAllyOf(OnlinePlayer player, OnlinePlayer speaker) {
        return player.character().allegiance().alignment() == speaker.character().allegiance().alignment();
    }

    private Optional<List<OnlinePlayer>> online(Collection<CharacterId> members) {
        return Optional.of(members.stream().flatMap(member -> presence.find(member).stream()).toList())
                .filter(players -> !players.isEmpty());
    }
}
