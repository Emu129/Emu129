package fr.emu129.application.service.fight;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.ToIntFunction;
import java.util.random.RandomGenerator;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import fr.emu129.application.port.out.CombatDataRepository;
import fr.emu129.application.port.out.FightNotification;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.character.Progressions;
import fr.emu129.application.service.conquest.ZoneBonus;
import fr.emu129.application.service.deed.DeedAnnouncer;
import fr.emu129.application.service.guild.GuildExperience;
import fr.emu129.application.service.guild.TaxCollectorWatch;
import fr.emu129.application.service.hunt.HuntSpoils;
import fr.emu129.application.service.item.Gifts;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.mount.MountHunt;
import fr.emu129.application.service.mount.RiderExperience;
import fr.emu129.domain.achievement.Deed;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterSheet;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.fight.Combatant;
import fr.emu129.domain.fight.Fight;
import fr.emu129.domain.fight.FightRates;
import fr.emu129.domain.fight.FightRewards;
import fr.emu129.domain.fight.FightTeam;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.fight.LivingChest;
import fr.emu129.domain.fight.challenge.FightChallenges;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.SoulStone;
import fr.emu129.domain.monster.MonsterGradeStats;
import fr.emu129.domain.monster.MonsterLoot;

/** Ce que rapporte un combat gagné contre des monstres : expérience, kamas, objets et objectifs de quête. */
final class FightSpoils {

    private final PresenceRegistry presence;
    private final RunningFights fights;
    private final CombatDataRepository combatData;
    private final Inventories inventories;
    private final Progressions progressions;
    private final Gifts gifts;
    private final RiderExperience riderExperience;
    private final RandomGenerator random;
    private final FightRates rates;
    private final List<BiConsumer<CharacterId, Set<Integer>>> defeatListeners = new CopyOnWriteArrayList<>();
    /** Prévenus des monstres vaincus par chaque joueur vainqueur (objectifs de quête). */
    private final List<BiConsumer<CharacterId, Map<Integer, Integer>>> victoryListeners =
            new CopyOnWriteArrayList<>();
    /** Prévenus des âmes que libèrent les monstres vaincus par chaque joueur vainqueur. */
    private final List<BiConsumer<CharacterId, List<SoulStone.Soul>>> soulListeners = new CopyOnWriteArrayList<>();
    private final List<Consumer<CharacterId>> duelListeners = new CopyOnWriteArrayList<>();
    private volatile BiPredicate<CharacterId, MonsterLoot.Drop> dropConditions = (character, drop) -> false;
    private volatile BiPredicate<CharacterId, Long> incarnations = (character, gained) -> false;
    private volatile GuildExperience guildExperience = GuildExperience.NONE;
    private volatile ToIntFunction<CharacterId> experiencePercent = characterId -> 100;
    private volatile ZoneBonus zoneBonus = ZoneBonus.NONE;
    private volatile HuntSpoils hunts = HuntSpoils.NONE;
    private volatile MountHunt mountHunt = MountHunt.NONE;
    private volatile SoulHunt soulHunt = SoulHunt.NONE;
    private final DeedAnnouncer deeds = new DeedAnnouncer();

