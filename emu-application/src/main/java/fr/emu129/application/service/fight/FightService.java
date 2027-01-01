package fr.emu129.application.service.fight;

import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntFunction;
import java.util.function.IntSupplier;
import java.util.function.ToIntFunction;
import java.util.random.RandomGenerator;

import fr.emu129.application.port.in.fight.FightUseCase;
import fr.emu129.application.port.out.CombatDataRepository;
import fr.emu129.application.port.out.FightScheduler;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.MonsterRepository;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.port.out.SpellbookRepository;
import fr.emu129.application.service.character.Allegiances;
import fr.emu129.application.service.character.Progressions;
import fr.emu129.application.service.conquest.ZoneBonus;
import fr.emu129.application.service.game.MapPopulations;
import fr.emu129.application.service.guild.GuildExperience;
import fr.emu129.application.service.hunt.HuntSpoils;
import fr.emu129.application.service.item.Gifts;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.mount.MountHunt;
import fr.emu129.application.service.mount.RiderExperience;
import fr.emu129.application.service.vitality.Lives;
import fr.emu129.application.service.world.Dungeons;
import fr.emu129.domain.achievement.Deed;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.fight.ArrangedFight;
import fr.emu129.domain.fight.FightRates;
import fr.emu129.domain.fight.FightTeam;
import fr.emu129.domain.fight.MonsterScript;
import fr.emu129.domain.fight.TeamOption;
import fr.emu129.domain.item.SoulStone;
import fr.emu129.domain.monster.MonsterGroup;
import fr.emu129.domain.monster.SummonedMonster;
import fr.emu129.domain.world.PathStep;

/**
 * Les combats du jeu : cette façade reçoit les demandes des joueurs et les réglages du serveur, et confie chaque
 * moment du combat à celui qui en répond — engagement ({@link MonsterEngagements}, {@link Duels},
 * {@link Reinforcements}), tours ({@link FightTurns}, {@link FighterActions}), départs ({@link Departures}) et fin
 * ({@link FightEnding}).
 *
 * <p>Chaque combat n'est touché que par un fil à la fois (verrou sur le combat) : les demandes des joueurs et
 * les minuteurs peuvent arriver en même temps.
 */
public final class FightService implements FightUseCase {

    /** Temps de placement, comme sur les serveurs officiels. */
    public static final Duration PLACEMENT_TIME = Duration.ofSeconds(45);
    /** Temps d'un tour de joueur. */
    public static final Duration TURN_TIME = Duration.ofSeconds(30);
    /** Un monstre rend la main après ce court délai, plus le temps de montrer ce qu'il a fait. */
    public static final Duration MONSTER_TURN_TIME = Duration.ofMillis(800);
    /** Des monstres reviennent sur la carte ce temps après leur défaite. */
    public static final Duration RESPAWN_TIME = Duration.ofSeconds(30);

    private final PresenceRegistry presence;
    private final RunningFights fights;
    private final FightSpoils spoils;
    private final FightSpectators spectators;
    private final TaxCollectorSieges sieges;
    private final PrismSieges prismSieges;
    private final MonsterAggressions aggressions;
    private final Sentries sentries;
    private final TeamOptions teamOptions;
    private final FightFlags flags;
    private final MonsterEngagements engagements;
    private final Duels duels;
    private final Reinforcements reinforcements;
    private final FighterFactory fighterFactory;
    private final ChallengeReferee referee;
    private final FightTurns turns;
    private final FighterActions actions;
    private final FightLosses losses;
    private final FightEnding ending;
    private final Departures departures;

    /** @param dungeons salles de donjon, où une victoire fait passer à la suivante ; vide sans donjons */
    public FightService(PresenceRegistry presence, MapRepository maps, MapPopulations populations,
                        CombatDataRepository combatData, MonsterRepository monsters, Inventories inventories,
                        SpellbookRepository spellbooks, Lives lives, Progressions progressions, Gifts gifts,
                        Defeats defeats, Allegiances allegiances, FightScheduler scheduler,
                        Optional<Dungeons> dungeons, Clock clock, RandomGenerator random) {
        this(presence, maps, populations, combatData, monsters, inventories, spellbooks, lives, progressions, gifts,
                defeats, allegiances, scheduler, dungeons, clock, random, RiderExperience.NONE,
                FightRates.CLASSIC);
    }

