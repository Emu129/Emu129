package fr.emu129.application.service.inventory;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.random.RandomGenerator;
import java.util.stream.Stream;

import fr.emu129.application.port.in.game.TeleportResult;
import fr.emu129.application.port.in.game.TeleportUseCase;
import fr.emu129.application.port.out.AllegianceNotification;
import fr.emu129.application.port.out.CharacterNotification;
import fr.emu129.application.port.out.ChatNotification;
import fr.emu129.application.port.out.FightNotification;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.GuildEvent;
import fr.emu129.application.port.out.HouseEvent;
import fr.emu129.application.port.out.MapNotification;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.character.Progressions;
import fr.emu129.application.service.character.SavePoints;
import fr.emu129.application.service.character.Spellbooks;
import fr.emu129.application.service.conquest.ConquestItems;
import fr.emu129.application.service.fight.Sentries;
import fr.emu129.application.service.house.Homes;
import fr.emu129.application.service.hunt.HuntScrolls;
import fr.emu129.application.service.item.Gifts;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.job.Jobs;
import fr.emu129.application.service.job.SharedCraftPositions;
import fr.emu129.application.service.social.KnownEmotes;
import fr.emu129.application.service.vitality.Energies;
import fr.emu129.application.service.vitality.Lives;
import fr.emu129.application.service.world.Disguises;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.Energy;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.SpellSlot;
import fr.emu129.domain.character.Spellbook;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.ItemUse;
import fr.emu129.domain.item.Pets;
import fr.emu129.domain.item.SoulStone;
import fr.emu129.domain.item.UseAction;
import fr.emu129.domain.world.MapPlace;
import fr.emu129.domain.world.MapPosition;

/**
 * Applique ce que fait un objet à usage unique. Un objet n'est consommé que s'il sert à quelque chose : à vie
 * pleine, un pain reste dans le sac ; un poisson qui rend de la vie et donne de la sagesse sert encore pour la
 * sagesse. Une carte interdite à la téléportation refuse la potion de rappel et les potions de cité.
 */
public final class Consumables {

    private final PresenceRegistry presence;
    private final Lives lives;
    private final Progressions progressions;
    private final Spellbooks spellbooks;
    private final Jobs jobs;
    private final Inventories inventories;
    private final Gifts gifts;
    private final Energies energies;
    private final SavePoints savePoints;
    private final Homes homes;
    private final TeleportUseCase teleport;
    private final MapRepository maps;
    private final RandomGenerator random;
    private final Spirits spirits;
    private Consumer<CharacterId> mountCall = characterId -> { };
    private Predicate<CharacterId> dullMount = characterId -> false;
    private Consumer<CharacterId> chameleons = characterId -> { };
    private Predicate<CharacterId> married = characterId -> false;
    private Consumer<CharacterId> divorces = characterId -> { };
    private BiConsumer<OnlinePlayer, List<SoulStone.Soul>> soulRelease = (player, souls) -> { };
    private ConquestItems conquest = ConquestItems.NONE;
    private HuntScrolls hunts = HuntScrolls.NONE;
    private BiConsumer<CharacterId, Integer> looks = (characterId, gfxId) -> { };
    private Optional<KnownEmotes> emotes = Optional.empty();
    private Optional<Disguises> disguises = Optional.empty();
    private Optional<Sentries> sentries = Optional.empty();
    private Optional<SharedCraftPositions> craftPositions = Optional.empty();
    private Optional<PartyRallies> rallies = Optional.empty();

