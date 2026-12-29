package fr.emu129.application.service.community;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import fr.emu129.application.port.out.AccountRepository;
import fr.emu129.application.port.out.CommunitySource;
import fr.emu129.application.port.out.CommunitySource.AchievementRow;
import fr.emu129.application.port.out.CommunitySource.CharacterRow;
import fr.emu129.application.port.out.CommunitySource.GuildRow;
import fr.emu129.application.port.out.CommunitySource.JobRow;
import fr.emu129.application.port.out.CommunitySource.MemberRow;
import fr.emu129.application.port.out.CommunitySource.Snapshot;
import fr.emu129.domain.account.Account;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.guild.GuildId;

/**
 * Ce que le site montre des joueurs, relu de temps en temps : les pages publiques ne coûtent rien au jeu. Les
 * personnages des maîtres du jeu et des comptes bannis n'y sont nulle part.
 */
public final class Community {

    static final Duration FRESHNESS = Duration.ofMinutes(5);
    private static final Comparator<CharacterRow> BY_EXPERIENCE = Comparator.comparingInt(CharacterRow::level)
            .thenComparingLong(CharacterRow::experience).reversed().thenComparing(row -> row.id().value());

    private final CommunitySource source;
    private final AccountRepository accounts;
    private final Clock clock;
    private View view;
    private Instant expiry = Instant.MIN;

    public Community(CommunitySource source, AccountRepository accounts, Clock clock) {
        this.source = Objects.requireNonNull(source, "source");
        this.accounts = Objects.requireNonNull(accounts, "accounts");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    synchronized View view() {
        Instant now = clock.instant();
        if (!now.isBefore(expiry)) {
            // Un compte inconnu de la base des comptes n'est pas montré : on ne sait pas de qui il s'agit.
            Set<AccountId> shown = accounts.findAll().stream()
                    .filter(account -> !account.isGameMaster() && !account.banned())
                    .map(Account::id).collect(Collectors.toSet());
            view = new View(source.load(), shown);
            expiry = now.plus(FRESHNESS);
        }
        return view;
    }

    /** Une lecture de la sauvegarde, rangée pour les pages. */
    static final class View {

        /** Du plus expérimenté au moins expérimenté. */
        final List<CharacterRow> characters;
        final Map<CharacterId, CharacterRow> byId;
        final Map<Integer, List<JobRow>> practitioners;
        final Map<CharacterId, List<AchievementRow>> achievements;
        final Map<GuildId, GuildRow> guilds = new HashMap<>();
        final Map<GuildId, List<MemberRow>> members;
        private final Map<CharacterId, GuildId> guildOf = new HashMap<>();

        View(Snapshot snapshot, Set<AccountId> shown) {
            characters = snapshot.characters().stream().filter(row -> shown.contains(row.account()))
                    .sorted(BY_EXPERIENCE).toList();
            byId = characters.stream().collect(Collectors.toMap(CharacterRow::id, row -> row));
            practitioners = snapshot.jobs().stream().filter(row -> byId.containsKey(row.character()))
                    .collect(Collectors.groupingBy(JobRow::jobId));
            achievements = snapshot.achievements().stream().filter(row -> byId.containsKey(row.character()))
                    .collect(Collectors.groupingBy(AchievementRow::character));
            members = new HashMap<>();
            for (MemberRow member : snapshot.members()) {
                if (byId.containsKey(member.character())) {
                    members.computeIfAbsent(member.guild(), id -> new ArrayList<>()).add(member);
                    guildOf.put(member.character(), member.guild());
                }
            }
            snapshot.guilds().stream().filter(guild -> members.containsKey(guild.id()))
                    .forEach(guild -> guilds.put(guild.id(), guild));
        }

        Optional<GuildRow> guildOf(CharacterId character) {
            return Optional.ofNullable(guildOf.get(character)).map(guilds::get);
        }
    }
}
