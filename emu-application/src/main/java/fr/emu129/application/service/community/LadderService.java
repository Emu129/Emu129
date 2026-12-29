package fr.emu129.application.service.community;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiFunction;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import fr.emu129.application.port.in.community.BrowseLadderUseCase;
import fr.emu129.application.port.out.AchievementCatalog;
import fr.emu129.application.port.out.CommunitySource.AchievementRow;
import fr.emu129.application.port.out.CommunitySource.CharacterRow;
import fr.emu129.application.port.out.CommunitySource.GuildRow;
import fr.emu129.application.port.out.CommunitySource.JobRow;
import fr.emu129.application.port.out.ExperienceRepository;
import fr.emu129.application.port.out.JobCatalog;
import fr.emu129.domain.achievement.Achievement;
import fr.emu129.domain.job.Job;

/** Les classements du site. */
public final class LadderService implements BrowseLadderUseCase {

    private final Community community;
    private final ExperienceRepository experience;
    private final JobCatalog jobs;
    private final AchievementCatalog achievements;

    public LadderService(Community community, ExperienceRepository experience, JobCatalog jobs,
                         AchievementCatalog achievements) {
        this.community = Objects.requireNonNull(community, "community");
        this.experience = Objects.requireNonNull(experience, "experience");
        this.jobs = Objects.requireNonNull(jobs, "jobs");
        this.achievements = Objects.requireNonNull(achievements, "achievements");
    }

    @Override
    public Page<CharacterEntry> characters(int breed, int page) {
        Community.View view = community.view();
        List<CharacterRow> rows = view.characters.stream().filter(row -> breed == 0 || row.breed() == breed).toList();
        return page(rows, page, (rank, row) -> new CharacterEntry(rank, character(view, row), row.experience()));
    }

    @Override
    public Page<GuildEntry> guilds(int page) {
        Community.View view = community.view();
        List<GuildRow> rows = view.guilds.values().stream()
                .sorted(Comparator.comparingLong(GuildRow::experience).reversed()
                        .thenComparing(row -> row.id().value())).toList();
        return page(rows, page, (rank, row) -> new GuildEntry(rank, row.id().value(), row.name(), row.emblem(),
                experience.load().levelFor(row.experience()).value(), row.experience(),
                view.members.get(row.id()).size()));
    }

    @Override
    public List<JobView> jobs() {
        Map<Integer, List<JobRow>> practitioners = community.view().practitioners;
        return jobs.jobs().stream().sorted(Comparator.comparing(Job::name))
                .map(job -> new JobView(job.id(), job.name(),
                        practitioners.getOrDefault(job.id(), List.of()).size()))
                .toList();
    }

    @Override
    public Page<JobEntry> job(int jobId, int page) {
        Community.View view = community.view();
        List<JobRow> rows = view.practitioners.getOrDefault(jobId, List.of()).stream()
                .sorted(Comparator.comparingInt(JobRow::level).thenComparingLong(JobRow::experience).reversed()
                        .thenComparing(row -> row.character().value())).toList();
        return page(rows, page, (rank, row) -> new JobEntry(rank, character(view, view.byId.get(row.character())),
                row.level(), row.experience()));
    }

    @Override
    public Page<AchievementEntry> achievements(int page) {
        Community.View view = community.view();
        Map<Integer, Integer> points = achievements.all().stream()
                .collect(Collectors.toMap(Achievement::id, Achievement::score, (first, second) -> first));
        List<Score> scores = view.characters.stream()
                .map(row -> score(row, view.achievements.getOrDefault(row.id(), List.of()), points))
                .filter(score -> score.points > 0)
                .sorted(Comparator.comparingInt(Score::points).reversed()).toList();
        return page(scores, page, (rank, score) -> new AchievementEntry(rank, character(view, score.row),
                score.points, score.earned));
    }

    private static Score score(CharacterRow row, List<AchievementRow> earned, Map<Integer, Integer> points) {
        List<Integer> known = earned.stream().map(AchievementRow::achievementId).filter(points::containsKey).toList();
        return new Score(row, known.stream().mapToInt(points::get).sum(), known.size());
    }

    private static CharacterView character(Community.View view, CharacterRow row) {
        return new CharacterView(row.name(), row.breed(), row.gender(), row.level(),
                view.guildOf(row.id()).map(guild -> new GuildLink(guild.id().value(), guild.name())).orElse(null));
    }

    private static <T, R> Page<R> page(List<T> all, int page, BiFunction<Integer, T, R> entry) {
        int pageCount = Math.max(1, (all.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        int current = Math.clamp(page, 1, pageCount);
        int from = (current - 1) * PAGE_SIZE;
        return new Page<>(IntStream.range(from, Math.min(all.size(), from + PAGE_SIZE))
                .mapToObj(index -> entry.apply(index + 1, all.get(index))).toList(), current, pageCount, all.size());
    }

    private record Score(CharacterRow row, int points, int earned) {
    }
}
