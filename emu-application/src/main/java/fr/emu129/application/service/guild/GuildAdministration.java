package fr.emu129.application.service.guild;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.in.guild.AdministerGuildsUseCase;
import fr.emu129.application.port.in.guild.GuildMemberSheet;
import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.application.port.out.GuildEvent;
import fr.emu129.application.port.out.GuildRepository;
import fr.emu129.application.port.out.UnitOfWork;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.guild.Guild;
import fr.emu129.domain.guild.GuildEmblem;
import fr.emu129.domain.guild.GuildId;
import fr.emu129.domain.guild.GuildMember;
import fr.emu129.domain.guild.GuildName;
import fr.emu129.domain.guild.GuildRights;

/** Ce que les maîtres du jeu font des guildes. Partage le verrou de {@link GuildService}. */
public final class GuildAdministration implements AdministerGuildsUseCase {

    /** Le nom que lit un joueur sorti de sa guilde. */
    static final String AUTHOR = "Un maître du jeu";

    /** Fonds sombres d'un blason choisi d'office, sous un symbole blanc. */
    private static final int[] EMBLEM_COLORS = {0x8A1D0E, 0x1F4E8C, 0x2E6B2E, 0x5B2A86, 0x9A5B00, 0x1E1E1E, 0x0F6B6B};
    private static final int WHITE = 0xFFFFFF;

    private final GuildService service;
    private final GuildRepository guilds;
    private final CharacterRepository characters;
    private final UnitOfWork unitOfWork;
    private final GuildRoster roster;

    public GuildAdministration(GuildService service, GuildRepository guilds, CharacterRepository characters,
                               UnitOfWork unitOfWork) {
        this.service = Objects.requireNonNull(service, "service");
        this.guilds = Objects.requireNonNull(guilds, "guilds");
        this.characters = Objects.requireNonNull(characters, "characters");
        this.unitOfWork = Objects.requireNonNull(unitOfWork, "unitOfWork");
        this.roster = service.roster();
    }

    // ------------------------------------------------------------------ consulter

    @Override
    public List<GuildFile> list() {
        synchronized (service) {
            guilds.removeEmpty();
            return guilds.findAll().stream().map(this::fileOf)
                    .sorted(Comparator.comparing(file -> file.guild().name().key())).toList();
        }
    }

    @Override
    public Optional<GuildFile> find(GuildId id) {
        synchronized (service) {
            return guilds.find(id).map(this::fileOf);
        }
    }

    @Override
    public Optional<GuildFile> guildOf(CharacterId characterId) {
        synchronized (service) {
            return guilds.guildOf(characterId).flatMap(this::find);
        }
    }

    @Override
    public Optional<GuildFile> findByName(String name) {
        synchronized (service) {
            return guilds.findByName(name).map(this::fileOf);
        }
    }

    private GuildFile fileOf(Guild guild) {
        int level = service.levels().levelFor(guild.experience());
        List<GuildMemberSheet> members = guilds.members(guild.id()).stream()
                .sorted(Comparator.comparing((GuildMember member) -> !member.isLeader()))
                .flatMap(member -> roster.sheetOf(member).stream()).toList();
        return new GuildFile(guild, level, Guild.maxMembersAt(level), members);
    }

    // ------------------------------------------------------------------ guilde

    @Override
    public Outcome found(String name, CharacterId leader) {
        synchronized (service) {
            if (characters.findById(leader).isEmpty()) {
                return Outcome.CHARACTER_NOT_FOUND;
            }
            if (guilds.guildOf(leader).isPresent()) {
                return Outcome.ALREADY_IN_GUILD;
            }
            guilds.removeEmpty();
            Optional<GuildName> wanted = GuildName.parse(name);
            if (wanted.isEmpty()) {
                return Outcome.INVALID_NAME;
            }
            if (guilds.findByName(name).isPresent()) {
                return Outcome.NAME_TAKEN;
            }
            GuildEmblem emblem = freeEmblemFor(wanted.get());
            unitOfWork.run(() -> guilds.addMember(guilds.add(wanted.get(), emblem).id(), GuildMember.leader(leader)));
            Guild guild = guilds.findByName(name).orElseThrow();
            roster.show(leader, Optional.of(guild.identity()));
            roster.tell(leader, new GuildEvent.MembershipShown(guild.identity(), GuildRights.LEADER));
            return Outcome.DONE;
        }
    }

    /** Toujours le même pour un nom, tant qu'aucune autre guilde ne l'a pris. */
    private GuildEmblem freeEmblemFor(GuildName name) {
        int start = Math.floorMod(name.key().hashCode(), GuildEmblem.SYMBOLS * GuildEmblem.BACKGROUNDS);
        GuildEmblem emblem = emblemAt(start);
        for (int next = start + 1; guilds.isEmblemUsed(emblem); next++) {
            emblem = emblemAt(next);
        }
        return emblem;
    }

    private static GuildEmblem emblemAt(int index) {
        return new GuildEmblem(1 + index / GuildEmblem.SYMBOLS % GuildEmblem.BACKGROUNDS,
                EMBLEM_COLORS[index % EMBLEM_COLORS.length], 1 + index % GuildEmblem.SYMBOLS, WHITE);
    }

    @Override
    public Outcome changeLevel(GuildId id, int level) {
        if (level < Level.MIN || level > Level.MAX) {
            return Outcome.INVALID_LEVEL;
        }
        synchronized (service) {
            return anyMember(id).flatMap(member -> service.setLevel(member, level)).isPresent()
                    ? Outcome.DONE : Outcome.GUILD_NOT_FOUND;
        }
    }