    /**
     * @param dungeons        salles de donjon, où une victoire fait passer à la suivante ; vide sans donjons
     * @param riderExperience part de l'expérience des vainqueurs que prend la dragodinde qu'ils chevauchent
     * @param rates           multiplicateurs du serveur sur le gain des combats
     */
    public FightService(PresenceRegistry presence, MapRepository maps, MapPopulations populations,
                        CombatDataRepository combatData, MonsterRepository monsters, Inventories inventories,
                        SpellbookRepository spellbooks, Lives lives, Progressions progressions, Gifts gifts,
                        Defeats defeats, Allegiances allegiances, FightScheduler scheduler,
                        Optional<Dungeons> dungeons, Clock clock, RandomGenerator random,
                        RiderExperience riderExperience, FightRates rates) {
        this.presence = Objects.requireNonNull(presence, "presence");
        HonourSpoils honour = new HonourSpoils(allegiances);
        fighterFactory = new FighterFactory(combatData, monsters, inventories, spellbooks);
        Map<CharacterId, RunningFight> byCharacter = new ConcurrentHashMap<>();
        spectators = new FightSpectators(presence, byCharacter);
        fights = new RunningFights(presence, spectators, byCharacter);
        spoils = new FightSpoils(presence, fights, combatData, inventories, progressions, gifts, riderExperience,
                random, rates);
        teamOptions = new TeamOptions(presence);
        sentries = new Sentries(presence, maps, allegiances);
        aggressions = new MonsterAggressions(monsters, populations, allegiances);
        flags = new FightFlags(presence, fights, honour, teamOptions, spectators);
        FightOpenings openings = new FightOpenings(presence, maps, fights, flags, spectators, sentries, fighterFactory,
                scheduler, clock, random, this::begin);

        Sieges.Tools siegeTools = new Sieges.Tools(fights, openings, presence, maps, fighterFactory, scheduler, clock,
                new ConcurrentHashMap<>());
        sieges = new TaxCollectorSieges(siegeTools);
        prismSieges = new PrismSieges(siegeTools, honour);
        duels = new Duels(presence, maps, honour, new Knights(maps, monsters, fighterFactory), fighterFactory, fights,
                openings, flags, spectators);
        engagements = new MonsterEngagements(presence, maps, populations, monsters, fighterFactory, sentries,
                aggressions, fights, openings, flags, spectators, duels);
        reinforcements = new Reinforcements(presence, fights, openings, fighterFactory, teamOptions, honour);

        referee = new ChallengeReferee(fights, dungeons, random);
        losses = new FightLosses(defeats);
        MapReturn mapReturn = new MapReturn(presence, progressions, inventories, lives);
        ending = new FightEnding(presence, populations, dungeons, fights, flags, spectators,
                new FightResults(fights, referee, spoils, honour, sieges, prismSieges, clock), losses, mapReturn,
                scheduler);
        SpellShows casts = new SpellShows(fights, referee, combatData, inventories, gifts);
        turns = new FightTurns(fights, flags, referee, casts, ending, scheduler, clock, random,
                fighterFactory::passivesOf);
        actions = new FighterActions(fights, turns, referee, casts, combatData, random);
        departures = new Departures(presence, fights, spectators, turns, ending, losses, mapReturn, spoils, honour,
                prismSieges);
    }

    /** @param byMonster ce que fait un monstre de ce modèle à son tour, s'il ne joue pas comme les autres */
    public void scriptMonstersWith(IntFunction<Optional<MonsterScript>> byMonster) {
        turns.scriptMonstersWith(byMonster);
    }

    /** @param watcher prévenu quand une étape d'un combat échoue */
    public void watchFailuresWith(FightFailures watcher) {
        fights.watchFailuresWith(watcher);
    }

    /** @param bodies monstre dont un joueur incarné prend la vie et les forces ; vide pour les autres */
    public void embodyWith(Function<CharacterId, Optional<SummonedMonster>> bodies) {
        fighterFactory.embodyWith(bodies);
    }

