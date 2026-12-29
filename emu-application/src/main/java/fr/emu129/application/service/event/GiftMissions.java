package fr.emu129.application.service.event;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.Function;
import java.util.random.RandomGenerator;
import java.util.stream.Collectors;

import fr.emu129.application.port.out.EventRepository;
import fr.emu129.application.port.out.ItemTemplateRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.item.Gifts;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.quest.Quests;
import fr.emu129.domain.calendar.GiftMission;
import fr.emu129.domain.calendar.StolenCrate;
import fr.emu129.domain.calendar.WorldEvent;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.Kennel;
import fr.emu129.domain.quest.QuestProgress;

/**
 * Les missions de Félix Nowel : il désigne au hasard un gardien de donjon qui a volé une caisse de jouets, du niveau du
 * joueur, et l'échange contre un cadeau. On peut changer d'ordre de mission au bout de deux heures, et en redemander un
 * le lendemain de sa réussite.
 */
public final class GiftMissions {

    static final int FELIX = 1232;
    static final int MISSION_ORDER = 10915;
    static final int CONGRATULATIONS = 10916;
    /** « C'est terrible, vraiment terrible… » */
    static final int PLEA_QUESTION = 7603;
    /** « Je te reconnais. (…) Tu t'en sors ? » */
    static final int ONGOING_QUESTION = 7607;
    /** « J'attends des nouvelles des autres aventuriers (…). Repasse me voir plus tard. » */
    static final int LATER_QUESTION = 7612;
    static final Duration BEFORE_ANOTHER_ORDER = Duration.ofHours(2);
    static final Duration BEFORE_ANOTHER_MISSION = Duration.ofHours(24);

    private static final int SECONDS_PER_MINUTE = 60;

    private final WorldEvents events;
    private final Map<Integer, GiftMission> missions;
    private final Quests quests;
    private final Inventories inventories;
    private final Gifts gifts;
    private final ItemTemplateRepository templates;
    private final PresenceRegistry presence;
    private final Clock clock;
    private final RandomGenerator random;

    public GiftMissions(WorldEvents events, EventRepository repository, Quests quests, Inventories inventories,
                        Gifts gifts, ItemTemplateRepository templates, PresenceRegistry presence, Clock clock,
                        RandomGenerator random) {
        this.events = Objects.requireNonNull(events, "events");
        this.missions = repository.findGiftMissions().stream()
                .collect(Collectors.toUnmodifiableMap(GiftMission::questId, Function.identity()));
        this.quests = Objects.requireNonNull(quests, "quests");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.gifts = Objects.requireNonNull(gifts, "gifts");
        this.templates = Objects.requireNonNull(templates, "templates");
        this.presence = Objects.requireNonNull(presence, "presence");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.random = Objects.requireNonNull(random, "random");
    }

    /** Ce que lui dit Félix ; vide pour tout autre personnage. */
    public OptionalInt greetingFor(OnlinePlayer player, int npcTemplateId) {
        if (npcTemplateId != FELIX) {
            return OptionalInt.empty();
        }
        CharacterId id = player.character().id();
        if (ongoing(id).isPresent()) {
            return OptionalInt.of(ONGOING_QUESTION);
        }
        return OptionalInt.of(mayAssign(id) ? PLEA_QUESTION : LATER_QUESTION);
    }

    /** Vrai s'il peut recevoir un ordre de mission, ou en changer. */
    public boolean mayAssign(CharacterId characterId) {
        if (suitable(characterId).isEmpty()) {
            return false;
        }
        return ongoing(characterId).isPresent()
                ? orderedAt(characterId).map(moment -> isOver(moment, BEFORE_ANOTHER_ORDER)).orElse(true)
                : quests.progressOf(characterId).stream().filter(progress -> missions.containsKey(progress.questId()))
                        .flatMap(progress -> progress.finishedAt().stream())
                        .allMatch(moment -> isOver(moment, BEFORE_ANOTHER_MISSION));
    }

