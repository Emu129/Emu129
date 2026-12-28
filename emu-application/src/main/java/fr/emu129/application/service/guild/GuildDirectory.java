package fr.emu129.application.service.guild;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.application.port.out.ExperienceRepository;
import fr.emu129.application.port.out.GuildRepository;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.guild.Guild;
import fr.emu129.domain.guild.GuildId;
import fr.emu129.domain.guild.GuildLevels;
import fr.emu129.domain.guild.GuildMember;

/**
 * Qui est dans quelle guilde, avec quels droits. Lit la sauvegarde sans prendre le verrou de {@link GuildService} : les
 * autres services l'interrogent sous le leur.
 */
public final class GuildDirectory {

    private final GuildRepository guilds;
    private final CharacterRepository characters;
    private final ExperienceRepository experience;
    private final int minMembers;

    /** @param minMembers membres qu'il faut à une guilde sur ce serveur */
    public GuildDirectory(GuildRepository guilds, CharacterRepository characters, ExperienceRepository experience,
                          int minMembers) {
        this.guilds = Objects.requireNonNull(guilds, "guilds");
        this.characters = Objects.requireNonNull(characters, "characters");
        this.experience = Objects.requireNonNull(experience, "experience");
        this.minMembers = minMembers;
    }

    /**
     * Un joueur, sa guilde et ce qu'il y est.
     *
     * @param valid elle a assez de membres
     */
    public record Membership(Guild guild, GuildMember member, int level, boolean valid) {
        public Membership {
            Objects.requireNonNull(guild, "guild");
            Objects.requireNonNull(member, "member");
        }
    }

    public Optional<Membership> membershipOf(CharacterId characterId) {
        return guildOf(characterId).flatMap(guilds::find).flatMap(guild -> {
            List<GuildMember> members = guilds.members(guild.id());
            return members.stream().filter(member -> member.id().equals(characterId)).findFirst()
                    .map(member -> new Membership(guild, member, levelOf(guild),
                            guild.isValidWith(members.size(), minMembers)));
        });
    }

    public Optional<GuildId> guildOf(CharacterId characterId) {
        return guilds.guildOf(characterId);
    }

    public Optional<Guild> find(GuildId id) {
        return guilds.find(id);
    }

    /** Vide si le personnage meneur vient d'être supprimé. */
    public Optional<PlayerCharacter> leaderOf(GuildId id) {
        return guilds.members(id).stream().filter(GuildMember::isLeader).findFirst()
                .flatMap(leader -> characters.findById(leader.id()));
    }

    /** Un des personnages de ce compte est dans cette guilde. */
    public boolean includes(GuildId id, AccountId account) {
        return characters.findByAccount(account).stream()
                .anyMatch(character -> guildOf(character.id()).filter(id::equals).isPresent());
    }

    public int levelOf(Guild guild) {
        return new GuildLevels(experience.load()).levelFor(guild.experience());
    }
}
