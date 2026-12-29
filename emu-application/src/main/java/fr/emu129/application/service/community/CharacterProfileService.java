package fr.emu129.application.service.community;

import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import fr.emu129.application.port.in.community.CharacterProfileUseCase;
import fr.emu129.application.port.out.AchievementCatalog;
import fr.emu129.application.port.out.CommunitySource.AchievementRow;
import fr.emu129.application.port.out.CommunitySource.CharacterRow;
import fr.emu129.application.port.out.CommunitySource.EquipmentRow;
import fr.emu129.application.port.out.CommunitySource.JobRow;
import fr.emu129.application.port.out.EncyclopediaTexts;
import fr.emu129.application.port.out.ItemTemplateRepository;
import fr.emu129.application.port.out.JobCatalog;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.achievement.Achievement;
import fr.emu129.domain.job.Job;

/** Les pages des personnages, tirées de la même lecture que les classements. */
public final class CharacterProfileService implements CharacterProfileUseCase {

    static final int LAST_ACHIEVEMENTS = 8;

    private final Community community;
    private final ItemTemplateRepository items;
    private final EncyclopediaTexts texts;
    private final JobCatalog jobs;
    private final AchievementCatalog achievements;
    private final ZoneId zone;

    /** @param zone fuseau dans lequel dater les succès */
    public CharacterProfileService(Community community, ItemTemplateRepository items, EncyclopediaTexts texts,
                                   JobCatalog jobs, AchievementCatalog achievements, ZoneId zone) {
        this.community = Objects.requireNonNull(community, "community");
        this.items = Objects.requireNonNull(items, "items");
        this.texts = Objects.requireNonNull(texts, "texts");
        this.jobs = Objects.requireNonNull(jobs, "jobs");
        this.achievements = Objects.requireNonNull(achievements, "achievements");
        this.zone = Objects.requireNonNull(zone, "zone");
    }

    @Override
    public Optional<Profile> profile(String name) {
        Community.View view = community.view();
        return view.characters.stream().filter(row -> row.name().equalsIgnoreCase(name))
                .filter(row -> !view.hidden.contains(row.id())).findFirst().map(row -> profile(view, row));
    }

    @Override
    public List<OwnProfile> own(AccountId account) {
        Community.View view = community.view();
        return view.characters.stream().filter(row -> row.account().equals(account))
                .map(row -> new OwnProfile(row.name(), view.hidden.contains(row.id()))).toList();
    }

    @Override
    public boolean hide(AccountId account, String name, boolean hidden) {
        Optional<CharacterRow> own = community.view().characters.stream()
                .filter(row -> row.account().equals(account) && row.name().equalsIgnoreCase(name)).findFirst();
        own.ifPresent(row -> community.hideProfile(row.id(), hidden));
        return own.isPresent();
    }

    private Profile profile(Community.View view, CharacterRow row) {
        Map<Integer, Achievement> known = achievements.all().stream()
                .collect(Collectors.toMap(Achievement::id, Function.identity(), (first, second) -> first));
        List<AchievementRow> earned = view.achievements.getOrDefault(row.id(), List.of()).stream()
                .filter(achievement -> known.containsKey(achievement.achievementId()))
                .sorted(Comparator.comparing(AchievementRow::earnedAt).reversed()).toList();
        return new Profile(view.show(row), row.experience(), row.colors(),
                view.equipment.getOrDefault(row.id(), List.of()).stream()
                        .sorted(Comparator.comparingInt(EquipmentRow::position))
                        .flatMap(worn -> equipped(worn).stream()).toList(),
                jobs(view.jobsOf.getOrDefault(row.id(), List.of())),
                earned.stream().mapToInt(achievement -> known.get(achievement.achievementId()).score()).sum(),
                earned.size(), known.size(), last(earned, known));
    }

    private Optional<Equipped> equipped(EquipmentRow worn) {
        return items.findById(worn.templateId()).map(item -> new Equipped(worn.position(), item.id(), item.name(),
                item.level(), texts.itemImage(item.id()).orElse("")));
    }

    private List<JobLevel> jobs(List<JobRow> practised) {
        Map<Integer, String> names = jobs.jobs().stream().collect(Collectors.toMap(Job::id, Job::name));
        return practised.stream().filter(job -> names.containsKey(job.jobId()))
                .sorted(Comparator.comparingInt(JobRow::level).reversed().thenComparing(JobRow::jobId))
                .map(job -> new JobLevel(job.jobId(), names.get(job.jobId()), job.level())).toList();
    }

    private List<Earned> last(List<AchievementRow> earned, Map<Integer, Achievement> known) {
        Map<Integer, String> names = achievements.names();
        return earned.stream().filter(achievement -> names.containsKey(achievement.achievementId()))
                .limit(LAST_ACHIEVEMENTS)
                .map(achievement -> new Earned(names.get(achievement.achievementId()),
                        known.get(achievement.achievementId()).score(),
                        achievement.earnedAt().atZone(zone).toLocalDate()))
                .toList();
    }
}