    /** Lui désigne un voleur, à la place de celui qu'il cherchait s'il en avait un. */
    public void assign(CharacterId characterId) {
        if (!mayAssign(characterId)) {
            return;
        }
        List<GiftMission> candidates = suitable(characterId);
        ongoing(characterId).ifPresent(current -> quests.forget(characterId, current.questId()));
        clearPapers(characterId);
        GiftMission chosen = candidates.get(random.nextInt(candidates.size()));
        // Faite un autre jour, elle recommence comme si elle ne l'avait jamais été.
        quests.forget(characterId, chosen.questId());
        quests.start(characterId, chosen.questId());
        giveDated(characterId, MISSION_ORDER);
    }

    /** Un joueur a vaincu des monstres : le voleur qu'il cherchait lui rend une caisse. */
    public void defeated(CharacterId winner, Map<Integer, Integer> species) {
        if (events.isRunning(WorldEvent.CHRISTMAS)
                && ongoing(winner).filter(mission -> species.containsKey(mission.monsterId())).isPresent()
                && crateOf(winner).isEmpty()) {
            gifts.giveItem(winner, StolenCrate.rendered(inventories.of(winner).wornTemplateIds()).templateId(), 1, false);
        }
    }

    /** Vrai s'il rapporte la caisse du voleur qu'il devait vaincre. */
    public boolean bringsCrate(CharacterId characterId) {
        return crateOf(characterId).isPresent() && quests.progressOf(characterId).stream()
                .anyMatch(progress -> isOngoingMission(progress) && !progress.completedObjectives().isEmpty());
    }

    /** Félix reprend la caisse, qui vaut un cadeau à sa taille. */
    public void returnCrate(CharacterId characterId) {
        crateOf(characterId).ifPresent(crate -> {
            clearPapers(characterId);
            gifts.giveItem(characterId, crate.giftTemplateId(), 1, false);
            giveDated(characterId, CONGRATULATIONS);
        });
    }

    private Optional<StolenCrate> crateOf(CharacterId characterId) {
        Inventory inventory = inventories.of(characterId);
        return Arrays.stream(StolenCrate.values()).filter(crate -> inventory.carried(crate.templateId()) > 0)
                .findFirst();
    }

    /** Les autres missions de son niveau. */
    private List<GiftMission> suitable(CharacterId characterId) {
        int level = presence.find(characterId).map(player -> player.character().level().value()).orElse(0);
        Optional<GiftMission> current = ongoing(characterId);
        return missions.values().stream().filter(mission -> mission.suits(level))
                .filter(mission -> !current.equals(Optional.of(mission))).toList();
    }

    private Optional<GiftMission> ongoing(CharacterId characterId) {
        return quests.progressOf(characterId).stream().filter(this::isOngoingMission).findFirst()
                .map(progress -> missions.get(progress.questId()));
    }

    private boolean isOngoingMission(QuestProgress progress) {
        return progress.ongoing() && missions.containsKey(progress.questId());
    }

    /** Quand il a reçu son ordre de mission ; vide s'il ne l'a plus. */
    private Optional<Instant> orderedAt(CharacterId characterId) {
        return inventories.of(characterId).items().stream().filter(item -> item.template().id() == MISSION_ORDER)
                .map(Item::effects).flatMap(List::stream)
                .filter(effect -> effect.effectId() == Kennel.RECEIVED_EFFECT).findFirst()
                .map(effect -> Instant.ofEpochSecond((long) effect.min() * SECONDS_PER_MINUTE));
    }

    private boolean isOver(Instant since, Duration wait) {
        return !since.plus(wait).isAfter(clock.instant());
    }

    /** Les caisses et les papiers d'une mission passée ne servent plus à rien. */
    private void clearPapers(CharacterId characterId) {
        Arrays.stream(StolenCrate.values()).map(StolenCrate::templateId).forEach(crate -> discard(characterId, crate));
        discard(characterId, MISSION_ORDER);
        discard(characterId, CONGRATULATIONS);
    }

    private void discard(CharacterId characterId, int templateId) {
        int carried = inventories.of(characterId).carried(templateId);
        if (carried > 0) {
            inventories.take(characterId, templateId, carried);
        }
    }

    private void giveDated(CharacterId characterId, int templateId) {
        ItemEffect received = ItemEffect.fixed(Kennel.RECEIVED_EFFECT,
                Math.toIntExact(clock.instant().getEpochSecond() / SECONDS_PER_MINUTE));
        templates.findById(templateId).ifPresent(template ->
                inventories.give(characterId, template, 1, List.of(received)));
    }
}
