package fr.emu129.application.service.exchange;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import fr.emu129.application.port.in.exchange.JointCraftUseCase;
import fr.emu129.application.port.in.exchange.WorkshopOpening;
import fr.emu129.application.port.out.FightScheduler;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.InteractiveObjectRepository;
import fr.emu129.application.port.out.JointCraftEvent;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.job.Jobs;
import fr.emu129.application.service.job.Workshops;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.exchange.CraftPayment;
import fr.emu129.domain.exchange.TradeOffer;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemId;
import fr.emu129.domain.job.Forgemagic;
import fr.emu129.domain.job.CharacterJob;
import fr.emu129.domain.job.JobOptions;
import fr.emu129.domain.job.JobSkill;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCell;
import fr.emu129.domain.world.MapLayout;
import fr.emu129.domain.world.Skill;

/**
 * Le travail à deux. Comme les hôtels de vente, il partage le verrou et les règles d'exclusion de
 * {@link ExchangeService} : un même objet ne peut pas partir à deux endroits à la fois.
 */
public final class JointCraftService implements JointCraftUseCase {

    private final ExchangeService exchanges;
    private final PresenceRegistry presence;
    private final Inventories inventories;
    private final Jobs jobs;
    private final Workshops workshops;
    private final MapRepository maps;
    private final InteractiveObjectRepository objects;
    private final FightScheduler scheduler;
    /** Artisans en mode public ; ils en sortent en quittant le jeu. */
    private final Set<CharacterId> publicCrafters = ConcurrentHashMap.newKeySet();
    /** Artisans dont les clients de la carte affichent les services : il faudra les leur retirer. */
    private final Set<CharacterId> offering = ConcurrentHashMap.newKeySet();

    public JointCraftService(ExchangeService exchanges, PresenceRegistry presence, Inventories inventories, Jobs jobs,
                             Workshops workshops, MapRepository maps, InteractiveObjectRepository objects,
                             FightScheduler scheduler) {
        this.exchanges = Objects.requireNonNull(exchanges, "exchanges");
        this.presence = Objects.requireNonNull(presence, "presence");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.jobs = Objects.requireNonNull(jobs, "jobs");
        this.workshops = Objects.requireNonNull(workshops, "workshops");
        this.maps = Objects.requireNonNull(maps, "maps");
        this.objects = Objects.requireNonNull(objects, "objects");
        this.scheduler = Objects.requireNonNull(scheduler, "scheduler");
        inventories.onWeaponChanged(this::refresh);
    }

    // ------------------------------------------------------------------ se faire connaître

    @Override
    public void setPublic(CharacterId characterId, boolean enabled) {
        boolean changed = enabled && presence.find(characterId).isPresent() ? publicCrafters.add(characterId)
                : publicCrafters.remove(characterId);
        if (changed) {
            craftJobsOf(characterId).forEach(job ->
                    tell(characterId, new JointCraftEvent.Referenced(job.jobId(), enabled)));
        }
        tell(characterId, new JointCraftEvent.PublicModeChanged(publicCrafters.contains(characterId)));
        if (!enabled) {
            presence.find(characterId).ifPresent(player -> {
                show(player, List.of());
                updateBooks(player, List.of());
            });
        }
        refresh(characterId);
    }

    @Override
    public void discover(CharacterId characterId) {
        Optional<OnlinePlayer> newcomer = presence.find(characterId);
        if (newcomer.isEmpty()) {
            return;
        }
        presence.playersOn(newcomer.get().mapId()).stream()
                .filter(other -> !other.character().id().equals(characterId) && isPublic(other))
                .forEach(other -> {
                    List<Integer> skills = skillsWithinReach(other);
                    if (!skills.isEmpty()) {
                        tell(characterId, new JointCraftEvent.CrafterSkillsChanged(other.character().id(), skills));
                    }
                });
        // Sur une nouvelle carte, aucun client n'affiche encore ses services.
        offering.remove(characterId);
        refresh(characterId);
    }

    /** L'artisan voit toujours ce qu'il peut proposer ; les autres seulement s'il est en mode public. */
    @Override
    public void refresh(CharacterId characterId) {
        Optional<OnlinePlayer> player = presence.find(characterId);
        if (player.isEmpty()) {
            publicCrafters.remove(characterId);
            offering.remove(characterId);
            return;
        }
        List<Integer> skills = skillsWithinReach(player.get());
        if (isPublic(player.get())) {
            updateBooks(player.get(), skills);
        }
        boolean offered = skills.isEmpty() ? offering.remove(characterId) : offering.add(characterId);
        if (skills.isEmpty() && !offered) {
            return;
        }
        tell(characterId, new JointCraftEvent.CrafterSkillsChanged(characterId, skills));
        if (isPublic(player.get())) {
            show(player.get(), skills);
        }
    }

