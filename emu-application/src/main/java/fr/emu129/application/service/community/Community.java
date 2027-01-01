package fr.emu129.application.service.community;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import fr.emu129.application.port.in.community.CharacterView;
import fr.emu129.application.port.in.community.CharacterView.GuildLink;
import fr.emu129.application.port.out.AccountRepository;
import fr.emu129.application.port.out.CommunitySource;
import fr.emu129.application.port.out.CommunitySource.AchievementRow;
import fr.emu129.application.port.out.CommunitySource.CharacterRow;
import fr.emu129.application.port.out.CommunitySource.EquipmentRow;
import fr.emu129.application.port.out.CommunitySource.GuildRow;
import fr.emu129.application.port.out.CommunitySource.JobRow;
import fr.emu129.application.port.out.CommunitySource.MemberRow;
import fr.emu129.application.port.out.CommunitySource.Snapshot;
import fr.emu129.domain.account.Account;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.bot.BotProfile;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.guild.GuildId;

/**
 * Ce que le site montre des joueurs, relu de temps en temps : les pages publiques ne coûtent rien au jeu. Les
 * personnages des comptes bannis n'y sont nulle part, ni ceux des maîtres du jeu quand le serveur les masque. Les bots
 * ne sont que dans les classements qui les demandent.
 */
public final class Community {

    static final Duration FRESHNESS = Duration.ofMinutes(5);
    private static final Comparator<CharacterRow> BY_EXPERIENCE = Comparator.comparingInt(CharacterRow::level)
            .thenComparingLong(CharacterRow::experience).reversed().thenComparing(row -> row.id().value());

    private final CommunitySource source;
    private final AccountRepository accounts;
    private final Supplier<? extends Collection<BotProfile>> bots;
    private final Clock clock;
    private final boolean showGameMasters;
    private View view;
    private Instant expiry = Instant.MIN;

    /** @param bots ceux du serveur, en jeu ou non ; aucun s'ils sont coupés */
    public Community(CommunitySource source, AccountRepository accounts, Supplier<? extends Collection<BotProfile>> bots,
                     Clock clock, boolean showGameMasters) {
        this.source = Objects.requireNonNull(source, "source");
        this.accounts = Objects.requireNonNull(accounts, "accounts");
        this.bots = Objects.requireNonNull(bots, "bots");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.showGameMasters = showGameMasters;
    }

    synchronized View view() {
        Instant now = clock.instant();
        if (!now.isBefore(expiry)) {
            // Un compte inconnu de la base des comptes n'est pas montré : on ne sait pas de qui il s'agit.
            Set<AccountId> shown = accounts.findAll().stream()
                    .filter(account -> !account.banned() && (showGameMasters || !account.isGameMaster()))
                    .map(Account::id).collect(Collectors.toSet());
            view = new View(source.load(), shown, bots.get());
            expiry = now.plus(FRESHNESS);
        }
        return view;
    }

    /** La prochaine page relit la sauvegarde. */
    public synchronized void forget() {
        expiry = Instant.MIN;
    }

    /** Le réglage vaut tout de suite, sans attendre la prochaine lecture. */
    synchronized void hideProfile(CharacterId character, boolean hidden) {
        source.hideProfile(character, hidden);
        if (hidden) {
            view.hidden.add(character);
        } else {
            view.hidden.remove(character);
        }
    }

    /**
     * Ceux qu'un classement compare.
     *
     * @param characters    du plus expérimenté au moins expérimenté
     * @param practitioners ceux qui exercent chaque métier
     */
    record Ranking(List<CharacterRow> characters, Map<CharacterId, CharacterRow> byId,
                   Map<Integer, List<JobRow>> practitioners) {

        static Ranking of(Stream<CharacterRow> characters, Stream<JobRow> jobs) {
            List<CharacterRow> sorted = characters.sorted(BY_EXPERIENCE).toList();
            Map<CharacterId, CharacterRow> byId = sorted.stream()
                    .collect(Collectors.toMap(CharacterRow::id, row -> row));
            return new Ranking(sorted, byId, jobs.filter(row -> byId.containsKey(row.character()))
                    .collect(Collectors.groupingBy(JobRow::jobId)));
        }

        /** Les mêmes, et les bots à leur rang. */
        Ranking with(Collection<BotProfile> bots) {
            return of(Stream.concat(characters.stream(), bots.stream().map(bot -> row(bot.character()))),
                    Stream.concat(practitioners.values().stream().flatMap(List::stream), bots.stream().flatMap(
                            bot -> bot.jobs().all().stream().map(job -> new JobRow(bot.character().id(), job.jobId(),
                                    job.level(), job.experience())))));
        }

        /** Un bot n'a pas de page : elle est masquée. */
        private static CharacterRow row(PlayerCharacter bot) {
            return new CharacterRow(bot.id(), bot.accountId(), bot.name().value(), bot.breed().id(), bot.gender().id(),
                    bot.level().value(), bot.progress().experience(), List.of(CharacterRow.DEFAULT_COLOR,
                    CharacterRow.DEFAULT_COLOR, CharacterRow.DEFAULT_COLOR), true);
        }
    }

    /** Une lecture de la sauvegarde, rangée pour les pages. */
    static final class View {

        /** Les joueurs, du plus expérimenté au moins expérimenté. */
        final List<CharacterRow> characters;
        final boolean hasBots;
        private final Ranking players;
        private final Ranking everyone;
        /** Ceux dont le joueur a masqué la page. */
        final Set<CharacterId> hidden = ConcurrentHashMap.newKeySet();
        final Map<CharacterId, List<JobRow>> jobsOf;
        final Map<CharacterId, List<EquipmentRow>> equipment;
        final Map<CharacterId, List<AchievementRow>> achievements;
        final Map<GuildId, GuildRow> guilds = new HashMap<>();
        final Map<GuildId, List<MemberRow>> members;
        private final Map<CharacterId, GuildId> guildOf = new HashMap<>();

        View(Snapshot snapshot, Set<AccountId> shown, Collection<BotProfile> bots) {
            players = Ranking.of(snapshot.characters().stream().filter(row -> shown.contains(row.account())),
                    snapshot.jobs().stream());
            hasBots = !bots.isEmpty();
            everyone = hasBots ? players.with(bots) : players;
            characters = players.characters();
            Map<CharacterId, CharacterRow> byId = players.byId();
            everyone.characters().stream().filter(CharacterRow::hidden).map(CharacterRow::id).forEach(hidden::add);
            jobsOf = snapshot.jobs().stream().filter(row -> byId.containsKey(row.character()))
                    .collect(Collectors.groupingBy(JobRow::character));
            equipment = snapshot.equipment().stream().filter(row -> byId.containsKey(row.character()))
                    .collect(Collectors.groupingBy(EquipmentRow::character));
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

        Ranking ranking(boolean withBots) {
            return withBots ? everyone : players;
        }

        CharacterView show(CharacterRow row) {
            return new CharacterView(row.name(), row.breed(), row.gender(), row.level(),
                    guildOf(row.id()).map(guild -> new GuildLink(guild.id().value(), guild.name())).orElse(null),
                    !hidden.contains(row.id()));
        }

        Optional<GuildRow> guildOf(CharacterId character) {
            return Optional.ofNullable(guildOf.get(character)).map(guilds::get);
        }
    }
}
