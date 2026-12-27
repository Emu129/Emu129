package fr.emu129.application.fake;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import fr.emu129.application.port.out.GuildRepository;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.guild.Guild;
import fr.emu129.domain.guild.GuildEmblem;
import fr.emu129.domain.guild.GuildId;
import fr.emu129.domain.guild.GuildMember;
import fr.emu129.domain.guild.GuildName;

public final class InMemoryGuildRepository implements GuildRepository {

    private final Map<GuildId, Guild> guilds = new HashMap<>();
    private final Map<CharacterId, GuildId> guildOf = new HashMap<>();
    private final Map<CharacterId, GuildMember> members = new HashMap<>();
    private long nextId = 1;

    @Override
    public Optional<Guild> find(GuildId id) {
        return Optional.ofNullable(guilds.get(id));
    }

    @Override
    public List<Guild> findAll() {
        return guilds.values().stream().sorted(Comparator.comparingLong(guild -> guild.id().value())).toList();
    }

    @Override
    public Optional<Guild> findByName(String name) {
        return guilds.values().stream().filter(guild -> guild.name().value().equalsIgnoreCase(name)).findFirst();
    }

    @Override
    public Optional<GuildId> guildOf(CharacterId characterId) {
        return Optional.ofNullable(guildOf.get(characterId));
    }

    @Override
    public List<GuildMember> members(GuildId id) {
        return members.values().stream().filter(member -> id.equals(guildOf.get(member.id())))
                .sorted(Comparator.comparingLong(member -> member.id().value())).toList();
    }

    @Override
    public boolean isEmblemUsed(GuildEmblem emblem) {
        return guilds.values().stream().anyMatch(guild -> guild.emblem().equals(emblem));
    }

    @Override
    public Guild add(GuildName name, GuildEmblem emblem) {
        Guild guild = Guild.founded(new GuildId(nextId++), name, emblem);
        guilds.put(guild.id(), guild);
        return guild;
    }

    @Override
    public void update(Guild guild) {
        guilds.put(guild.id(), guild);
    }

    @Override
    public void remove(GuildId id) {
        guilds.remove(id);
        guildOf.values().removeIf(id::equals);
        members.keySet().retainAll(guildOf.keySet());
    }

    @Override
    public void removeEmpty() {
        guilds.keySet().removeIf(id -> !guildOf.containsValue(id));
    }

    @Override
    public void addMember(GuildId id, GuildMember member) {
        guildOf.put(member.id(), id);
        members.put(member.id(), member);
    }

    @Override
    public void updateMember(GuildMember member) {
        members.put(member.id(), member);
    }

    @Override
    public void removeMember(CharacterId characterId) {
        guildOf.remove(characterId);
        members.remove(characterId);
    }
}
