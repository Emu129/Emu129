package fr.emu129.application.service.hunt;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.random.RandomGenerator;

import fr.emu129.application.port.in.hunt.HuntUseCase;
import fr.emu129.application.port.out.FightScheduler;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.HuntRepository;
import fr.emu129.application.port.out.ItemTemplateRepository;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.character.Allegiances;
import fr.emu129.application.service.character.Progressions;
import fr.emu129.application.service.item.Gifts;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.alignment.Allegiance;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.fight.FightRewards;
import fr.emu129.domain.hunt.Hunt;
import fr.emu129.domain.hunt.HuntMark;
import fr.emu129.domain.hunt.HuntRules;
import fr.emu129.domain.hunt.HuntSearchStatus;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.UseAction;
import fr.emu129.domain.world.GameMap;

/**
 * Les traques. Un joueur demande une cible à la fenêtre d'alignement ou à un membre de la famille Sacre, puis doit la
 * battre dans une agression ; ses ordres d'exécution lui disent où elle est. Les recherches ne vivent qu'en mémoire ;
 * les contrats sont enregistrés. Un combat qui finit appelle ce service : rien ici n'interroge un combat.
 */
public final class HuntService implements HuntUseCase, HuntScrolls, HuntSpoils {

    static final int ORDER_TEMPLATE = 10_085;
    static final int ORDERS_PER_CONTRACT = 25;
    /** Parchemin de prime et Ordres des Sacre, remis avec le contrat. */
    static final List<Integer> CONTRACT_PAPERS = List.of(9_917, 10_621);
    static final int PEVETON_TEMPLATE = 10_275;
    /** Temps pendant lequel une cible trouvée reste réservée. */
    static final Duration OFFER_TIME = Duration.ofMinutes(1);
    static final Duration SEARCH_PACE = Duration.ofSeconds(5);
    private static final String NOBODY = "Aucun ennemi de votre niveau n'est disponible pour l'instant.";

    private final PresenceRegistry presence;
    private final MapRepository maps;
    private final Allegiances allegiances;
    private final HuntRepository hunts;
    private final ItemTemplateRepository templates;
    private final Inventories inventories;
    private final Gifts gifts;
    private final Progressions progressions;
    private final FightScheduler scheduler;
    private final Clock clock;
    private final RandomGenerator random;
    /** Les recherches en cours, et la cible réservée à chaque chasseur. */
    private final Map<CharacterId, Optional<Offer>> searches = new HashMap<>();
    private boolean ticking;

    private record Offer(CharacterId targetId, Instant expiresAt) {
    }