    @Override
    public void changeOptions(CharacterId characterId, int index, int conditions, int minSlots) {
        if (!JobOptions.areValid(conditions, minSlots)) {
            return;
        }
        jobs.changeOptions(characterId, index, new JobOptions(conditions, minSlots));
        refresh(characterId);
    }

    // ------------------------------------------------------------------ liste des artisans

    @Override
    public void showCrafters(CharacterId characterId, int jobId) {
        synchronized (exchanges) {
            if (exchanges.activityOf(characterId, CrafterBook.class).isEmpty()) {
                return;
            }
            exchanges.begin(characterId, new CrafterBook(jobId));
            publicCrafters.stream().flatMap(id -> presence.find(id).stream())
                    .sorted(Comparator.comparing(player -> player.character().name().value()))
                    .forEach(player -> listing(player, jobId, skillsWithinReach(player))
                            .ifPresent(listed -> tell(characterId, listed)));
        }
    }

    /** Les joueurs qui regardent la liste d'un de ses métiers le voient arriver, se déplacer ou partir. */
    private void updateBooks(OnlinePlayer crafter, List<Integer> skills) {
        CharacterId crafterId = crafter.character().id();
        synchronized (exchanges) {
            exchanges.occupiedWith(CrafterBook.class).forEach((reader, book) ->
                    listing(crafter, book.jobId(), skills).ifPresent(listed -> tell(reader, isPublic(crafter) ? listed
                            : new JointCraftEvent.CrafterUnlisted(crafterId, book.jobId()))));
        }
    }

    /** @param skills ce qu'il peut faire là où il est, de son métier du moment */
    private Optional<JointCraftEvent> listing(OnlinePlayer crafter, int jobId, List<Integer> skills) {
        CharacterId crafterId = crafter.character().id();
        boolean inWorkshop = !skills.isEmpty() && jobs.currentJob(crafterId).equals(OptionalInt.of(jobId));
        return craftJobsOf(crafterId).filter(job -> job.jobId() == jobId).findFirst().map(job ->
                new JointCraftEvent.CrafterListed(crafter.toActor(), job, crafter.mapId(), inWorkshop));
    }

    /** Ses métiers qui ont un atelier ; ceux qui ne font que récolter ne vont pas dans la liste. */
    private Stream<CharacterJob> craftJobsOf(CharacterId characterId) {
        return jobs.of(characterId).all().stream().filter(job -> jobs.catalog().skillsOf(job.jobId()).stream()
                .anyMatch(skill -> !skill.isHarvest()));
    }

    private boolean isPublic(OnlinePlayer player) {
        return publicCrafters.contains(player.character().id());
    }

    private void show(OnlinePlayer crafter, List<Integer> skills) {
        CharacterId crafterId = crafter.character().id();
        presence.playersOn(crafter.mapId()).stream()
                .map(other -> other.character().id())
                .filter(other -> !other.equals(crafterId))
                .forEach(other -> tell(other, new JointCraftEvent.CrafterSkillsChanged(crafterId, skills)));
    }

    /** Les compétences d'atelier du métier dont il porte l'outil, pour les ateliers à quelques pas de lui. */
    private List<Integer> skillsWithinReach(OnlinePlayer player) {
        OptionalInt job = jobs.currentJob(player.character().id());
        if (job.isEmpty()) {
            return List.of();
        }
        Map<Integer, Integer> objectTypes = new HashMap<>();
        jobs.catalog().skillsOf(job.getAsInt()).stream().filter(skill -> !skill.isHarvest()).map(JobSkill::skillId)
                .forEach(skillId -> objects.findSkill(skillId).map(Skill::objectTypeId)
                        .ifPresent(type -> objectTypes.put(skillId, type)));
        Optional<GameMap> map = objectTypes.isEmpty() ? Optional.empty() : maps.findById(player.mapId());
        if (map.isEmpty()) {
            return List.of();
        }
        MapLayout layout = MapLayout.of(map.get());
        Set<Integer> around = layout.cells().stream()
                .filter(cell -> cell.hasInteractiveObject() && layout.areClose(cell.id(), player.cellId()))
                .map(MapCell::interactiveObject).distinct()
                .flatMap(graphic -> objects.findTypeOfGraphic(graphic).stream())
                .collect(Collectors.toSet());
        return objectTypes.entrySet().stream().filter(entry -> around.contains(entry.getValue()))
                .map(Map.Entry::getKey).sorted().toList();
    }