    @Override
    public Outcome waiveSize(GuildId id, boolean waived) {
        synchronized (service) {
            return anyMember(id).flatMap(member -> service.waiveSize(member, waived)).isPresent()
                    ? Outcome.DONE : Outcome.GUILD_NOT_FOUND;
        }
    }

    private Optional<CharacterId> anyMember(GuildId id) {
        return guilds.members(id).stream().map(GuildMember::id).findFirst();
    }

    @Override
    public Outcome rename(GuildId id, String name) {
        synchronized (service) {
            Optional<Guild> guild = guilds.find(id);
            if (guild.isEmpty()) {
                return Outcome.GUILD_NOT_FOUND;
            }
            Optional<GuildName> wanted = GuildName.parse(name);
            if (wanted.isEmpty()) {
                return Outcome.INVALID_NAME;
            }
            if (guilds.findByName(name).filter(other -> !other.id().equals(id)).isPresent()) {
                return Outcome.NAME_TAKEN;
            }
            Guild renamed = guild.get().withName(wanted.get());
            guilds.update(renamed);
            guilds.members(id).forEach(member -> {
                roster.show(member.id(), Optional.of(renamed.identity()));
                roster.tell(member.id(), new GuildEvent.MembershipShown(renamed.identity(), member.rights()));
            });
            return Outcome.DONE;
        }
    }

    @Override
    public Outcome dissolve(GuildId id) {
        synchronized (service) {
            if (guilds.find(id).isEmpty()) {
                return Outcome.GUILD_NOT_FOUND;
            }
            List<GuildMember> members = guilds.members(id);
            service.end(id);
            members.forEach(member -> sendAway(member.id()));
            return Outcome.DONE;
        }
    }

    // ------------------------------------------------------------------ membres

    @Override
    public Outcome addMember(GuildId id, CharacterId characterId) {
        synchronized (service) {
            Optional<GuildFile> file = find(id);
            if (file.isEmpty()) {
                return Outcome.GUILD_NOT_FOUND;
            }
            if (characters.findById(characterId).isEmpty()) {
                return Outcome.CHARACTER_NOT_FOUND;
            }
            if (guilds.guildOf(characterId).isPresent()) {
                return Outcome.ALREADY_IN_GUILD;
            }
            if (file.get().members().size() >= file.get().maxMembers()) {
                return Outcome.FULL;
            }
            service.welcome(file.get().guild(), characterId);
            return Outcome.DONE;
        }
    }

    @Override
    public Outcome removeMember(CharacterId characterId) {
        synchronized (service) {
            Optional<GuildId> id = guilds.guildOf(characterId);
            if (id.isEmpty()) {
                return Outcome.NOT_A_MEMBER;
            }
            List<GuildMember> others = guilds.members(id.get()).stream()
                    .filter(member -> !member.id().equals(characterId)).toList();
            if (others.isEmpty()) {
                service.end(id.get());
            } else {
                service.withdraw(id.get(), characterId);
            }
            sendAway(characterId);
            if (!others.isEmpty()) {
                roster.tellGuild(id.get(), new GuildEvent.MemberGone(characterId.value()));
                // Relire la guilde nomme un nouveau meneur si c'était lui.
                service.guildOf(others.getFirst().id());
            }
            return Outcome.DONE;
        }
    }

    private void sendAway(CharacterId characterId) {
        roster.show(characterId, Optional.empty());
        roster.tell(characterId, new GuildEvent.Banished(AUTHOR));
    }

    @Override
    public Outcome changeRank(CharacterId characterId, int rank) {
        if (rank < GuildMember.TRIAL_RANK || rank > GuildMember.MAX_RANK) {
            return Outcome.INVALID_RANK;
        }
        synchronized (service) {
            Optional<GuildMember> member = memberOf(characterId);
            if (member.isEmpty()) {
                return Outcome.NOT_A_MEMBER;
            }
            GuildMember before = member.get();
            if (before.rank() == rank) {
                return Outcome.DONE;
            }
            if (before.isLeader()) {
                return Outcome.LEADER_STAYS;
            }
            if (rank == GuildMember.LEADER_RANK) {
                service.crown(characterId);
            } else {
                save(new GuildMember(before.id(), rank, before.rights(), before.experiencePercent(),
                        before.experienceGiven()));
            }
            return Outcome.DONE;
        }
    }

    @Override
    public Outcome changeRights(CharacterId characterId, GuildRights rights) {
        synchronized (service) {
            Optional<GuildMember> member = memberOf(characterId);
            if (member.isEmpty()) {
                return Outcome.NOT_A_MEMBER;
            }
            GuildMember before = member.get();
            if (before.isLeader()) {
                return Outcome.LEADER_STAYS;
            }
            save(new GuildMember(before.id(), before.rank(), GuildRights.granted(rights.mask()),
                    before.experiencePercent(), before.experienceGiven()));
            return Outcome.DONE;
        }
    }

    private Optional<GuildMember> memberOf(CharacterId characterId) {
        return service.guildOf(characterId).map(sheet -> sheet.member());
    }

    private void save(GuildMember member) {
        guilds.updateMember(member);
        service.guildOf(member.id()).ifPresent(sheet -> service.tellChange(sheet.guild(), member));
    }
}
