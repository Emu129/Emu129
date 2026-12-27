package fr.emu129.application.service.guild;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.random.RandomGenerator;

import fr.emu129.application.port.in.guild.TaxCollectorCount;
import fr.emu129.application.port.in.guild.TaxCollectorGoods;
import fr.emu129.application.port.in.guild.TaxCollectorSheet;
import fr.emu129.application.port.in.guild.TaxCollectorUseCase;
import fr.emu129.application.port.out.ExperienceRepository;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.GuildEvent;
import fr.emu129.application.port.out.GuildRepository;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.port.out.TaxCollectorRepository;
import fr.emu129.application.service.exchange.TaxCollectorChests;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.fight.Combatant;
import fr.emu129.domain.fight.FightRewards;
import fr.emu129.domain.fight.FightTeam;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.fight.FighterStats;
import fr.emu129.domain.guild.Guild;
import fr.emu129.domain.guild.GuildCharacteristic;
import fr.emu129.domain.guild.GuildId;
import fr.emu129.domain.guild.GuildLevels;
import fr.emu129.domain.guild.GuildMember;
import fr.emu129.domain.guild.GuildRight;
import fr.emu129.domain.guild.TaxCollector;
import fr.emu129.domain.guild.TaxCollectorId;
import fr.emu129.domain.guild.TaxCollectorName;
import fr.emu129.domain.monster.Resistances;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MapCoordinates;

/**
 * Les percepteurs de guilde. Leur récolte est gardée par {@link TaxCollectorChests}, leurs combats sont livrés par
 * {@link TaxCollectorBattles}. Pour ne jamais bloquer un combat, rien ici ne l'interroge en tenant un autre verrou.
 */
public final class TaxCollectorService implements TaxCollectorUseCase, TaxCollectorWatch {

    private final PresenceRegistry presence;
    private final GuildRepository guilds;
    private final TaxCollectorRepository collectors;
    private final MapRepository maps;
    private final ExperienceRepository experience;
    private final TaxCollectorChests chests;
    private final TaxCollectorBattles battles;
    private final GuildService guildService;
    private final Clock clock;
    private final RandomGenerator random;
    /** Ceux dont l'onglet des percepteurs est ouvert. */
    private final Set<CharacterId> watchers = ConcurrentHashMap.newKeySet();