    // ------------------------------------------------------------------ travailler ensemble

    @Override
    public Request request(CharacterId characterId, long targetId, int skillId, boolean asCrafter) {
        synchronized (exchanges) {
            Optional<OnlinePlayer> player = presence.find(characterId).filter(JointCraftService::isAvailable);
            Optional<OnlinePlayer> target = targetId <= 0 || targetId == characterId.value() ? Optional.empty()
                    : presence.find(new CharacterId(targetId)).filter(JointCraftService::isAvailable);
            if (player.isEmpty() || target.isEmpty() || target.get().mapId() != player.get().mapId()
                    || !asCrafter && !isPublic(target.get())) {
                return Request.UNKNOWN_TARGET;
            }
            OnlinePlayer crafter = asCrafter ? player.get() : target.get();
            CharacterId crafterId = crafter.character().id();
            CharacterId clientId = (asCrafter ? target.get() : player.get()).character().id();
            if (exchanges.isBusy(crafterId) || exchanges.isBusy(clientId)) {
                return Request.BUSY;
            }
            if (!(workshops.access(crafterId, skillId) instanceof WorkshopOpening.Opened opened)) {
                return Request.TOOL_REQUIRED;
            }
            if (!skillsWithinReach(crafter).contains(skillId)) {
                return Request.TOO_FAR;
            }
            JointCraft craft = new JointCraft(characterId, crafterId, clientId, skillId, opened.slots());
            exchanges.begin(crafterId, craft);
            exchanges.begin(clientId, craft);
            CharacterId targetCharacter = craft.partnerOf(characterId);
            tell(crafterId, new JointCraftEvent.Requested(characterId, targetCharacter, true));
            tell(clientId, new JointCraftEvent.Requested(characterId, targetCharacter, false));
            return Request.SENT;
        }
    }

    private static boolean isAvailable(OnlinePlayer player) {
        return !player.fighting() && player.character().energy().isAlive();
    }

    @Override
    public boolean accept(CharacterId characterId) {
        synchronized (exchanges) {
            Optional<JointCraft> craft = exchanges.activityOf(characterId, JointCraft.class);
            craft.filter(found -> !found.isOpen() && !found.initiator().equals(characterId)).ifPresent(found -> {
                found.open();
                int level = workshops.levelFor(found.crafter(), found.skillId());
                tell(found.crafter(), new JointCraftEvent.Opened(true, found.slots(), found.skillId(), level));
                tell(found.client(), new JointCraftEvent.Opened(false, found.slots(), found.skillId(), level));
            });
            return craft.isPresent();
        }
    }

    @Override
    public boolean offerItem(CharacterId characterId, long itemId, int quantity) {
        synchronized (exchanges) {
            Optional<JointCraft> craft = openCraftOf(characterId);
            craft.filter(found -> found.loop() == null).ifPresent(found -> inventories
                    .findToHandOver(characterId, inventories.of(characterId), itemId)
                    .filter(item -> hasRoomFor(found, item))
                    .ifPresent(item -> {
                        TradeOffer offer = found.ingredientsOf(characterId);
                        changeIngredients(found, characterId, item,
                                offer.adding(item.id(), quantity, availableFor(found, characterId, item, offer)));
                    }));
            return craft.isPresent();
        }
    }

    @Override
    public boolean withdrawItem(CharacterId characterId, long itemId, int quantity) {
        synchronized (exchanges) {
            Optional<JointCraft> craft = openCraftOf(characterId);
            craft.filter(found -> found.loop() == null)
                    .ifPresent(found -> itemOf(characterId, itemId).ifPresent(item -> changeIngredients(found, characterId,
                            item, found.ingredientsOf(characterId).removing(item.id(), quantity))));
            return craft.isPresent();
        }
    }

    private void changeIngredients(JointCraft craft, CharacterId side, Item item, TradeOffer updated) {
        if (updated.equals(craft.ingredientsOf(side))) {
            return;
        }
        craft.setIngredients(side, updated);
        cancelReadiness(craft);
        int quantity = updated.quantityOf(item.id());
        notify(side, new GameNotification.TradeItemChanged(true, item, quantity));
        notify(craft.partnerOf(side), new GameNotification.TradeItemChanged(false, item, quantity));
    }