    public HuntService(PresenceRegistry presence, MapRepository maps, Allegiances allegiances, HuntRepository hunts,
                       ItemTemplateRepository templates, Inventories inventories, Gifts gifts,
                       Progressions progressions, FightScheduler scheduler, Clock clock, RandomGenerator random) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.maps = Objects.requireNonNull(maps, "maps");
        this.allegiances = Objects.requireNonNull(allegiances, "allegiances");
        this.hunts = Objects.requireNonNull(hunts, "hunts");
        this.templates = Objects.requireNonNull(templates, "templates");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.gifts = Objects.requireNonNull(gifts, "gifts");
        this.progressions = Objects.requireNonNull(progressions, "progressions");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.random = Objects.requireNonNull(random, "random");
    }

    // ------------------------------------------------------------------ chercher une cible

    @Override
    public synchronized void enterGame(CharacterId characterId) {
        current(characterId).ifPresent(hunt -> tell(characterId,
                new GameNotification.HuntTargetChanged(Optional.of(hunt.targetId()))));
    }

    @Override
    public synchronized void leaveGame(CharacterId characterId) {
        searches.remove(characterId);
    }

    @Override
    public synchronized void search(CharacterId characterId) {
        Optional<OnlinePlayer> hunter = presence.find(characterId);
        if (hunter.isEmpty() || searches.containsKey(characterId) || !mayHunt(hunter.get())) {
            return;
        }
        searches.put(characterId, Optional.empty());
        tellStatus(characterId, HuntSearchStatus.NOT_SEARCHING, HuntSearchStatus.WAITING_FOR_TARGET);
        if (!offerTarget(hunter.get())) {
            inform(characterId, NOBODY + " La recherche continue.");
        }
        keepTicking();
    }

    @Override
    public synchronized void cancel(CharacterId characterId) {
        Optional<Offer> offer = searches.remove(characterId);
        if (offer != null) {
            tellStatus(characterId, statusOf(offer), HuntSearchStatus.LEFT);
        }
    }

    @Override
    public synchronized void accept(CharacterId characterId) {
        Optional<OnlinePlayer> hunter = presence.find(characterId);
        Optional<Offer> offer = searches.getOrDefault(characterId, Optional.empty());
        if (hunter.isEmpty() || offer.isEmpty()) {
            return;
        }
        Optional<OnlinePlayer> target = targetOf(hunter.get(), offer.get());
        if (target.isEmpty()) {
            searches.put(characterId, Optional.empty());
            tellStatus(characterId, HuntSearchStatus.TARGET_FOUND, HuntSearchStatus.WAITING_FOR_TARGET);
            return;
        }
        searches.remove(characterId);
        begin(hunter.get(), target.get());
        tellStatus(characterId, HuntSearchStatus.TARGET_FOUND, HuntSearchStatus.STARTED);
    }

    /** Un membre de la famille Sacre lui donne aussitôt une cible, s'il y en a une. */
    public synchronized void hire(CharacterId characterId) {
        Optional<OnlinePlayer> hunter = presence.find(characterId);
        if (hunter.isEmpty() || !mayHunt(hunter.get())) {
            return;
        }
        pickTarget(hunter.get()).ifPresentOrElse(target -> {
            cancel(characterId);
            begin(hunter.get(), target);
        }, () -> inform(characterId, NOBODY));
    }

    /** Peut-il demander un contrat ? S'il ne le peut pas, il apprend pourquoi. */
    private boolean mayHunt(OnlinePlayer hunter) {
        CharacterId id = hunter.character().id();
        Allegiance allegiance = allegiances.of(id);
        Duration wait = hunts.findByHunter(id).stream().findFirst()
                .map(last -> last.untilNextContract(clock.instant())).orElse(Duration.ZERO);
        Optional<String> refusal = Optional.empty();
        if (allegiance.alignment() != Alignment.BONTA && allegiance.alignment() != Alignment.BRAKMAR) {
            refusal = Optional.of("Seuls les citoyens de Bonta et de Brâkmar peuvent lancer une traque.");
        } else if (hunter.character().level().value() < HuntRules.MIN_LEVEL) {
            refusal = Optional.of("Il faut être au moins de niveau " + HuntRules.MIN_LEVEL
                    + " pour lancer une traque.");
        } else if (!allegiance.wingsShown()) {
            refusal = Optional.of("Déployez vos ailes pour lancer une traque.");
        } else if (wait.isPositive()) {
            refusal = Optional.of("Vous pourrez lancer une nouvelle traque dans " + minutes(wait) + " min.");
        }
        refusal.ifPresent(text -> inform(id, text));
        return refusal.isEmpty();
    }

    /** Minutes entamées. */
    private static long minutes(Duration wait) {
        return wait.plusMinutes(1).minusMillis(1).toMinutes();
    }

    private void keepTicking() {
        if (!ticking && !searches.isEmpty()) {
            ticking = true;
            scheduler.schedule(SEARCH_PACE, this::tick);
        }
    }

    private synchronized void tick() {
        ticking = false;
        try {
            List.copyOf(searches.keySet()).forEach(this::advance);
        } finally {
            keepTicking();
        }
    }

    private void advance(CharacterId characterId) {
        Optional<Offer> offer = searches.get(characterId);
        Optional<OnlinePlayer> hunter = presence.find(characterId);
        if (hunter.isEmpty()) {
            searches.remove(characterId);
        } else if (!allegiances.of(characterId).wingsShown()) {
            cancel(characterId);
        } else if (offer.isEmpty()) {
            if (!hunter.get().fighting()) {
                offerTarget(hunter.get());
            }
        } else if (!clock.instant().isBefore(offer.get().expiresAt())) {
            searches.remove(characterId);
            tellStatus(characterId, HuntSearchStatus.TARGET_FOUND, HuntSearchStatus.TIMED_OUT);
        } else if (targetOf(hunter.get(), offer.get()).isEmpty()) {
            searches.put(characterId, Optional.empty());
            tellStatus(characterId, HuntSearchStatus.TARGET_FOUND, HuntSearchStatus.WAITING_FOR_TARGET);
        }
    }

    private boolean offerTarget(OnlinePlayer hunter) {
        Optional<OnlinePlayer> target = pickTarget(hunter);
        CharacterId id = hunter.character().id();
        target.ifPresent(found -> {
            searches.put(id, Optional.of(new Offer(found.character().id(), clock.instant().plus(OFFER_TIME))));
            tellStatus(id, HuntSearchStatus.WAITING_FOR_TARGET, HuntSearchStatus.TARGET_FOUND);
        });
        return target.isPresent();
    }

    private Optional<OnlinePlayer> pickTarget(OnlinePlayer hunter) {
        Instant now = clock.instant();
        List<CharacterId> resting = hunts.findByHunter(hunter.character().id()).stream()
                .filter(hunt -> hunt.restsTarget(now)).map(Hunt::targetId).toList();
        List<OnlinePlayer> targets = presence.all().stream()
                .filter(player -> canHunt(hunter, player) && !resting.contains(player.character().id()))
                .toList();
        return targets.isEmpty() ? Optional.empty() : Optional.of(targets.get(random.nextInt(targets.size())));
    }

    /** La cible réservée, si elle peut encore être chassée. */
    private Optional<OnlinePlayer> targetOf(OnlinePlayer hunter, Offer offer) {
        return presence.find(offer.targetId()).filter(target -> canHunt(hunter, target));
    }

    private boolean canHunt(OnlinePlayer hunter, OnlinePlayer target) {
        return HuntRules.canHunt(hunter.character().level().value(), allegiances.of(hunter.character().id()),
                target.character().level().value(), allegiances.of(target.character().id()));
    }

    private static HuntSearchStatus statusOf(Optional<Offer> offer) {
        return offer.isPresent() ? HuntSearchStatus.TARGET_FOUND : HuntSearchStatus.WAITING_FOR_TARGET;
    }

    // ------------------------------------------------------------------ le contrat

    /** Le contrat en cours de ce joueur. */
    public Optional<Hunt> current(CharacterId hunterId) {
        return hunts.findByHunter(hunterId).stream().filter(Hunt::isRunning).findFirst();
    }

    /** Ce joueur peut redemander tout de suite un contrat, et sur n'importe qui. Vrai s'il en avait eu. */
    public synchronized boolean reset(CharacterId hunterId) {
        if (hunts.findByHunter(hunterId).isEmpty()) {
            return false;
        }
        current(hunterId).ifPresent(hunt -> close(hunt, Hunt.Outcome.ABANDONED));
        hunts.forget(hunterId);
        return true;
    }

    private void begin(OnlinePlayer hunter, OnlinePlayer target) {
        CharacterId id = hunter.character().id();
        current(id).ifPresent(former -> close(former, Hunt.Outcome.ABANDONED));
        hunts.save(Hunt.starting(id, target.character().id(), clock.instant()));
        templates.findById(ORDER_TEMPLATE).ifPresent(order ->
                inventories.give(id, order, ORDERS_PER_CONTRACT, markOf(target)));
        CONTRACT_PAPERS.forEach(paper -> gifts.giveItem(id, paper, 1, false));
        tell(id, new GameNotification.HuntTargetChanged(Optional.of(target.character().id())));
        inform(id, "Votre cible est " + nameOf(target) + ", niveau " + target.character().level().value()
                + ". Vos ordres d'exécution vous indiquent où la trouver.");
        pointTo(id, target);
    }

    /** Le contrat s'achève : ses papiers et les ordres d'exécution qui restent ne servent plus. */
    private void close(Hunt hunt, Hunt.Outcome outcome) {
        hunts.save(hunt.ended(outcome));
        takeAll(hunt.hunterId(), ORDER_TEMPLATE);
        CONTRACT_PAPERS.forEach(paper -> takeAll(hunt.hunterId(), paper));
        tell(hunt.hunterId(), new GameNotification.HuntTargetChanged(Optional.empty()));
        tell(hunt.hunterId(), new GameNotification.CompassCleared());
    }

    private void takeAll(CharacterId id, int templateId) {
        int left = inventories.of(id).items().stream()
                .filter(item -> item.template().id() == templateId).mapToInt(Item::quantity).sum();
        if (left > 0) {
            inventories.take(id, templateId, left);
        }
    }

    @Override
    public synchronized Map<CharacterId, FightRewards.Reward> settle(List<CharacterId> winners,
                                                                    List<CharacterId> losers) {
        Map<CharacterId, FightRewards.Reward> rewards = new HashMap<>();
        for (CharacterId winner : winners) {
            current(winner).filter(hunt -> losers.contains(hunt.targetId())).ifPresent(hunt -> {
                close(hunt, Hunt.Outcome.WON);
                rewards.merge(winner, pay(winner, HuntRules.hunterExperience(levelOf(winner)),
                        HuntRules.HUNTER_KAMAS, HuntRules.HUNTER_PEVETONS), HuntService::sum);
            });
        }
        for (CharacterId loser : losers) {
            current(loser).filter(hunt -> winners.contains(hunt.targetId())).ifPresent(hunt -> {
                close(hunt, Hunt.Outcome.LOST);
                CharacterId hunted = hunt.targetId();
                rewards.merge(hunted, pay(hunted, HuntRules.targetExperience(levelOf(hunted)), 0,
                        HuntRules.TARGET_PEVETONS), HuntService::sum);
            });
        }
        return Map.copyOf(rewards);
    }

    private FightRewards.Reward pay(CharacterId id, long experience, long kamas, int pevetons) {
        long gained = progressions.isExperienceLocked(id) ? 0 : experience;
        progressions.gainExperience(id, gained);
        if (kamas > 0) {
            gifts.giveKamas(id, kamas);
        }
        gifts.giveItem(id, PEVETON_TEMPLATE, pevetons, false);
        return new FightRewards.Reward(gained, kamas, Map.of(PEVETON_TEMPLATE, pevetons));
    }

    private static FightRewards.Reward sum(FightRewards.Reward one, FightRewards.Reward other) {
        return new FightRewards.Reward(one.experience() + other.experience(), one.kamas() + other.kamas(),
                Map.of(PEVETON_TEMPLATE, one.items().get(PEVETON_TEMPLATE) + other.items().get(PEVETON_TEMPLATE)));
    }

    private int levelOf(CharacterId id) {
        return progressions.find(id).map(character -> character.level().value()).orElse(1);
    }

    // ------------------------------------------------------------------ les parchemins

    @Override
    public synchronized boolean mark(OnlinePlayer user, OnlinePlayer target, UseAction.MarkTarget scroll,
                                     Runnable consume) {
        CharacterId id = user.character().id();
        if (!HuntRules.canSearchFor(allegiances.of(id).alignment(),
                allegiances.of(target.character().id()).alignment())) {
            inform(id, "Visez un joueur du camp ennemi pour inscrire son nom sur ce parchemin.");
            return false;
        }
        return templates.findById(scroll.boundTemplateId()).map(bound -> {
            consume.run();
            inventories.give(id, bound, scroll.quantity(), markOf(target));
            return true;
        }).orElse(false);
    }

    @Override
    public boolean locate(OnlinePlayer user, String name, Runnable consume) {
        CharacterId id = user.character().id();
        Optional<OnlinePlayer> target = presence.findByName(name);
        if (target.isEmpty() || mapOf(target.get()).isEmpty()) {
            tell(id, new GameNotification.HuntTargetNotFound());
            return false;
        }
        consume.run();
        pointTo(id, target.get());
        return true;
    }

    private List<ItemEffect> markOf(OnlinePlayer target) {
        return HuntMark.of(nameOf(target), target.character().level().value(),
                allegiances.of(target.character().id()));
    }

    /** Montre sur sa boussole, et dans le tchat, où se trouve cette cible. */
    private void pointTo(CharacterId id, OnlinePlayer target) {
        mapOf(target).ifPresent(map -> {
            tell(id, new GameNotification.CompassPointed(map.coordinates()));
            inform(id, nameOf(target) + " se trouve en [" + map.coordinates().x() + ", " + map.coordinates().y()
                    + "].");
        });
    }

    private Optional<GameMap> mapOf(OnlinePlayer player) {
        return maps.findById(player.mapId());
    }

    // ------------------------------------------------------------------ annonces

    private void tellStatus(CharacterId id, HuntSearchStatus before, HuntSearchStatus after) {
        Optional<Hunt.Outcome> last = hunts.findByHunter(id).stream().map(Hunt::outcome).findFirst();
        tell(id, new GameNotification.HuntSearchChanged(before, after, last));
    }

    private static String nameOf(OnlinePlayer player) {
        return player.character().name().value();
    }

    private void inform(CharacterId id, String text) {
        tell(id, new GameNotification.Information(text));
    }

    private void tell(CharacterId id, GameNotification notification) {
        presence.find(id).ifPresent(player -> player.connection().notify(notification));
    }
}