    public TaxCollectorService(PresenceRegistry presence, GuildRepository guilds, TaxCollectorRepository collectors,
                               MapRepository maps, ExperienceRepository experience, TaxCollectorChests chests,
                               TaxCollectorBattles battles, GuildService guildService, Clock clock,
                               RandomGenerator random) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.guilds = Objects.requireNonNull(guilds, "guilds");
        this.collectors = Objects.requireNonNull(collectors, "collectors");
        this.maps = Objects.requireNonNull(maps, "maps");
        this.experience = Objects.requireNonNull(experience, "experience");
        this.chests = Objects.requireNonNull(chests, "chests");
        this.battles = Objects.requireNonNull(battles, "battles");
        this.guildService = Objects.requireNonNull(guildService, "guildService");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.random = Objects.requireNonNull(random, "random");
    }

    /** Un joueur, sa guilde et ce qu'il y est. */
    private record Membership(Guild guild, GuildMember member, int level, boolean valid) {
    }

    private Optional<Membership> membershipOf(CharacterId characterId) {
        return guilds.guildOf(characterId).flatMap(guilds::find).flatMap(guild -> {
            List<GuildMember> members = guilds.members(guild.id());
            return members.stream().filter(member -> member.id().equals(characterId)).findFirst()
                    .map(member -> new Membership(guild, member, levelOf(guild), guildService.isValid(guild, members.size())));
        });
    }

    private int levelOf(Guild guild) {
        return new GuildLevels(experience.load()).levelFor(guild.experience());
    }

    private Optional<TaxCollectorProfile> profileOf(TaxCollector collector) {
        return guilds.find(collector.guildId()).map(guild -> new TaxCollectorProfile(collector, guild, levelOf(guild)));
    }

    // ------------------------------------------------------------------ poser et retirer

    @Override
    public Hiring hire(CharacterId characterId) {
        Optional<OnlinePlayer> player = presence.find(characterId)
                .filter(found -> !found.fighting() && found.movement().isEmpty() && !chests.isBusy(characterId));
        Optional<Membership> author = membershipOf(characterId);
        if (player.isEmpty() || author.isEmpty()) {
            return new Hiring(Hiring.Outcome.NOT_ALLOWED, 0);
        }
        Optional<GameMap> map = maps.findById(player.get().mapId());
        Optional<Hiring> refusal = refusalOf(author.get(), map);
        if (refusal.isPresent()) {
            return refusal.get();
        }
        GuildId guildId = author.get().guild().id();
        PlayerCharacter owner = player.get().character();
        boolean paid = chests.pay(characterId, Guild.hireCostAt(author.get().level()), () -> collectors.add(guildId,
                TaxCollectorName.draw(random), owner, owner.position(), clock.instant()));
        if (!paid) {
            return new Hiring(Hiring.Outcome.TOO_EXPENSIVE, 0);
        }
        TaxCollector hired = collectors.onMap(owner.position().mapId()).orElseThrow();
        show(hired);
        tellGuild(guildId, new GuildEvent.TaxCollectorMoved(true, hired.name(), placeOf(hired), owner.name().value()));
        tellWatchers(guildId, listed(hired));
        return new Hiring(Hiring.Outcome.HIRED, 0);
    }

    private Optional<Hiring> refusalOf(Membership author, Optional<GameMap> map) {
        Hiring.Outcome outcome = null;
        long minutes = 0;
        if (!author.member().can(GuildRight.HIRE_TAX_COLLECTOR)) {
            outcome = Hiring.Outcome.NOT_ALLOWED;
        } else if (!author.valid()) {
            outcome = Hiring.Outcome.GUILD_TOO_SMALL;
        } else if (map.isEmpty() || maps.findFightPlaces(map.get().id()).filter(places -> places.fits(1, 1))
                .isEmpty()) {
            outcome = Hiring.Outcome.FORBIDDEN_MAP;
        } else if (collectors.onMap(map.get().id()).isPresent()) {
            outcome = Hiring.Outcome.MAP_TAKEN;
        } else {
            List<TaxCollector> hired = collectors.ofGuild(author.guild().id());
            minutes = restOn(map.get().id());
            if (hired.size() >= author.guild().boosts().valueOf(GuildCharacteristic.TAX_COLLECTORS)) {
                outcome = Hiring.Outcome.MAXIMUM_REACHED;
            } else if (hired.stream().anyMatch(other -> areaOf(other) == map.get().coordinates().subAreaId())) {
                outcome = Hiring.Outcome.AREA_TAKEN;
            } else if (minutes > 0) {
                outcome = Hiring.Outcome.RESTING;
            }
        }
        long rest = minutes;
        return Optional.ofNullable(outcome).map(reason -> new Hiring(reason, rest));
    }

    private int areaOf(TaxCollector collector) {
        return coordinatesOf(collector).subAreaId();
    }

    private MapCoordinates coordinatesOf(TaxCollector collector) {
        return maps.findById(collector.position().mapId()).map(GameMap::coordinates).orElse(MapCoordinates.UNKNOWN);
    }

    /** Minutes avant qu'un percepteur puisse revenir sur cette carte, arrondies au-dessus ; 0 s'il le peut déjà. */
    private long restOn(int mapId) {
        Instant now = clock.instant();
        return collectors.restEndOn(mapId).filter(end -> end.isAfter(now))
                .map(end -> Duration.between(now, end).toSeconds() / Duration.ofMinutes(1).toSeconds() + 1)
                .orElse(0L);
    }

    @Override
    public Removal remove(CharacterId characterId, long actorId) {
        Optional<OnlinePlayer> player = freePlayer(characterId);
        Optional<TaxCollector> collector = collectorNear(characterId, actorId);
        if (player.isEmpty() || collector.isEmpty()) {
            return Removal.BUSY;
        }
        Optional<Membership> author = membershipOf(characterId)
                .filter(found -> found.guild().id().equals(collector.get().guildId()));
        if (author.isEmpty()) {
            return Removal.NOT_YOURS;
        }
        if (!collector.get().canBeCollectedBy(author.get().member())) {
            return Removal.NOT_ALLOWED;
        }
        TaxCollectorId id = collector.get().id();
        if (!chests.seal(id)) {
            return Removal.BUSY;
        }
        TaxCollector leaving = collectors.find(id).orElse(collector.get());
        chests.share(id, List.of(characterId));
        guildService.gainExperience(leaving.guildId(), leaving.experience());
        tellGuild(leaving.guildId(), new GuildEvent.TaxCollectorMoved(false, leaving.name(), placeOf(leaving),
                player.get().character().name().value()));
        gone(leaving, author.get().level());
        return Removal.REMOVED;
    }

    /** Il n'est plus dans la sauvegarde : sa carte et sa guilde l'apprennent, et la carte se repose. */
    private void gone(TaxCollector collector, int guildLevel) {
        collectors.restOn(collector.position().mapId(), clock.instant().plus(TaxCollector.restAfter(guildLevel)));
        chests.unseal(collector.id());
        tellMap(collector, new GameNotification.InhabitantRemoved(collector.id().actorId()));
        countOf(collector.guildId()).ifPresent(count -> tellWatchers(collector.guildId(),
                new GuildEvent.TaxCollectorUnlisted(count, collector.id())));
    }

    /** La guilde disparaît, ses percepteurs aussi. */
    public void dismissAll(Guild guild) {
        int level = levelOf(guild);
        collectors.ofGuild(guild.id()).forEach(collector -> {
            collectors.remove(collector.id());
            if (!chests.isSealed(collector.id())) {
                gone(collector, level);
            }
        });
    }

    // ------------------------------------------------------------------ ce que l'on en voit

    @Override
    public Optional<Roster> watch(CharacterId characterId) {
        Optional<Membership> member = membershipOf(characterId).filter(Membership::valid);
        member.ifPresent(found -> watchers.add(characterId));
        return member.map(found -> {
            List<TaxCollector> hired = collectors.ofGuild(found.guild().id());
            return new Roster(countOf(found.guild(), hired.size()), hired.stream().map(this::sheetOf).toList());
        });
    }

    @Override
    public void stopWatching(CharacterId characterId) {
        watchers.remove(characterId);
    }

    private TaxCollectorCount countOf(Guild guild, int hired) {
        return new TaxCollectorCount(hired, guild.boosts().valueOf(GuildCharacteristic.TAX_COLLECTORS),
                Guild.hireCostAt(levelOf(guild)));
    }

    private Optional<TaxCollectorCount> countOf(GuildId id) {
        return guilds.find(id).map(guild -> countOf(guild, collectors.ofGuild(id).size()));
    }

    private TaxCollectorSheet sheetOf(TaxCollector collector) {
        return battles.siegeOf(collector.id())
                .map(siege -> new TaxCollectorSheet(collector,
                        siege.recruiting() ? TaxCollectorSheet.State.ATTACKED : TaxCollectorSheet.State.FIGHTING,
                        siege.remaining(), siege.recruitment(), siege.maxDefenders(),
                        siege.defenders().stream().map(TaxCollectorService::toSheet).toList(), siege.attackers()))
                .orElseGet(() -> new TaxCollectorSheet(collector, TaxCollectorSheet.State.COLLECTING, Duration.ZERO,
                        Duration.ZERO, 0, List.of(), List.of()));
    }

    private static TaxCollectorSheet.Defender toSheet(TaxCollectorBattles.Defender defender) {
        return new TaxCollectorSheet.Defender(defender.character(), defender.priority());
    }

    private Optional<GuildEvent> listed(TaxCollector collector) {
        return countOf(collector.guildId())
                .map(count -> new GuildEvent.TaxCollectorListed(count, sheetOf(collector)));
    }

    @Override
    public List<Appearance> collectorsAround(CharacterId characterId) {
        return presence.find(characterId).flatMap(player -> collectors.onMap(player.mapId()))
                .filter(collector -> battles.siegeOf(collector.id()).isEmpty())
                .flatMap(this::profileOf)
                .map(profile -> new Appearance(profile.collector(), profile.guild().identity(), profile.level()))
                .stream().toList();
    }

    @Override
    public Optional<Presentation> talkTo(CharacterId characterId, long actorId) {
        return collectorNear(characterId, actorId).flatMap(this::profileOf)
                .map(profile -> new Presentation(profile.guild().name().value(),
                        profile.valueOf(GuildCharacteristic.PODS), profile.valueOf(GuildCharacteristic.PROSPECTING),
                        profile.valueOf(GuildCharacteristic.WISDOM),
                        collectors.ofGuild(profile.guild().id()).size()));
    }

    /** Le percepteur que représente cet acteur, s'il est bien sur la carte du joueur. */
    private Optional<TaxCollector> collectorNear(CharacterId characterId, long actorId) {
        return presence.find(characterId).filter(player -> !player.fighting())
                .flatMap(player -> TaxCollectorId.ofActor(actorId).flatMap(collectors::find)
                        .filter(collector -> collector.position().mapId() == player.mapId()));
    }

    private Optional<OnlinePlayer> freePlayer(CharacterId characterId) {
        return presence.find(characterId).filter(player -> !player.fighting() && !chests.isBusy(characterId));
    }

    // ------------------------------------------------------------------ relever la collecte

    @Override
    public Optional<TaxCollectorGoods> collect(CharacterId characterId, long actorId) {
        return collectorNear(characterId, actorId)
                .filter(collector -> membershipOf(characterId)
                        .filter(member -> member.guild().id().equals(collector.guildId())
                                && collector.canBeCollectedBy(member.member())).isPresent())
                .flatMap(collector -> chests.open(characterId, collector.id()));
    }

    @Override
    public boolean withdrawItem(CharacterId characterId, long itemId, int quantity) {
        return chests.withdrawItem(characterId, itemId, quantity);
    }

    @Override
    public boolean withdrawKamas(CharacterId characterId, long amount) {
        return chests.withdrawKamas(characterId, amount);
    }

    @Override
    public boolean closeCollection(CharacterId characterId) {
        Optional<TaxCollectorChests.Collection> collection = chests.close(characterId);
        collection.filter(TaxCollectorChests.Collection::emptied).ifPresent(done ->
                collectors.find(done.collectorId()).ifPresentOrElse(
                        collector -> finish(characterId, collector, done), () -> chests.unseal(done.collectorId())));
        return collection.isPresent();
    }

    private void finish(CharacterId characterId, TaxCollector collector, TaxCollectorChests.Collection collection) {
        int level = profileOf(collector).map(TaxCollectorProfile::level).orElse(1);
        String memberName = presence.find(characterId).map(player -> player.character().name().value()).orElse("");
        collectors.remove(collector.id());
        guildService.gainExperience(collector.guildId(), collector.experience());
        tellGuild(collector.guildId(), new GuildEvent.TaxCollectorCollected(collector.name(), placeOf(collector),
                memberName, collector.experience(), collection.items(), collection.kamas()));
        gone(collector, level);
    }

    @Override
    public void leaveGame(CharacterId characterId) {
        stopWatching(characterId);
        stopDefending(characterId);
        closeCollection(characterId);
    }

    // ------------------------------------------------------------------ attaquer et défendre

    @Override
    public Attack attack(CharacterId characterId, long actorId) {
        Optional<TaxCollectorProfile> target = collectorNear(characterId, actorId).flatMap(this::profileOf);
        if (target.isEmpty() || freePlayer(characterId).isEmpty() || guilds.guildOf(characterId)
                .filter(target.get().guild().id()::equals).isPresent()) {
            return Attack.REFUSED;
        }
        TaxCollectorId id = target.get().collector().id();
        if (!chests.seal(id)) {
            return chests.isBeingCollected(id) ? Attack.BEING_COLLECTED : Attack.REFUSED;
        }
        if (!battles.attack(characterId, target.get())) {
            chests.unseal(id);
            return Attack.REFUSED;
        }
        return Attack.STARTED;
    }

    @Override
    public Defence defend(CharacterId characterId, long collectorId, Optional<CharacterId> replaced) {
        Optional<OnlinePlayer> player = presence.find(characterId);
        Optional<TaxCollector> collector = collectorId <= 0 ? Optional.empty()
                : collectors.find(new TaxCollectorId(collectorId));
        Optional<GuildMember> member = membershipOf(characterId)
                .filter(found -> collector.filter(wanted -> wanted.guildId().equals(found.guild().id())).isPresent())
                .map(Membership::member);
        if (player.isEmpty() || member.isEmpty()) {
            return Defence.REFUSED;
        }
        return switch (battles.enrol(collector.get().id(), new TaxCollectorBattles.Defender(player.get().character(),
                member.get().can(GuildRight.DEFENCE_PRIORITY)), replaced)) {
            case ENROLLED -> Defence.ENROLLED;
            case BUSY -> Defence.BUSY;
            case REFUSED -> Defence.REFUSED;
        };
    }

    @Override
    public void stopDefending(CharacterId characterId) {
        battles.withdraw(characterId);
    }

    // ------------------------------------------------------------------ ce que lui signalent les combats

    @Override
    public Optional<Harvest> harvest(int mapId, Function<Fighter, FightRewards.Reward> share) {
        return collectors.onMap(mapId).flatMap(this::profileOf).flatMap(profile -> {
            Fighter looter = looterOf(profile);
            FightRewards.Reward gained = share.apply(looter);
            FightRewards.Reward kept = new FightRewards.Reward(TaxCollector.experienceKeptOf(gained.experience()),
                    gained.kamas(), gained.items());
            return chests.store(profile.collector().id(), kept, profile.valueOf(GuildCharacteristic.PODS))
                    .map(stored -> new Harvest(looter, stored));
        });
    }

    /** Il compte comme un vainqueur de plus, avec la sagesse et la prospection de sa guilde. */
    private static Fighter looterOf(TaxCollectorProfile profile) {
        FighterStats stats = new FighterStats(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
                profile.valueOf(GuildCharacteristic.WISDOM), profile.valueOf(GuildCharacteristic.PROSPECTING));
        return new Fighter(profile.collector().id().actorId(), FightTeam.CHALLENGERS,
                new Combatant.Collector(profile.collector().name()), profile.level(),
                profile.collector().position().cellId(), 1, 1, 0, 0, 0, Resistances.NONE, stats, Map.of(), true,
                false);
    }

    @Override
    public boolean isAvailable(CharacterId characterId) {
        return !chests.isBusy(characterId);
    }

    @Override
    public void attacked(TaxCollectorId id) {
        collectors.find(id).ifPresent(collector -> {
            tellGuild(collector.guildId(), new GuildEvent.TaxCollectorAlert(
                    GuildEvent.TaxCollectorAlert.Fate.ATTACKED, collector.name(), placeOf(collector)));
            tellWatchers(collector.guildId(), listed(collector));
        });
    }

    @Override
    public void attackerJoined(TaxCollectorId id, PlayerCharacter attacker) {
        tellWatchers(id, new GuildEvent.AttackerJoined(id, attacker));
    }

    @Override
    public void attackerLeft(TaxCollectorId id, CharacterId attackerId) {
        tellWatchers(id, new GuildEvent.AttackerGone(id, attackerId));
    }

    @Override
    public void defenderEnrolled(TaxCollectorId id, TaxCollectorBattles.Defender defender,
                                 boolean reservist) {
        tellWatchers(id, new GuildEvent.DefenderEnrolled(id, toSheet(defender)));
    }

    @Override
    public void defenderGone(TaxCollectorId id, CharacterId defenderId) {
        tellWatchers(id, new GuildEvent.DefenderGone(id, defenderId));
    }

    @Override
    public void recruitmentEnded(TaxCollectorId id) {
        collectors.find(id).ifPresent(collector -> tellWatchers(collector.guildId(), listed(collector)));
    }

    @Override
    public Map<CharacterId, FightRewards.Reward> plunder(TaxCollectorId id, List<CharacterId> attackers) {
        Optional<TaxCollectorProfile> profile = collectors.find(id).flatMap(this::profileOf);
        if (profile.isEmpty()) {
            return Map.of();
        }
        TaxCollector collector = profile.get().collector();
        Map<CharacterId, FightRewards.Reward> rewards = new HashMap<>(chests.share(id, attackers));
        long experienceEach = attackers.isEmpty() ? 0 : collector.experience() / attackers.size();
        rewards.replaceAll((attacker, reward) -> guilds.guildOf(attacker).map(guildId -> {
            guildService.gainExperience(guildId, experienceEach);
            return new FightRewards.Reward(0, 0, experienceEach, reward.kamas(), reward.items());
        }).orElse(reward));
        tellGuild(collector.guildId(), new GuildEvent.TaxCollectorAlert(GuildEvent.TaxCollectorAlert.Fate.DIED,
                collector.name(), placeOf(collector)));
        gone(collector, profile.get().level());
        return rewards;
    }

    @Override
    public void battleEnded(TaxCollectorId id, boolean survived) {
        chests.unseal(id);
        collectors.find(id).ifPresent(collector -> {
            show(collector);
            if (survived) {
                tellGuild(collector.guildId(), new GuildEvent.TaxCollectorAlert(
                        GuildEvent.TaxCollectorAlert.Fate.SURVIVED, collector.name(), placeOf(collector)));
            }
            tellWatchers(collector.guildId(), listed(collector));
        });
    }

    // ------------------------------------------------------------------ prévenir

    private GuildEvent.TaxCollectorPlace placeOf(TaxCollector collector) {
        MapCoordinates coordinates = coordinatesOf(collector);
        MapPosition position = collector.position();
        return new GuildEvent.TaxCollectorPlace(position.mapId(), coordinates.x(), coordinates.y());
    }

    private void show(TaxCollector collector) {
        profileOf(collector).ifPresent(profile -> tellMap(collector, new GameNotification.TaxCollectorAppeared(
                collector, profile.guild().identity(), profile.level())));
    }

    private void tellMap(TaxCollector collector, GameNotification notification) {
        presence.playersOn(collector.position().mapId()).stream().filter(player -> !player.fighting())
                .forEach(player -> player.connection().notify(notification));
    }

    private void tellGuild(GuildId guildId, GuildEvent event) {
        membersOnline(guildId).forEach(player ->
                player.connection().notify(new GameNotification.GuildChanged(event)));
    }

    private void tellWatchers(GuildId guildId, GuildEvent event) {
        membersOnline(guildId).stream().filter(player -> watchers.contains(player.character().id()))
                .forEach(player -> player.connection().notify(new GameNotification.GuildChanged(event)));
    }

    private void tellWatchers(GuildId guildId, Optional<GuildEvent> event) {
        event.ifPresent(found -> tellWatchers(guildId, found));
    }

    private void tellWatchers(TaxCollectorId id, GuildEvent event) {
        collectors.find(id).ifPresent(collector -> tellWatchers(collector.guildId(), event));
    }

    private List<OnlinePlayer> membersOnline(GuildId guildId) {
        return presence.all().stream()
                .filter(player -> player.guild().filter(guild -> guild.id().equals(guildId)).isPresent()).toList();
    }
}