    /** Les cases de l'artisan sont communes ; un même modèle posé par les deux n'en prend qu'une. */
    private boolean hasRoomFor(JointCraft craft, Item added) {
        Set<Integer> kinds = Stream.of(craft.crafter(), craft.client())
                .flatMap(side -> craft.ingredientsOf(side).items().keySet().stream()
                        .flatMap(id -> inventories.of(side).find(id).stream()))
                .map(item -> item.template().id())
                .collect(Collectors.toSet());
        return kinds.contains(added.template().id()) || kinds.size() < craft.slots();
    }

    /** Ce que cette offre peut contenir de l'objet : ce qu'il en a, moins ce qu'il a posé ailleurs. */
    private static int availableFor(JointCraft craft, CharacterId side, Item item, TradeOffer offer) {
        return item.quantity() - craft.placed(side, item.id()) + offer.quantityOf(item.id());
    }

    @Override
    public boolean payWithItem(CharacterId characterId, CraftPayment payment, long itemId, int quantity,
                               boolean added) {
        synchronized (exchanges) {
            Optional<JointCraft> craft = openCraftOf(characterId);
            craft.filter(found -> found.loop() == null && found.client().equals(characterId)).ifPresent(found ->
                    itemOf(characterId, itemId).ifPresent(item -> {
                        TradeOffer offer = found.payment(payment);
                        TradeOffer updated = added
                                ? offer.adding(item.id(), quantity, availableFor(found, characterId, item, offer))
                                : offer.removing(item.id(), quantity);
                        if (updated.equals(offer)) {
                            return;
                        }
                        found.setPayment(payment, updated);
                        cancelReadiness(found);
                        int placed = updated.quantityOf(item.id());
                        tell(characterId, new JointCraftEvent.PaymentItemChanged(true, payment, item, placed));
                        tell(found.crafter(), new JointCraftEvent.PaymentItemChanged(false, payment, item, placed));
                    }));
            return craft.isPresent();
        }
    }

    @Override
    public boolean payWithKamas(CharacterId characterId, CraftPayment payment, long amount) {
        synchronized (exchanges) {
            Optional<JointCraft> craft = openCraftOf(characterId);
            craft.filter(found -> found.loop() == null && found.client().equals(characterId)).ifPresent(found -> {
                CraftPayment other = payment == CraftPayment.ALWAYS ? CraftPayment.ON_SUCCESS : CraftPayment.ALWAYS;
                long owned = inventories.kamasOf(characterId).map(Kamas::amount).orElse(0L)
                        - found.payment(other).kamas();
                long offered = Math.max(0, Math.min(amount, owned));
                found.setPayment(payment, found.payment(payment).withKamas(offered));
                cancelReadiness(found);
                tellBoth(found, new JointCraftEvent.PaymentKamasChanged(payment, offered));
            });
            return craft.isPresent();
        }
    }

    @Override
    public boolean setQuantity(CharacterId characterId, int quantity) {
        synchronized (exchanges) {
            Optional<JointCraft> craft = openCraftOf(characterId);
            craft.filter(found -> found.loop() == null && found.client().equals(characterId)
                    && !workshops.isForge(found.skillId())).ifPresent(found -> {
                        found.setQuantity(Math.clamp(quantity, 1, ExchangeService.MAX_QUANTITY));
                        cancelReadiness(found);
                        notifyBoth(found, new GameNotification.CraftQuantityChanged(found.quantity()));
                    });
            return craft.isPresent();
        }
    }

    @Override
    public boolean sign(CharacterId characterId, boolean signed) {
        synchronized (exchanges) {
            Optional<JointCraft> craft = openCraftOf(characterId);
            craft.filter(found -> found.loop() == null && found.crafter().equals(characterId)).ifPresent(found -> {
                found.setSigned(signed && workshops.hasSignatureRune(characterId));
                cancelReadiness(found);
                tellBoth(found, new JointCraftEvent.SignatureChanged(found.isSigned()));
            });
            return craft.isPresent();
        }
    }

    @Override
    public boolean stop(CharacterId characterId) {
        synchronized (exchanges) {
            Optional<JointCraft> craft = exchanges.activityOf(characterId, JointCraft.class);
            craft.filter(found -> found.loop() != null)
                    .ifPresent(found -> endLoop(found, GameNotification.CraftLoopEnd.INTERRUPTED));
            return craft.isPresent();
        }
    }

