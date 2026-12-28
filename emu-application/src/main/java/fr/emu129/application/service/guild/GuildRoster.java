package fr.emu129.application.service.guild;

import java.time.Clock;
import java.time.Duration;
import java.util.Objects;
import java.util.Optional;
import java.util.function.ToIntFunction;

import fr.emu129.application.port.in.guild.GuildMemberSheet.Presence;
import fr.emu129.application.port.in.guild.GuildMemberSheet;
import fr.emu129.application.port.out.AllegianceNotification;
import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.GuildEvent;
import fr.emu129.application.port.out.MapNotification;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.guild.GuildId;
import fr.emu129.domain.guild.GuildIdentity;
import fr.emu129.domain.guild.GuildMember;

/** Les membres des guildes tels qu'ils sont en ce moment, en jeu ou non, et ce qu'on leur dit. */
final class GuildRoster {

    private final PresenceRegistry presence;
    private final CharacterRepository characters;
    private final Inventories inventories;
    private final ToIntFunction<CharacterId> achievementScores;
    private final Clock clock;

    GuildRoster(PresenceRegistry presence, CharacterRepository characters, Inventories inventories,
                ToIntFunction<CharacterId> achievementScores, Clock clock) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.characters = Objects.requireNonNull(characters, "characters");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.achievementScores = Objects.requireNonNull(achievementScores, "achievementScores");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    /** Vide si le personnage vient d'être supprimé. */
    Optional<GuildMemberSheet> sheetOf(GuildMember member) {
        CharacterId id = member.id();
        Optional<OnlinePlayer> online = presence.find(id);
        if (online.isPresent()) {
            OnlinePlayer player = online.get();
            return Optional.of(new GuildMemberSheet(player.character(), member, player.accessories(),
                    player.fighting() ? Presence.FIGHTING : Presence.ONLINE, 0, achievementScores.applyAsInt(id)));
        }
        return characters.findById(id).map(character -> new GuildMemberSheet(character, member,
                inventories.of(id).accessories(), Presence.OFFLINE, hoursAway(id), achievementScores.applyAsInt(id)));
    }

    private long hoursAway(CharacterId id) {
        return characters.findRestStart(id)
                .map(since -> Math.max(0, Duration.between(since, clock.instant()).toHours())).orElse(0L);
    }

    String nameOf(CharacterId id) {
        return presence.find(id).map(OnlinePlayer::character).or(() -> characters.findById(id))
                .map(character -> character.name().value()).orElse("");
    }

    void tell(CharacterId id, GuildEvent event) {
        presence.find(id).ifPresent(player ->
                player.connection().notify(new AllegianceNotification.GuildChanged(event)));
    }

    /** Tous les membres en jeu l'apprennent. */
    void tellGuild(GuildId guildId, GuildEvent event) {
        presence.all().stream()
                .filter(player -> player.guild().filter(guild -> guild.id().equals(guildId)).isPresent())
                .forEach(player -> tell(player.character().id(), event));
    }

    /** Les autres joueurs voient le blason apparaître ou disparaître. */
    void show(CharacterId id, Optional<GuildIdentity> guild) {
        presence.find(id).map(player -> player.inGuild(guild)).ifPresent(player -> {
            presence.place(player);
            if (!player.fighting()) {
                GameNotification redrawn = new MapNotification.PlayerRedrawn(player.toActor());
                presence.playersOn(player.mapId()).forEach(other -> other.connection().notify(redrawn));
            }
        });
    }
}