    public Consumables(PresenceRegistry presence, Lives lives, Energies energies, Progressions progressions,
                       Spellbooks spellbooks, Jobs jobs, Inventories inventories, Gifts gifts,
                       SavePoints savePoints, Homes homes, TeleportUseCase teleport, MapRepository maps,
                       RandomGenerator random) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.lives = Objects.requireNonNull(lives, "lives");
        this.energies = Objects.requireNonNull(energies, "energies");
        this.progressions = Objects.requireNonNull(progressions, "progressions");
        this.spellbooks = Objects.requireNonNull(spellbooks, "spellbooks");
        this.jobs = Objects.requireNonNull(jobs, "jobs");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.gifts = Objects.requireNonNull(gifts, "gifts");
        this.savePoints = Objects.requireNonNull(savePoints, "savePoints");
        this.homes = Objects.requireNonNull(homes, "homes");
        this.teleport = Objects.requireNonNull(teleport, "teleport");
        this.maps = Objects.requireNonNull(maps, "maps");
        this.random = Objects.requireNonNull(random, "random");
        this.spirits = new Spirits(presence, lives, energies, inventories);
    }

    /** @param release fait apparaître, là où se tient le joueur, les monstres d'une pierre d'âme */
    public void releaseSoulsWith(BiConsumer<OnlinePlayer, List<SoulStone.Soul>> release) {
        this.soulRelease = Objects.requireNonNull(release, "release");
    }

    /** @param change donne ce dessin à ce joueur */
    public void changeLooksWith(BiConsumer<CharacterId, Integer> change) {
        this.looks = Objects.requireNonNull(change, "change");
    }

    /** @param camouflages cache les joueurs, ou les fait passer pour des objets */
    public void camouflageWith(Disguises camouflages) {
        this.disguises = Optional.of(camouflages);
    }

    /** @param posted les joueurs qui attaquent d'eux-mêmes l'ennemi qui s'approche */
    public void standGuardWith(Sentries posted) {
        this.sentries = Optional.of(posted);
    }

    /** @param shared les artisans dont une rune donne la position */
    public void shareCraftPositionsWith(SharedCraftPositions shared) {
        this.craftPositions = Optional.of(shared);
    }

    /** @param calls ce que fait la corne qui appelle le groupe */
    public void rallyPartiesWith(PartyRallies calls) {
        this.rallies = Optional.of(calls);
    }

    /** @param known les attitudes, que des parchemins apprennent */
    public void teachEmotesWith(KnownEmotes known) {
        this.emotes = Optional.of(known);
    }

    /** @param call fait venir la monture d'un joueur, ou la renvoie */
    public void callMountsWith(Consumer<CharacterId> call) {
        this.mountCall = Objects.requireNonNull(call, "call");
    }

    /**
     * @param hasDullMount ce joueur a-t-il une monture équipée sans le gène Caméléon
     * @param change       donne ce gène à sa monture
     */
    public void changeMountsWith(Predicate<CharacterId> hasDullMount, Consumer<CharacterId> change) {
        this.dullMount = Objects.requireNonNull(hasDullMount, "hasDullMount");
        this.chameleons = Objects.requireNonNull(change, "change");
    }

    /** @param freeing envoie au cimetière l'âme d'un joueur mort */
    public void freeSoulsWith(Consumer<CharacterId> freeing) {
        spirits.freeSoulsWith(freeing);
    }

    /**
     * @param isMarried ce joueur est-il marié
     * @param divorce   défait son mariage
     */
    public void divorceWith(Predicate<CharacterId> isMarried, Consumer<CharacterId> divorce) {
        this.married = Objects.requireNonNull(isMarried, "isMarried");
        this.divorces = Objects.requireNonNull(divorce, "divorce");
    }

    /** @param items ce que font le prisme, le rappel prismatique et les potions de village */
    public void conquerWith(ConquestItems items) {
        this.conquest = Objects.requireNonNull(items, "items");
    }

    /** @param scrolls ce que font les parchemins de recherche */
    public void huntWith(HuntScrolls scrolls) {
        this.hunts = Objects.requireNonNull(scrolls, "scrolls");
    }

    /** Ce qu'il advient de l'objet. */
    public enum Outcome {
        /** Utilisé : il faut en retirer un exemplaire. */
        USED,
        /** Lu, ou n'a fait qu'ouvrir une fenêtre : l'objet reste dans le sac. */
        READ,
        /** Rien ne changerait : l'objet reste dans le sac. */
        USELESS,
        /** La carte l'interdit (téléportation) : l'objet reste dans le sac. */
        FORBIDDEN_ON_MAP
    }

    /**
     * Vérifie que l'objet sert à quelque chose, le consomme, joue l'attitude puis applique ce qui sert.
     *
     * @param user    celui qui l'utilise
     * @param player  celui qui en profite : l'utilisateur, ou le joueur qu'il a visé
     * @param cell    cellule visée (fée d'artifice)
     * @param consume retire l'exemplaire utilisé, appelé seulement s'il sert
     */
    public Outcome use(OnlinePlayer user, OnlinePlayer player, ItemUse use, OptionalInt cell, Runnable consume) {
        PlayerCharacter character = lives.current(player.character());
        if (use.actions().contains(new UseAction.PlacePrism())) {
            boolean placed = conquest.place(character.id());
            if (placed) {
                consume.run();
            }
            return placed ? Outcome.USED : Outcome.USELESS;
        }
        Optional<Outcome> searched = searchPlayer(user, player, use, consume);
        if (searched.isPresent()) {
            return searched.get();
        }
        Optional<Outcome> rallied = rallyParty(user, use, consume);
        if (rallied.isPresent()) {
            return rallied.get();
        }
        List<UseAction> useful = use.actions().stream()
                .filter(action -> verdict(user, player, character, action, cell) == Verdict.USEFUL)
                .toList();
        if (use.actions().stream().anyMatch(action -> verdict(user, player, character, action, cell)
                == Verdict.FORBIDDEN_ON_MAP)) {
            player.connection().notify(new MapNotification.ForbiddenOnMap());
            return Outcome.FORBIDDEN_ON_MAP;
        }
        if (use.actions().stream().anyMatch(action -> spirits.isEnemyRevival(user, player, action))) {
            user.connection().notify(new FightNotification.EnemyRevivalRefused());
            return Outcome.USELESS;
        }
        if (useful.isEmpty()) {
            if (use.actions().contains(new UseAction.ReturnHome()) && homes.of(character.accountId()).isEmpty()) {
                player.connection().notify(new CharacterNotification.HouseChanged(new HouseEvent.HouseRequired()));
            }
            return Outcome.USELESS;
        }
        Optional<MapPosition> conquered = useful.stream().flatMap(action -> conquestDestination(character.id(), action)
                .stream()).findFirst();
        if (useful.stream().anyMatch(Consumables::isConquestTravel)
                && conquered.filter(destination -> destination.mapId() != player.mapId()).isEmpty()) {
            return Outcome.USELESS;
        }
        boolean reading = useful.stream().anyMatch(action -> action instanceof UseAction.ReadDocument
                || action instanceof UseAction.OpenGuildEstates || action instanceof UseAction.CallMount
                || action instanceof UseAction.Teleport travel && travel.kept());
        if (!reading) {
            consume.run();
        }
        use.emote().ifPresent(emote -> tellMap(player,
                new ChatNotification.EmotePlayed(character.id(), OptionalInt.of(emote))));
        useful.forEach(action -> apply(user, player, action, cell));
        conquered.ifPresent(destination -> bringTo(character.id(), destination));
        return reading ? Outcome.READ : Outcome.USED;
    }

    /** Ce que fait un parchemin de recherche ; vide si l'objet n'en est pas un. */
    private Optional<Outcome> searchPlayer(OnlinePlayer user, OnlinePlayer player, ItemUse use, Runnable consume) {
        return use.actions().stream().flatMap(action -> switch (action) {
            case UseAction.MarkTarget scroll -> Stream.of(hunts.mark(user, player, scroll, consume));
            case UseAction.LocateTarget scroll -> Stream.of(hunts.locate(user, scroll.name(), consume));
            default -> Stream.<Boolean>empty();
        }).findFirst().map(served -> served ? Outcome.USED : Outcome.USELESS);
    }

    /** L'appel au groupe ; vide si l'objet n'est pas une corne. */
    private Optional<Outcome> rallyParty(OnlinePlayer user, ItemUse use, Runnable consume) {
        return use.actions().stream().filter(UseAction.RallyParty.class::isInstance).findFirst()
                .map(UseAction.RallyParty.class::cast).map(call -> {
                    if (rallies.isEmpty()) {
                        return Outcome.USELESS;
                    }
                    if (!rallies.get().isOpen(user.mapId())) {
                        user.connection().notify(new MapNotification.ForbiddenOnMap());
                        return Outcome.FORBIDDEN_ON_MAP;
                    }
                    List<OnlinePlayer> answering = rallies.get().answering(user, call);
                    if (answering.isEmpty()) {
                        return Outcome.USELESS;
                    }
                    consume.run();
                    rallies.get().bring(user, answering);
                    return Outcome.USED;
                });
    }

    private static boolean isConquestTravel(UseAction action) {
        return action instanceof UseAction.ReturnToPrism || action instanceof UseAction.GoToVillage;
    }

    /** Où mène un objet de la conquête ; vide s'il ne mène nulle part, et le joueur sait pourquoi. */
    private Optional<MapPosition> conquestDestination(CharacterId id, UseAction action) {
        return switch (action) {
            case UseAction.ReturnToPrism back -> conquest.nearestPrismOf(id);
            case UseAction.GoToVillage village -> conquest.arrivalIn(id, village.subAreaId());
            default -> Optional.empty();
        };
    }

    private enum Verdict { USEFUL, USELESS, FORBIDDEN_ON_MAP }

    private Verdict verdict(OnlinePlayer user, OnlinePlayer player, PlayerCharacter character, UseAction action,
                            OptionalInt cell) {
        return switch (action) {
            case UseAction.RestoreLife life -> character.lifeLost() > 0 ? Verdict.USEFUL : Verdict.USELESS;
            case UseAction.RestoreEnergy energy -> character.energy().isAlive()
                    && character.energy().points() < Energy.MAX ? Verdict.USEFUL : Verdict.USELESS;
            case UseAction.ReturnToSavePoint back -> teleportVerdict(player, savePoints.of(character.id()).mapId());
            case UseAction.Teleport destination -> destination.kept() && inBeginnerArea(player)
                    ? Verdict.USEFUL : teleportVerdict(player, destination.mapId());
            case UseAction.ReturnHome home -> homes.of(character.accountId())
                    .map(inside -> teleportVerdict(player, inside.mapId())).orElse(Verdict.USELESS);
            case UseAction.LearnSpell learn ->
                    usefulIf(levelOf(spellbooks.load(character.id()), learn.spellId()) < learn.maxLevel());
            case UseAction.ForgetSpellLevel forget ->
                    spellbooks.load(character.id()).forgetLevel(forget.spellId()).isPresent() ? Verdict.USEFUL
                            : Verdict.USELESS;
            case UseAction.ForgetJob forget -> jobs.of(character.id()).find(forget.jobId()).isPresent()
                    ? Verdict.USEFUL : Verdict.USELESS;
            case UseAction.LearnEmote learn -> usefulIf(emotes.isPresent()
                    && !emotes.get().hasLearned(character.id(), learn.emoteId()));
            case UseAction.StartBoost boost -> Verdict.USEFUL;
            case UseAction.ChangeLook look -> usefulIf(canTurnInto(player, look.gfxId()));
            case UseAction.Camouflage camouflage -> usefulIf(disguises.isPresent()
                    && canTurnInto(player, camouflage.gfxId()));
            case UseAction.RevealCamouflaged reveal -> usefulIf(disguises.isPresent()
                    && !disguises.get().camouflagedOn(player.mapId()).isEmpty());
            case UseAction.StandGuard guard -> usefulIf(sentries.isPresent()
                    && sentries.get().distanceOf(character.id()) < guard.distance());
            case UseAction.ShareCraftPosition rune -> usefulIf(craftPositions.isPresent()
                    && jobs.of(character.id()).find(rune.jobId()).isPresent()
                    && !craftPositions.get().isShared(character.id(), rune.jobId()));
            case UseAction.LaunchFirework firework -> cell.isPresent() && cell.getAsInt() >= 0 ? Verdict.USEFUL
                    : Verdict.USELESS;
            case UseAction.Ranged ranged -> ranged.max() > 0 ? Verdict.USEFUL : Verdict.USELESS;
            case UseAction.ReleaseSouls souls -> SoulStone.isArena(player.mapId()) ? Verdict.USEFUL
                    : Verdict.FORBIDDEN_ON_MAP;
            case UseAction.GiveItem gift -> Verdict.USEFUL;
            case UseAction.GiveOneOf surprise -> Verdict.USEFUL;
            case UseAction.HatchMonster egg -> Verdict.USEFUL;
            case UseAction.CallMount call -> Verdict.USEFUL;
            case UseAction.MakeMountChameleon potion -> usefulIf(dullMount.test(character.id()));
            case UseAction.GainJobExperience gain -> usefulIf(jobs.of(character.id()).find(gain.jobId()).isPresent());
            case UseAction.EnhancePet dose -> usefulIf(Pets.canBeEnhanced(inventories.of(character.id()),
                    dose.petTemplateId()));
            case UseAction.LearnJob manual -> usefulIf(jobs.of(character.id()).find(manual.jobId()).isEmpty());
            case UseAction.Disguise disguise -> usefulIf(canTurnInto(player, lookOf(character, disguise)));
            case UseAction.Divorce divorce -> usefulIf(married.test(character.id()));
            case UseAction.SpiritAction spirit -> usefulIf(!spirits.beneficiaries(user, player, spirit).isEmpty());
            case UseAction.ReadDocument reading -> Verdict.USEFUL;
            case UseAction.OpenGuildEstates opening -> Verdict.USEFUL;
            case UseAction.PlacePrism prism -> Verdict.USEFUL;
            case UseAction.MarkTarget scroll -> Verdict.USEFUL;
            case UseAction.LocateTarget scroll -> Verdict.USEFUL;
            case UseAction.RallyParty call -> Verdict.USEFUL;
            case UseAction.GiveBackMeals back -> Verdict.USELESS;
            case UseAction.ReturnToPrism back -> conquestVerdict(player);
            case UseAction.GoToVillage village -> conquestVerdict(player);
        };
    }

    private static Verdict usefulIf(boolean useful) {
        return useful ? Verdict.USEFUL : Verdict.USELESS;
    }

    /** Dessin de cette classe, dans le sexe du personnage. */
    /** Une incarnation garde son allure, et on ne prend pas celle qu'on a déjà. */
    private static boolean canTurnInto(OnlinePlayer player, int gfxId) {
        return !player.appearance().incarnated() && !player.appearance().morph().equals(OptionalInt.of(gfxId));
    }

    private static int lookOf(PlayerCharacter character, UseAction.Disguise disguise) {
        return disguise.breed().skinFor(character.gender());
    }

    /** Interdit là où la carte l'interdit ; inutile si l'on est déjà sur la carte d'arrivée. */
    private Verdict teleportVerdict(OnlinePlayer player, int destinationMapId) {
        if (!maps.findCapabilities(player.mapId()).allowsTeleport()) {
            return Verdict.FORBIDDEN_ON_MAP;
        }
        return player.mapId() == destinationMapId ? Verdict.USELESS : Verdict.USEFUL;
    }

    private boolean inBeginnerArea(OnlinePlayer player) {
        return maps.findPlace(player.mapId()).filter(MapPlace::inBeginnerArea).isPresent();
    }

    private Verdict conquestVerdict(OnlinePlayer player) {
        return maps.findCapabilities(player.mapId()).allowsTeleport() ? Verdict.USEFUL : Verdict.FORBIDDEN_ON_MAP;
    }

    private void apply(OnlinePlayer user, OnlinePlayer player, UseAction action, OptionalInt cell) {
        CharacterId id = player.character().id();
        switch (action) {
            case UseAction.RestoreLife life -> {
                int restored = lives.heal(id, life.roll(random));
                notify(id, new CharacterNotification.LifeRestored(restored));
                inventories.showSheet(id);
            }
            case UseAction.RestoreEnergy energy -> {
                int restored = energies.restore(id, energy.roll(random));
                notify(id, new CharacterNotification.EnergyRestored(restored));
                inventories.showSheet(id);
            }
            case UseAction.GainExperience experience -> {
                if (!progressions.isExperienceLocked(id)) {
                    int gained = experience.roll(random);
                    notify(id, new CharacterNotification.ExperienceGained(gained));
                    progressions.gainExperience(id, gained);
                }
            }
            case UseAction.GainCharacteristic gain -> {
                int points = gain.roll(random);
                progressions.find(id).ifPresent(character -> {
                    progressions.save(character.gainingCharacteristic(gain.characteristic(), points));
                    notify(id, new CharacterNotification.CharacteristicGained(gain.characteristic(), points));
                    progressions.showSheet(id);
                });
            }
            case UseAction.GainCharacteristicPoints gain -> {
                int points = gain.roll(random);
                progressions.find(id).ifPresent(character -> {
                    progressions.save(character.gainingPoints(points, 0));
                    notify(id, new CharacterNotification.CharacteristicPointsGained(points));
                    progressions.showSheet(id);
                });
            }
            case UseAction.GainSpellPoints gain -> {
                int points = gain.roll(random);
                progressions.find(id).ifPresent(character -> {
                    progressions.save(character.gainingPoints(0, points));
                    notify(id, new CharacterNotification.SpellPointsGained(points));
                    progressions.showSheet(id);
                });
            }
            // Déjà traités par use : ils peuvent être refusés au dernier moment.
            case UseAction.PlacePrism prism -> { }
            case UseAction.MarkTarget scroll -> { }
            case UseAction.LocateTarget scroll -> { }
            case UseAction.RallyParty call -> { }
            case UseAction.GiveBackMeals back -> { }
            case UseAction.ReturnToPrism back -> { }
            case UseAction.GoToVillage village -> { }
            case UseAction.GainKamas kamas -> inventories.giveKamas(id, kamas.roll(random));
            case UseAction.ReturnToSavePoint back -> bringTo(id, savePoints.of(id));
            case UseAction.Teleport destination ->
                    bringTo(id, new MapPosition(destination.mapId(), destination.cellId()));
            case UseAction.ReturnHome home -> homes.of(player.character().accountId())
                    .ifPresent(inside -> bringTo(id, inside));
            case UseAction.LearnSpell learn -> learnSpell(id, learn.spellId());
            case UseAction.LearnEmote learn -> emotes.ifPresent(known -> known.learn(id, learn.emoteId()));
            case UseAction.ForgetSpellLevel forget -> forgetSpellLevel(id, forget.spellId());
            case UseAction.ForgetJob forget -> jobs.forget(id, forget.jobId());
            case UseAction.StartBoost boost -> {
                Inventory inventory = inventories.of(id);
                inventories.apply(id, inventory, inventory.startBoost(boost.template(), boost.effects()));
            }
            case UseAction.ChangeLook look -> looks.accept(id, look.gfxId());
            case UseAction.Camouflage camouflage -> disguises.ifPresent(worn -> worn.camouflage(id, camouflage));
            case UseAction.RevealCamouflaged reveal -> disguises.ifPresent(worn -> worn.revealAllOn(player.mapId()));
            case UseAction.StandGuard guard -> sentries.ifPresent(posted -> posted.post(id, guard.distance()));
            case UseAction.ShareCraftPosition rune ->
                    craftPositions.ifPresent(shared -> shared.share(id, rune.jobId()));
            case UseAction.ReleaseSouls released -> soulRelease.accept(player, released.souls());
            case UseAction.Disguise disguise -> looks.accept(id, lookOf(player.character(), disguise));
            case UseAction.GainJobExperience gain -> jobs.giveExperience(id, gain.jobId(), gain.points());
            case UseAction.EnhancePet dose -> {
                Inventory inventory = inventories.of(id);
                inventories.apply(id, inventory, Pets.enhance(inventory, dose.petTemplateId()));
            }
            case UseAction.LearnJob manual -> jobs.learn(id, manual.jobId());
            case UseAction.HatchMonster egg ->
                    soulRelease.accept(player, List.of(new SoulStone.Soul(egg.monsterId(), egg.level())));
            case UseAction.CallMount call -> mountCall.accept(id);
            case UseAction.MakeMountChameleon potion -> chameleons.accept(id);
            case UseAction.Divorce divorce -> divorces.accept(id);
            case UseAction.SpiritAction spirit -> spirits.beneficiaries(user, player, spirit)
                    .forEach(beneficiary -> spirits.apply(beneficiary, spirit));
            case UseAction.GiveOneOf surprise -> gifts.giveItem(id, surprise.draw(random), 1, false);
            case UseAction.GiveItem gift -> gifts.giveItem(id, gift.templateId(), gift.quantity(), false);
            case UseAction.ReadDocument reading -> notify(id, new MapNotification.DocumentOpened(reading.document()));
            // Sans guilde, le client répond lui-même qu'il en faut une.
            case UseAction.OpenGuildEstates opening ->
                    notify(id, new AllegianceNotification.GuildChanged(new GuildEvent.EstatesOpened(opening.estate())));
            case UseAction.LaunchFirework firework -> tellMap(player,
                    new MapNotification.FireworkLaunched(id, cell.orElseThrow(), firework.gfx(), firework.size()));
        }
    }

    /** Son client ne sait pas où mène l'objet : on lui fait charger la carte d'arrivée. */
    private void bringTo(CharacterId id, MapPosition destination) {
        if (teleport.teleport(id, destination.mapId(), OptionalInt.of(destination.cellId()))
                instanceof TeleportResult.Teleported teleported) {
            notify(id, new MapNotification.TeleportedAway(id, teleported.map()));
        }
    }

    /** @return 0 si ce sort est inconnu */
    private static int levelOf(Spellbook spellbook, int spellId) {
        return spellbook.find(spellId).map(SpellSlot::level).orElse(0);
    }

    private void learnSpell(CharacterId id, int spellId) {
        Spellbook before = spellbooks.load(id);
        int level = levelOf(before, spellId) + 1;
        Spellbook after = spellbooks.save(id, before.teach(spellId, level));
        notify(id, new CharacterNotification.SpellsChanged(spellbooks.shown(id, after)));
        notify(id, level == 1 ? new CharacterNotification.SpellLearned(spellId)
                : new ChatNotification.Information("Ce parchemin fait passer ton sort au niveau " + level + "."));
    }

    /** Passer du niveau n - 1 au niveau n avait coûté n - 1 points de sorts : ils sont rendus. */
    private void forgetSpellLevel(CharacterId id, int spellId) {
        Spellbook before = spellbooks.load(id);
        before.forgetLevel(spellId).ifPresent(after -> progressions.find(id).ifPresent(character -> {
            int points = after.find(spellId).orElseThrow().level();
            spellbooks.save(id, after);
            progressions.save(character.gainingPoints(0, points));
            notify(id, new CharacterNotification.SpellsChanged(spellbooks.shown(id, after)));
            notify(id, new CharacterNotification.SpellLevelForgotten(before.find(spellId).orElseThrow().level(), points));
            progressions.showSheet(id);
        }));
    }

    private void notify(CharacterId id, GameNotification notification) {
        presence.find(id).ifPresent(online -> online.connection().notify(notification));
    }

    private void tellMap(OnlinePlayer player, GameNotification notification) {
        presence.playersOn(player.mapId()).forEach(onMap -> onMap.connection().notify(notification));
    }
}
