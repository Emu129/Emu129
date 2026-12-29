package fr.emu129.application.service.community;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import fr.emu129.application.port.in.community.GuildSheetUseCase;
import fr.emu129.application.port.out.CommunitySource.GuildRow;
import fr.emu129.application.port.out.CommunitySource.MemberRow;
import fr.emu129.application.port.out.ExperienceRepository;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.guild.GuildId;
import fr.emu129.domain.guild.GuildMember;

/** Les pages des guildes, tirées de la même lecture que les classements. */
public final class GuildSheetService implements GuildSheetUseCase {

    private final Community community;
    private final ExperienceRepository experience;

    public GuildSheetService(Community community, ExperienceRepository experience) {
        this.community = Objects.requireNonNull(community, "community");
        this.experience = Objects.requireNonNull(experience, "experience");
    }

    @Override
    public Optional<GuildSheet> guild(long id) {
        Community.View view = community.view();
        return Optional.ofNullable(view.guilds.get(new GuildId(id))).map(guild -> sheet(view, guild));
    }

    private GuildSheet sheet(Community.View view, GuildRow guild) {
        return new GuildSheet(guild.id().value(), guild.name(), guild.emblem(),
                experience.load().levelFor(guild.experience()).value(), guild.experience(), members(view, guild));
    }

    private static List<Member> members(Community.View view, GuildRow guild) {
        Map<CharacterId, MemberRow> members = view.members.get(guild.id()).stream()
                .collect(Collectors.toMap(MemberRow::character, Function.identity()));
        // view.characters est déjà rangé par expérience.
        return view.characters.stream().filter(row -> members.containsKey(row.id()))
                .map(row -> new Member(members.get(row.id()).rank(), view.show(row)))
                .sorted(Comparator.comparing(member -> member.rank() != GuildMember.LEADER_RANK)).toList();
    }
}