    @Override
    public boolean toggleReady(CharacterId characterId) {
        synchronized (exchanges) {
            Optional<JointCraft> craft = openCraftOf(characterId);
            craft.filter(found -> found.loop() == null).ifPresent(found -> {
                setReady(found, characterId, !found.isReady(characterId));
                if (!found.areBothReady()) {
                    return;
                }
                if (found.quantity() > 1) {
                    found.setLoop(new CraftLoop(found.quantity()));
                    notifyBoth(found, new GameNotification.CraftLoopStarted(found.quantity()));
                    workOnceMore(found);
                } else {
                    workOnce(found);
                }
            });
            return craft.isPresent();
        }
    }

    private void setReady(JointCraft craft, CharacterId side, boolean ready) {
        craft.setReady(side, ready);
        notifyBoth(craft, new GameNotification.TradeReadinessChanged(side, ready));
    }

    /** Toute modification annule les validations : chacun doit revoir ce qu'il donne. */
    private void cancelReadiness(JointCraft craft) {
        Stream.of(craft.crafter(), craft.client()).filter(craft::isReady)
                .forEach(side -> setReady(craft, side, false));
    }

    private void workOnce(JointCraft craft) {
        Worked worked;
        try {
            worked = work(craft);
        } finally {
            craft.clear();
            cancelReadiness(craft);
        }
        report(craft, worked);
    }

    /** Une recette de la série, puis la suivante un peu plus tard : ce qui est posé sert à toutes. */
    private void workOnceMore(JointCraft craft) {
        CraftLoop loop = craft.loop();
        Worked worked = work(craft);
        if (worked.outcome() instanceof Workshops.Outcome.MissingIngredients) {
            endLoop(craft, GameNotification.CraftLoopEnd.OUT_OF_INGREDIENTS);
            return;
        }
        report(craft, worked);
        notifyBoth(craft, new GameNotification.CraftLoopProgressed(loop.next(), loop.total()));
        if (worked.outcome() instanceof Workshops.Outcome.NoRecipe) {
            endLoop(craft, GameNotification.CraftLoopEnd.NO_RECIPE);
        } else if (loop.isOver()) {
            endLoop(craft, GameNotification.CraftLoopEnd.DONE);
        } else if (!stillOwns(craft, craft.crafter()) || !stillOwns(craft, craft.client())) {
            endLoop(craft, GameNotification.CraftLoopEnd.OUT_OF_INGREDIENTS);
        } else {
            showIngredientsAgain(craft);
            scheduler.schedule(ExchangeService.CRAFT_INTERVAL, () -> {
                synchronized (exchanges) {
                    if (craft.loop() == loop && isStillShared(craft)) {
                        workOnceMore(craft);
                    }
                }
            });
        }
    }

    /** Les quantités restantes changent dans les deux fenêtres. */
    private void showIngredientsAgain(JointCraft craft) {
        for (CharacterId side : List.of(craft.crafter(), craft.client())) {
            Inventory inventory = inventories.of(side);
            craft.ingredientsOf(side).items().forEach((id, quantity) -> inventory.find(id).ifPresent(item -> {
                notify(side, new GameNotification.TradeItemChanged(true, item, quantity));
                notify(craft.partnerOf(side), new GameNotification.TradeItemChanged(false, item, quantity));
            }));
        }
    }

    private boolean isStillShared(JointCraft craft) {
        return Stream.of(craft.crafter(), craft.client()).allMatch(side -> presence.find(side).isPresent()
                && exchanges.activityOf(side, JointCraft.class).filter(craft::equals).isPresent());
    }

    private void endLoop(JointCraft craft, GameNotification.CraftLoopEnd end) {
        craft.setLoop(null);
        craft.clear();
        cancelReadiness(craft);
        notifyBoth(craft, new GameNotification.CraftLoopEnded(end));
    }

    /** Ce qu'une recette a donné. */
    private record Worked(Workshops.Outcome outcome, PlayerCharacter crafter, PlayerCharacter client) {
    }

    /** La recette et son paiement ont lieu ensemble, ou pas du tout. */
    private Worked work(JointCraft craft) {
        PlayerCharacter crafter = presence.find(craft.crafter()).orElseThrow().character();
        PlayerCharacter client = presence.find(craft.client()).orElseThrow().character();
        AtomicReference<Workshops.Outcome> done = new AtomicReference<>(new Workshops.Outcome.MissingIngredients());
        if (Stream.of(crafter.id(), client.id()).allMatch(side -> stillOwns(craft, side))) {
            exchanges.atomically(List.of(crafter.id(), client.id()), () -> {
                done.set(workshops.craft(new Workshops.Order(crafter, craft.skillId(),
                        Map.of(crafter.id(), craft.ingredientsOf(crafter.id()).items(),
                                client.id(), craft.ingredientsOf(client.id()).items()), client.id(),
                        craft.isSigned())));
                if (wasAttempted(done.get())) {
                    pay(craft, CraftPayment.ALWAYS);
                }
                if (hasSucceeded(done.get())) {
                    pay(craft, CraftPayment.ON_SUCCESS);
                }
            });
        }
        return new Worked(done.get(), crafter, client);
    }