    /** Les succès et les objets magiques ne suivent que les vrais joueurs. */
    private static Consumer<CharacterId> ofPlayers(Consumer<CharacterId> listener) {
        Objects.requireNonNull(listener, "listener");
        return id -> {
            if (!id.isBot()) {
                listener.accept(id);
            }
        };
    }

    private static <T> BiConsumer<CharacterId, T> withPlayers(BiConsumer<CharacterId, T> listener) {
        Objects.requireNonNull(listener, "listener");
        return (id, news) -> {
            if (!id.isBot()) {
                listener.accept(id, news);
            }
        };
    }

    private void begin(RunningFight running) {
        turns.beginFight(running);
    }

    /** Ceux qui regardent les combats. */
    public FightSpectators spectators() {
        return spectators;
    }

    /** Les monstres qui attaquent d'eux-mêmes. */
    public MonsterAggressions aggressions() {
        return aggressions;
    }

    /** Les joueurs qui attaquent d'eux-mêmes les ennemis qui s'approchent. */
    public Sentries sentries() {
        return sentries;
    }

    /** Les attaques de percepteurs. */
    public TaxCollectorSieges sieges() {
        return sieges;
    }

    /** Les attaques de prismes. */
    public PrismSieges prismSieges() {
        return prismSieges;
    }

    /** Appelle listener pour chaque joueur qui perd un combat ou l'abandonne, sauf un défi. */
    public void onFightLost(Consumer<CharacterId> listener) {
        losses.onFightLost(ofPlayers(listener));
    }

    /** Appelle listener pour chaque joueur qui finit un combat, gagné, perdu ou abandonné, sauf un défi. */
    public void onFightFought(Consumer<CharacterId> listener) {
        losses.onFightFought(ofPlayers(listener));
    }

    /** Appelle listener pour chaque joueur qui finit de jouer le rôle d'un autre : ses sorts lui reviennent. */
    public void onRoleLeft(Consumer<CharacterId> listener) {
        ending.onRoleLeft(ofPlayers(listener));
    }

    /** Appelle listener pour chaque joueur revenu sur sa carte après un combat, quel qu'il soit. */
    public void onBackOnMap(Consumer<CharacterId> listener) {
        ending.onBackOnMap(ofPlayers(listener));
    }

    /** Prévient listener des monstres vaincus par chaque joueur vainqueur, et des challenges réussis. */
    public void onDeed(BiConsumer<CharacterId, Deed> listener) {
        spoils.onDeed(listener);
    }

    /** Les challenges que demandent des succès, contre un gardien de donjon. */
    public void onGuardianFought(TrialSource source) {
        referee.onGuardianFought(source);
    }

    /** Ce que demandent les succès contre un monstre. */
    @FunctionalInterface
    public interface TrialSource {

        /**
         * @param players joueurs du combat
         * @return succès qu'un des joueurs n'a pas encore, par numéro de challenge à réussir contre ce monstre
         */
        Map<Integer, Integer> trialsAgainst(int monsterId, Set<CharacterId> players);
    }

    /**
     * Appelle listener pour chaque joueur vainqueur d'un combat contre des monstres, avec le nombre de monstres
     * vaincus de chaque espèce (invocations exclues).
     */
    public void onMonstersDefeated(BiConsumer<CharacterId, Map<Integer, Integer>> listener) {
        spoils.onMonstersDefeated(withPlayers(listener));
    }

    /** Comme {@link #onMonstersDefeated}, bots compris : eux aussi viennent à bout d'une tour, étage après étage. */
    public void onMonstersDefeatedByAnyone(BiConsumer<CharacterId, Map<Integer, Integer>> listener) {
        spoils.onMonstersDefeated(listener);
    }

    /**
     * Appelle listener pour chaque joueur vainqueur d'un combat contre des monstres, avec les âmes qu'ils libèrent ;
     * jamais pour ceux qu'une pierre d'âme a relâchés dans une arène.
     */
    public void onSoulsFreed(BiConsumer<CharacterId, List<SoulStone.Soul>> listener) {
        spoils.onSoulsFreed(withPlayers(listener));
    }

    /** Un joueur n'attaque que les monstres que lui laisse ce choix. */
    public void shieldMonstersWith(BiPredicate<CharacterId, Integer> allowed) {
        engagements.shieldMonstersWith(allowed);
    }