    /**
     * @param riderExperience part de l'expérience des vainqueurs que prend la dragodinde qu'ils chevauchent
     * @param rates           multiplicateurs du serveur
     */
    FightSpoils(PresenceRegistry presence, RunningFights fights, CombatDataRepository combatData, Inventories inventories,
                Progressions progressions, Gifts gifts, RiderExperience riderExperience, RandomGenerator random,
                FightRates rates) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.fights = Objects.requireNonNull(fights, "fights");
        this.combatData = Objects.requireNonNull(combatData, "combatData");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.progressions = Objects.requireNonNull(progressions, "progressions");
        this.gifts = Objects.requireNonNull(gifts, "gifts");
        this.riderExperience = Objects.requireNonNull(riderExperience, "riderExperience");
        this.random = Objects.requireNonNull(random, "random");
        this.rates = Objects.requireNonNull(rates, "rates");
    }

    void onDeed(BiConsumer<CharacterId, Deed> listener) {
        deeds.listen(listener);
    }

    void onMonstersDefeated(BiConsumer<CharacterId, Map<Integer, Integer>> listener) {
        victoryListeners.add(Objects.requireNonNull(listener, "listener"));
    }

    void onSoulsFreed(BiConsumer<CharacterId, List<SoulStone.Soul>> listener) {
        soulListeners.add(Objects.requireNonNull(listener, "listener"));
    }

    void onDefeat(BiConsumer<CharacterId, Set<Integer>> listener) {
        defeatListeners.add(Objects.requireNonNull(listener, "listener"));
    }

    void onDuelWon(Consumer<CharacterId> listener) {
        duelListeners.add(Objects.requireNonNull(listener, "listener"));
    }

    /** @param conditions vrai si ce joueur remplit la condition de ce butin personnel (viande, objet de quête) */
    void checkDropsWith(BiPredicate<CharacterId, MonsterLoot.Drop> conditions) {
        this.dropConditions = Objects.requireNonNull(conditions, "conditions");
    }

    /** @param sharing part de l'expérience des vainqueurs que prend leur guilde, avant leur dragodinde */
    void shareExperienceWith(GuildExperience sharing) {
        this.guildExperience = Objects.requireNonNull(sharing, "sharing");
    }

    /** @param absorption vrai si l'arme qui incarne ce joueur a pris cette expérience pour elle */
    void absorbExperienceWith(BiPredicate<CharacterId, Long> absorption) {
        incarnations = Objects.requireNonNull(absorption, "absorption");
    }

    void settleHuntsWith(HuntSpoils settling) {
        this.hunts = Objects.requireNonNull(settling, "settling");
    }

    /** @param bonus ce que la zone du combat ajoute à l'expérience et à la prospection de chaque vainqueur */
    void enrichWith(ZoneBonus bonus) {
        this.zoneBonus = Objects.requireNonNull(bonus, "bonus");
    }

    /** @param percent ce que ce joueur garde de l'expérience d'un combat, en pour cent */
    void paceExperienceWith(ToIntFunction<CharacterId> percent) {
        this.experiencePercent = Objects.requireNonNull(percent, "percent");
    }

    /** @param hunt la capture des dragodindes sauvages par les vainqueurs qui apprivoisent */
    void captureMountsWith(MountHunt hunt) {
        this.mountHunt = Objects.requireNonNull(hunt, "hunt");
    }

    /** @param hunt la capture des âmes du groupe vaincu */
    void captureSoulsWith(SoulHunt hunt) {
        this.soulHunt = Objects.requireNonNull(hunt, "hunt");
    }

    /** Une seule pierre se remplit par combat : les vainqueurs tentent leur chance dans un ordre au hasard. */
    private void captureSouls(RunningFight running, List<Fighter> winners, List<SoulStone.Soul> souls,
                              Map<Long, FightRewards.Reward> shown) {
        Fight fight = running.fight();
        List<Fighter> hunters = new ArrayList<>(winners);
        hunters.removeIf(winner -> fight.soulCapture(winner.id()).isEmpty());
        Collections.shuffle(hunters, random);
        for (Fighter hunter : hunters) {
            OptionalInt stone = soulHunt.tryCapture(new CharacterId(hunter.id()),
                    fight.soulCapture(hunter.id()).orElseThrow(), running.map().id(), souls, random);
            if (stone.isPresent()) {
                shown.merge(hunter.id(), FightRewards.Reward.NONE.with(stone.getAsInt()),
                        (reward, captured) -> reward.with(stone.getAsInt()));
                return;
            }
        }
    }

    /** Une seule dragodinde est capturée par combat : les vainqueurs tentent leur chance dans un ordre au hasard. */
    private void hunt(Fight fight, List<Fighter> winners, Set<Integer> monsters, Map<Long, FightRewards.Reward> rewards) {
        List<Fighter> hunters = new ArrayList<>(winners);
        hunters.removeIf(winner -> fight.taming(winner.id()).isEmpty());
        Collections.shuffle(hunters, random);
        for (Fighter hunter : hunters) {
            Optional<Integer> certificate = mountHunt.tryCapture(new CharacterId(hunter.id()),
                    fight.taming(hunter.id()).orElseThrow(), monsters, random);
            if (certificate.isPresent()) {
                rewards.computeIfPresent(hunter.id(), (id, reward) -> reward.with(certificate.get()));
                return;
            }
        }
    }

    /**
     * Les joueurs vainqueurs (sauf ceux qui ont abandonné) se partagent expérience, kamas et objets. Celui qui a
     * verrouillé son expérience n'en gagne pas.
     *
     * @return ce que la fenêtre de fin de combat montre à chacun, coffres animés compris
     */
    Map<Long, FightRewards.Reward> share(RunningFight running) {
        Fight fight = running.fight();
        List<Fighter> winners = fight.fighters().stream()
                .filter(fighter -> fighter.isPlayer() && fighter.team() == FightTeam.CHALLENGERS
                        && !fight.isSummon(fighter.id()) && !running.departed(fighter.id()))
                .toList();
        Remains remains = remainsOf(running);
        Map<Integer, Integer> defeatedSpecies = remains.species();
        List<LivingChest> chests = LivingChest.of(fight, winners);
        Map<Long, FightRewards.Reward> rewards = FightRewards.distribute(winners, chests, remains.defeated(),
                remains.loot(), rates, bonusOf(running),
                (winner, drop) -> dropConditions.test(new CharacterId(winner.id()), drop),
                winner -> zoneBonus.percentFor(new CharacterId(winner.id())), random);
        fights.attempt(running, "mount capture", () -> hunt(fight, winners, defeatedSpecies.keySet(), rewards));
        Map<Long, FightRewards.Reward> shown = new HashMap<>(rewards);
        chests.forEach(chest -> fights.attempt(running, "loot of chest " + chest.id(),
                () -> give(new CharacterId(chest.ownerId()), rewards.get(chest.id()))));
        winners.forEach(winner -> fights.attempt(running, "reward of fighter " + winner.id(), () -> {
            long fighterId = winner.id();
            CharacterId id = new CharacterId(fighterId);
            FightRewards.Reward reward = rewards.get(fighterId).learning(experiencePercent.applyAsInt(id));
            int level = progressions.find(id).map(character -> character.level().value()).orElse(1);
            FightRewards.Reward afterGuild = reward.sharedWithGuild(
                    guildExperience.share(id, level, reward.experience()));
            FightRewards.Reward shared = afterGuild.sharedWithMount(
                    riderExperience.keep(id, level, afterGuild.experience(), fight.taming(fighterId).orElse(0)));
            if (progressions.isExperienceLocked(id) || !incarnations.test(id, shared.experience())) {
                progressions.gainExperience(id, shared.experience());
            }
            shown.put(fighterId, progressions.isExperienceLocked(id) ? shared.withoutExperience() : shared);
            give(id, reward);
        }));
        List<SoulStone.Soul> souls = remains.defeated().stream()
                .map(defeated -> new SoulStone.Soul(defeated.monsterId(), defeated.level())).toList();
        fights.attempt(running, "soul capture", () -> captureSouls(running, winners, souls, shown));
        if (!SoulStone.isArena(running.map().id())) {
            winners.forEach(winner -> soulListeners.forEach(listener -> fights.attempt(running, 
                    "souls freed by fighter " + winner.id(),
                    () -> listener.accept(new CharacterId(winner.id()), souls))));
        }
        winners.forEach(winner -> victoryListeners.forEach(listener -> fights.attempt(running, 
                "victory of fighter " + winner.id(),
                () -> listener.accept(new CharacterId(winner.id()), Map.copyOf(defeatedSpecies)))));
        winners.forEach(winner -> fights.attempt(running, "deed of fighter " + winner.id(), () -> {
            CharacterId id = new CharacterId(winner.id());
            deeds.announce(id, new Deed.MonstersDefeated(defeatedSpecies, running.map().coordinates().subAreaId(),
                    running.challenges().map(found -> found.succeeded().size()).orElse(0),
                    running.trials().map(FightChallenges::succeeded).orElse(Set.of()), wornBy(id)));
        }));
        return Map.copyOf(shown);
    }

    /** Les kamas et les objets d'un gain entrent dans le sac de ce joueur. */
    private void give(CharacterId id, FightRewards.Reward reward) {
        if (reward.kamas() > 0) {
            gifts.giveKamas(id, reward.kamas());
        }
        reward.items().forEach((templateId, quantity) -> gifts.giveItem(id, templateId, quantity, false));
    }

    /** Règle les contrats de traque de cette agression : même parti, un vaincu reste vaincu. */
    Map<Long, FightRewards.Reward> settleHunts(RunningFight running, FightTeam winner) {
        Map<Boolean, List<CharacterId>> teams = running.fight().fighters().stream()
                .filter(fighter -> fighter.isPlayer() && !running.fight().isSummon(fighter.id()))
                .filter(fighter -> fighter.team() != winner || !running.departed(fighter.id()))
                .collect(Collectors.partitioningBy(fighter -> fighter.team() == winner,
                        Collectors.mapping(fighter -> new CharacterId(fighter.id()), Collectors.toList())));
        Map<Long, FightRewards.Reward> rewards = new HashMap<>();
        FightSteps.attempt("hunts", () -> hunts.settle(teams.get(true), teams.get(false))
                .forEach((id, reward) -> rewards.put(id.value(), reward)));
        return rewards;
    }

    /** Des joueurs ont gagné un défi ; celui qui a abandonné ses alliés n'en est pas. */
    void announceDuel(RunningFight running, FightTeam winner) {
        Fight fight = running.fight();
        fight.fighters().stream()
                .filter(fighter -> fighter.isPlayer() && fighter.team() == winner && !fight.isSummon(fighter.id())
                        && !running.departed(fighter.id()))
                .forEach(fighter -> duelListeners.forEach(listener -> FightSteps.attempt(
                        "duel won by fighter " + fighter.id(), () -> listener.accept(new CharacterId(fighter.id())))));
    }

    /** Les joueurs ont perdu contre des monstres, qu'ils soient tombés ou qu'ils aient abandonné. */
    void announceDefeat(Fight fight) {
        Set<Integer> monsters = fight.fighters().stream()
                .filter(fighter -> fighter.team() == FightTeam.DEFENDERS && !fight.isSummon(fighter.id()))
                .map(Fighter::combatant)
                .filter(Combatant.Monster.class::isInstance)
                .map(combatant -> ((Combatant.Monster) combatant).monster().id())
                .collect(Collectors.toUnmodifiableSet());
        fight.fighters().stream()
                .filter(fighter -> fighter.isPlayer() && fighter.team() == FightTeam.CHALLENGERS
                        && !fight.isSummon(fighter.id()))
                .forEach(loser -> defeatListeners.forEach(listener -> FightSteps.attempt(
                        "defeat of fighter " + loser.id(),
                        () -> listener.accept(new CharacterId(loser.id()), monsters))));
    }

    /** Ce que laissent les monstres vaincus d'un combat. */
    private record Remains(List<FightRewards.Defeated> defeated, Map<Integer, MonsterLoot> loot,
                           Map<Integer, Integer> species) {
    }

    private Remains remainsOf(RunningFight running) {
        Fight fight = running.fight();
        List<FightRewards.Defeated> defeated = new ArrayList<>();
        Map<Integer, MonsterLoot> loot = new HashMap<>();
        Map<Integer, Integer> defeatedSpecies = new HashMap<>();
        for (Fighter fighter : fight.fighters()) {
            if (fighter.combatant() instanceof Combatant.Monster monster && fighter.team() == FightTeam.DEFENDERS
                    && !fight.isSummon(fighter.id())) {
                int monsterId = monster.monster().id();
                defeatedSpecies.merge(monsterId, 1, Integer::sum);
                long experience = !running.rewarded() ? 0 : combatData.findMonsterGrades(monsterId).stream()
                        .filter(grade -> grade.level() == fighter.level())
                        .mapToLong(MonsterGradeStats::experience).findFirst().orElse(0);
                defeated.add(new FightRewards.Defeated(monsterId, fighter.level(), experience));
                loot.computeIfAbsent(monsterId, id -> lootOn(running, id));
            }
        }
        return new Remains(defeated, loot, defeatedSpecies);
    }

    private static int bonusOf(RunningFight running) {
        return running.starBonus() + running.challenges().map(FightChallenges::bonus).orElse(0);
    }

    /**
     * Le percepteur de la carte récolte en plus des joueurs, sans rien leur prendre.
     *
     * @return sa ligne dans la fenêtre de fin de combat ; vide sans percepteur
     */
    Optional<FightNotification.FightResult> harvest(RunningFight running, TaxCollectorWatch collectors) {
        return collectors.harvest(running.map().id(), collector -> {
            Remains remains = remainsOf(running);
            return FightRewards.distribute(List.of(collector), remains.defeated(), remains.loot(), rates,
                    bonusOf(running), random).get(collector.id());
        }).map(harvest -> new FightNotification.FightResult(harvest.collector(), true, 0, 0, 0, false,
                harvest.reward(), Optional.empty()));
    }

    private MonsterLoot lootOn(RunningFight running, int monsterId) {
        MonsterLoot loot = combatData.findMonsterLoot(monsterId);
        return new MonsterLoot(monsterId, running.rewarded() ? loot.minKamas() : 0, running.rewarded() ? loot.maxKamas() : 0,
                loot.drops().stream().filter(drop -> drop.fallsOn(running.map().id())).toList());
    }

    /** Les objets portés, et ceux dont ils ont l'apparence : des succès les demandent. */
    private Set<Integer> wornBy(CharacterId id) {
        return inventories.of(id).items().stream().filter(Item::isEquipped)
                .flatMapToInt(item -> IntStream.concat(IntStream.of(item.template().id()), item.appearance().stream()))
                .boxed().collect(Collectors.toSet());
    }

    /** Ce que la fenêtre de fin de combat montre pour ce combattant. */
    FightNotification.FightResult result(Fighter fighter, boolean winner, FightRewards.Reward reward,
                                        Optional<FightNotification.HonourResult> honour) {
        if (fighter.combatant() instanceof Combatant.Player player) {
            PlayerCharacter character = presence.find(player.character().id()).map(OnlinePlayer::character)
                    .or(() -> progressions.find(player.character().id())).orElse(player.character());
            CharacterSheet sheet = inventories.sheetOf(character, inventories.of(character.id()));
            return new FightNotification.FightResult(fighter, winner, sheet.experienceFloor(),
                    sheet.character().progress().experience(), sheet.experienceCeiling(),
                    progressions.isExperienceLocked(character.id()), reward, honour);
        }
        return new FightNotification.FightResult(fighter, winner, 0, 0, 0, false, reward, honour);
    }
}