    private boolean stillOwns(JointCraft craft, CharacterId side) {
        return inventories.kamasOf(side)
                .filter(kamas -> craft.everythingFrom(side).isCoveredBy(inventories.of(side), kamas))
                .isPresent();
    }

    private static boolean wasAttempted(Workshops.Outcome outcome) {
        return switch (outcome) {
            case Workshops.Outcome.Crafted crafted -> true;
            case Workshops.Outcome.Forged forged -> true;
            case Workshops.Outcome.Crushed crushed -> true;
            case Workshops.Outcome.Failed failed -> true;
            case Workshops.Outcome.NoRecipe none -> none.consumed();
            case Workshops.Outcome.MissingIngredients missing -> false;
        };
    }

    private static boolean hasSucceeded(Workshops.Outcome outcome) {
        return outcome instanceof Workshops.Outcome.Crafted
                || outcome instanceof Workshops.Outcome.Forged forged
                        && forged.outcome() != Forgemagic.Outcome.FAILURE;
    }

    private void pay(JointCraft craft, CraftPayment payment) {
        TradeOffer due = craft.payment(payment);
        if (!due.items().isEmpty()) {
            exchanges.receive(craft.crafter(),
                    exchanges.handOver(craft.client(), inventories.of(craft.client()), due));
        }
        if (due.kamas() > 0) {
            inventories.setKamas(craft.client(), inventories.kamasOf(craft.client()).orElseThrow().minus(due.kamas()));
            inventories.setKamas(craft.crafter(), inventories.kamasOf(craft.crafter()).orElseThrow().plus(due.kamas()));
        }
    }

    private void report(JointCraft craft, Worked worked) {
        Workshops.Outcome outcome = worked.outcome();
        PlayerCharacter crafter = worked.crafter();
        PlayerCharacter client = worked.client();
        if (outcome instanceof Workshops.Outcome.Forged forged) {
            notifyBoth(craft, new GameNotification.ForgemagicApplied(forged.outcome(), forged.lostPower()));
        }
        if (hasSucceeded(outcome)) {
            Item item = switch (outcome) {
                case Workshops.Outcome.Crafted crafted -> crafted.item();
                case Workshops.Outcome.Forged forged -> forged.item();
                default -> throw new IllegalStateException("Nothing was crafted: " + outcome);
            };
            tell(crafter.id(), new JointCraftEvent.Succeeded(item, client.name(), true));
            tell(client.id(), new JointCraftEvent.Succeeded(item, crafter.name(), false));
            return;
        }
        notifyBoth(craft, switch (outcome) {
            case Workshops.Outcome.Failed failed ->
                    new GameNotification.CraftEnded(GameNotification.CraftResult.FAILED, failed.templateId());
            case Workshops.Outcome.Forged forged -> new GameNotification.CraftEnded(
                    GameNotification.CraftResult.FAILED, forged.item().template().id());
            default -> new GameNotification.CraftEnded(GameNotification.CraftResult.NO_RECIPE, 0);
        });
    }

    private Optional<JointCraft> openCraftOf(CharacterId characterId) {
        return exchanges.activityOf(characterId, JointCraft.class).filter(JointCraft::isOpen);
    }

    private Optional<Item> itemOf(CharacterId characterId, long itemId) {
        return itemId <= 0 ? Optional.empty()
                : inventories.of(characterId).find(new ItemId(itemId)).filter(item -> !item.isEquipped());
    }

    private void tell(CharacterId characterId, JointCraftEvent event) {
        notify(characterId, new GameNotification.JointCraftChanged(event));
    }

    private void tellBoth(JointCraft craft, JointCraftEvent event) {
        notifyBoth(craft, new GameNotification.JointCraftChanged(event));
    }

    private void notifyBoth(JointCraft craft, GameNotification notification) {
        notify(craft.crafter(), notification);
        notify(craft.client(), notification);
    }

    private void notify(CharacterId characterId, GameNotification notification) {
        presence.find(characterId).ifPresent(player -> player.connection().notify(notification));
    }
}