    /** Attaquer un groupe pour lequel {@code fights} prévoit un combat lance celui-là, et le groupe reste sur la carte. */
    public void arrangeWith(BiFunction<Integer, MonsterGroup, Optional<ArrangedFight>> fights) {
        engagements.arrangeWith(fights);
    }

    /** @param listener prévenu de celui qui rejoint un monstre qu'il ne peut pas attaquer */
    public void onShielded(BiConsumer<CharacterId, Integer> listener) {
        engagements.onShielded(withPlayers(listener));
    }

    /** Appelle listener pour chaque joueur qui gagne un défi contre d'autres joueurs. */
    public void onDuelWon(Consumer<CharacterId> listener) {
        spoils.onDuelWon(ofPlayers(listener));
    }

    /** Appelle listener pour chaque joueur battu par des monstres, avec leurs espèces (invocations exclues). */
    public void onDefeat(BiConsumer<CharacterId, Set<Integer>> listener) {
        spoils.onDefeat(withPlayers(listener));
    }

    /** Viandes et objets de quête ne reviennent qu'aux joueurs qui en remplissent la condition. */
    public void checkDropsWith(DropConditions conditions) {
        spoils.checkDropsWith(conditions::areMetBy);
    }

    /** La guilde des vainqueurs prend sa part de leur expérience. */
    public void shareExperienceWith(GuildExperience guilds) {
        spoils.shareExperienceWith(guilds);
    }

    /** @param absorption vrai si l'arme qui incarne ce joueur a pris cette expérience pour elle */
    public void absorbExperienceWith(BiPredicate<CharacterId, Long> absorption) {
        spoils.absorbExperienceWith(absorption);
    }

    /** La zone du combat change ce que gagne chaque vainqueur, selon le camp qui la tient. */
    public void enrichWith(ZoneBonus bonus) {
        spoils.enrichWith(bonus);
    }

    /** Certains progressent plus ou moins vite que les joueurs, avec le même butin. */
    public void paceExperienceWith(ToIntFunction<CharacterId> percent) {
        spoils.paceExperienceWith(percent);
    }

    /** Des vaincus peuvent finir ailleurs qu'à leur point de sauvegarde. */
    public void holdLosersWith(Captures captors) {
        losses.holdLosersWith(captors);
    }

    /** Une agression règle les contrats de traque entre les deux équipes. */
    public void settleHuntsWith(HuntSpoils hunts) {
        spoils.settleHuntsWith(hunts);
    }

    /** @param sameParty le meneur d'une équipe et celui qui veut le rejoindre sont-ils du même groupe ? */
    public void recognizePartiesWith(BiPredicate<CharacterId, CharacterId> sameParty) {
        teamOptions.recognizePartiesWith(sameParty);
    }

    /** @param players joueurs qu'une équipe admet contre des monstres */
    public void limitTeamsWith(IntSupplier players) {
        reinforcements.limitTeamsWith(players);
    }

    /** Les vainqueurs qui apprivoisent peuvent capturer une dragodinde sauvage. */
    public void captureMountsWith(MountHunt hunt) {
        spoils.captureMountsWith(hunt);
    }

    /** Les vainqueurs qui capturent les âmes peuvent en remplir leur pierre. */
    public void captureSoulsWith(SoulHunt hunt) {
        spoils.captureSoulsWith(hunt);
    }

    // ------------------------------------------------------------------ demandes des joueurs

    @Override
    public boolean engageMonsters(CharacterId characterId) {
        return engagements.engageMonsters(characterId);
    }

    @Override
    public boolean fightMonsters(CharacterId characterId, ArrangedFight arranged) {
        return engagements.fightMonsters(characterId, arranged);
    }

    @Override
    public boolean challenge(CharacterId characterId, CharacterId targetId) {
        return duels.challenge(characterId, targetId);
    }

    @Override
    public void answerChallenge(CharacterId characterId, CharacterId otherId, boolean accept) {
        duels.answerChallenge(characterId, otherId, accept);
    }

    @Override
    public boolean aggress(CharacterId characterId, CharacterId targetId) {
        return duels.aggress(characterId, targetId);
    }

    @Override
    public Joining joinFight(CharacterId characterId, int fightId, long teamId) {
        return reinforcements.joinFight(characterId, fightId, teamId);
    }

    /** Les combats contre des monstres où un bot peut encore donner un coup de main. */
    public List<OpenFight> openToBots() {
        return reinforcements.openToBots();
    }

    /** Le combat contre des monstres où ce joueur se place, s'il est ouvert ; il peut être complet. */
    public Optional<OpenFight> placementOf(CharacterId player) {
        return reinforcements.placementOf(player);
    }

    /**
     * @param level      celui du personnage qui l'a lancé
     * @param helpWanted il demande de l'aide
     * @param room       combien de bots peuvent encore venir
     */
    public record OpenFight(int id, int mapId, long leaderId, int level, boolean helpWanted, int room) {
    }

    @Override
    public boolean isFighting(CharacterId characterId) {
        return fights.engaged(characterId) || spectators.isWatching(characterId);
    }

    /**
     * Les joueurs de l'équipe de ce joueur, lui compris, ou les autres spectateurs s'il regarde un combat ; vide s'il
     * n'est dans aucun combat.
     */
    public List<CharacterId> teammatesOf(CharacterId characterId) {
        return fights.teammatesOf(characterId);
    }

    @Override
    public void changePlace(CharacterId characterId, int cellId) {
        turns.changePlace(characterId, cellId);
    }

    @Override
    public void setReady(CharacterId characterId, boolean ready) {
        turns.setReady(characterId, ready);
    }

    @Override
    public void showFighters(CharacterId characterId) {
        fights.withFight(characterId, running -> presence.find(characterId)
                .ifPresent(player -> FightReplay.show(running, player.connection())));
        spectators.show(characterId);
    }

    @Override
    public void disconnect(CharacterId characterId) {
        sentries.relieve(characterId);
        duels.cancelChallengesOf(characterId);
        spectators.leave(characterId);
        sieges.withdraw(characterId);
        prismSieges.withdraw(characterId);
        departures.disconnect(characterId);
    }

    @Override
    public boolean rejoin(CharacterId characterId) {
        return departures.rejoin(characterId);
    }

    @Override
    public boolean move(CharacterId characterId, List<PathStep> path) {
        return actions.move(characterId, path);
    }

    @Override
    public boolean castSpell(CharacterId characterId, int spellId, int cellId) {
        return actions.castSpell(characterId, spellId, cellId);
    }

    @Override
    public boolean attackWithWeapon(CharacterId characterId, int cellId) {
        return actions.attackWithWeapon(characterId, cellId);
    }

    @Override
    public void finishMove(CharacterId characterId) {
        actions.finishMove(characterId);
    }

    @Override
    public void passTurn(CharacterId characterId) {
        turns.passTurn(characterId);
    }

    @Override
    public void flee(CharacterId characterId) {
        departures.flee(characterId);
    }

    @Override
    public void expel(CharacterId leaderId, long fighterId) {
        departures.expel(leaderId, fighterId);
    }

    @Override
    public void toggleTeamOption(CharacterId characterId, TeamOption option) {
        fights.withFight(characterId, running -> teamOptions.toggle(running, characterId, option));
    }

    @Override
    public void showCell(CharacterId characterId, int cellId) {
        fights.withFight(characterId, running -> teamOptions.showCell(running, characterId, cellId));
    }

    @Override
    public void showChallengeTarget(CharacterId characterId, int challengeNumber) {
        fights.withFight(characterId, running -> teamOptions.showChallengeTarget(running, characterId, challengeNumber));
    }

    @Override
    public int showFightsOnMap(CharacterId characterId) {
        return flags.showFightsOnMap(characterId);
    }

    /**
     * Commande des maîtres du jeu : tous les adversaires du joueur tombent, il gagne.
     *
     * @return faux s'il n'est pas en combat
     */
    public boolean winFight(CharacterId characterId) {
        boolean[] won = new boolean[1];
        fights.withFight(characterId, running -> {
            FightTeam team = running.fight().fighter(characterId.value()).orElseThrow().team();
            running.fight().defeat(team == FightTeam.CHALLENGERS ? FightTeam.DEFENDERS : FightTeam.CHALLENGERS);
            won[0] = true;
            ending.finishWith(running, team);
        });
        return won[0];
    }
}
