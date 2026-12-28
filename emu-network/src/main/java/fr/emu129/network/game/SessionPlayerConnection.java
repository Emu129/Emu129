package fr.emu129.network.game;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

import fr.emu129.application.port.out.AuctionEvent;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.PlayerConnection;
import fr.emu129.domain.character.Characteristic;
import fr.emu129.domain.character.LifeState;
import fr.emu129.domain.chat.ChatChannel;
import fr.emu129.domain.fight.Buff;
import fr.emu129.domain.fight.Combatant;
import fr.emu129.domain.fight.Fight;
import fr.emu129.domain.fight.FightTeam;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.fight.Mark;
import fr.emu129.domain.fight.SpellCasting;
import fr.emu129.domain.fight.Statistic;
import fr.emu129.domain.fight.Weapon;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.Pets;
import fr.emu129.domain.job.CharacterJobs;
import fr.emu129.domain.spell.SpellEffect;
import fr.emu129.network.transport.MessageSink;
import fr.emu129.protocol.outgoing.ActorView;
import fr.emu129.protocol.outgoing.AuctionResponse;
import fr.emu129.protocol.outgoing.ChatResponse;
import fr.emu129.protocol.outgoing.InGameResponse;
import fr.emu129.protocol.outgoing.Tip;

/** Envoie au client d'un joueur ce qui se passe autour de lui. */
final class SessionPlayerConnection implements PlayerConnection {

    /** « Votre compte en banque a été crédité de %1 kamas suite à la vente de '%3'. » */
    private static final String AUCTION_SOLD_MESSAGE_ID = "065";
    private static final String ZAAP_DISCOVERED_MESSAGE_ID = "024";
    /** « Tu as obtenu %1 × %2 » (quantité~modèle). */
    static final String ITEMS_RECEIVED = "021";
    /** « Votre arme vient de se dématérialiser entre votre mains. » */
    /** Une minute de repos entre deux incarnations. */
    static final String INCARNATION_TOO_SOON = "1166";
    static final String WEAPON_VANISHED = "160";
    /** « Tu as gagné %1 kamas ». */
    static final String KAMAS_RECEIVED = "045";
    /** « Tu as perdu %1 '%2'. » */
    static final String ITEMS_GIVEN = "022";
    /** « Nouvelle quête : %1 » */
    static final String QUEST_STARTED = "054";
    /** « Quête mise à jour : %1 » */
    static final String QUEST_UPDATED = "055";
    /** « Quête terminée : %1 » */
    static final String QUEST_FINISHED = "056";
    /** « Tu as appris le sort %1 ». */
    static final String SPELL_LEARNED = "03";
    /** Un spectateur arrive ; le combat est ouvert, ou fermé, aux spectateurs. */
    private static final String SPECTATOR_ARRIVED = "036";
    private static final String SPECTATORS_ALLOWED = "039";
    private static final String SPECTATORS_FORBIDDEN = "040";
    /** « Tu as appris le métier %1. » */
    static final String JOB_LEARNED = "02";
    /** « Vous avez déjà appris ce métier. » */
    static final String JOB_ALREADY_KNOWN = "111";
    /** « Il faut être au moins niveau %1 dans tous ses métiers pour en apprendre un autre. » */
    static final String OTHER_JOBS_TOO_LOW = "18";
    /** « La magie n'a pas parfaitement fonctionné, une des caractéristiques de l'objet a baissé en puissance. » */
    static final String FORGE_NEUTRAL_SUCCESS = "0194";
    /** « Malgré vos talents, la magie n'opère pas et vous sentez l'échec de la transformation. » */
    static final String FORGE_FAILURE = "0183";
    /** Le même échec, « ainsi que la diminution de la puissance de l'objet. » */
    static final String FORGE_FAILURE_WITH_LOSS = "0117";
    /** « Impossible d'apprendre le métier %1. » */
    static final String JOB_NOT_LEARNABLE = "16";
    /** « Tu as récupéré %1 points de vie. » */
    static final String LIFE_RESTORED = "01";
    /** « Tu as récupéré %1 points d'énergie. » */
    static final String ENERGY_RESTORED = "07";
    /** « Tu as perdu %1 points d'énergie. » */
    static final String ENERGY_LOST = "034";
    /** « Tu viens de ressusciter, mais ton énergie est encore faible… » */
    static final String RESURRECTED = "033";
    /** « Les tombes sont interdites en donjon… » */
    static final String TOMB_FORBIDDEN = "1142";
    /** « Ton énergie est dangereusement basse ! » et « Tu as désormais rejoint le monde des esprits… » */
    static final int ENERGY_LOW_MESSAGE = 11;
    static final int GHOST_MESSAGE = 15;
    /** « Tu as gagné %1 points d'expérience. » */
    static final String EXPERIENCE_GAINED = "08";
    /** « Tu as gagné %1 points de caractéristique. » */
    static final String CHARACTERISTIC_POINTS_GAINED = "015";
    /** « Tu as gagné %1 points de sort. » */
    static final String SPELL_POINTS_GAINED = "016";
    /** « Tu as oublié un sort de niveau %1 et tu as regagné %2 points de sort. » */
    static final String SPELL_LEVEL_FORGOTTEN = "0154";
    /** « Cette action n'est pas autorisée sur cette carte. » */
    static final String FORBIDDEN_ON_MAP = "113";
    static final String DIVORCED = "047";
    static final String HUNTER_SURVIVED = "0180";
    static final String ENEMY_REVIVAL_REFUSED = "186";
    static final String FRIEND_ONLINE = "0143";
    static final String FIGHTER_STILL_AWAY = "0162";
    static final String FIGHTER_GONE = "1182";
    static final String FIGHTER_BACK = "1184";
    static final String WEAPON_RELEASED = "078";
    static final String SHIELD_RELEASED = "079";
    /** Couleur des messages du serveur (combat, objets d'apparat…). */
    private static final String NOTICE_COLOR = "888888";
    /** Couleur des annonces des maîtres du jeu, celle du canal administrateur du client. */
    private static final String ANNOUNCEMENT_COLOR = "FF00FF";

    private final MessageSink sink;
    /** Canaux coupés par le joueur (cC-) : leurs messages ne lui sont pas transmis. */
    private final Set<Character> mutedChannels = ConcurrentHashMap.newKeySet();

    /** Camp du joueur dans son combat en cours : il décide des pièges qu'il voit. */
    private volatile FightTeam fightTeam;
    /** Cellules centrales des pièges affichés chez ce joueur. */
    private final Set<Integer> shownTraps = ConcurrentHashMap.newKeySet();

    /** Renvoie au client tout ce qu'il reçoit à la sélection du personnage. */
    private final Runnable reload;

    SessionPlayerConnection(MessageSink sink, Runnable reload) {
        this.sink = Objects.requireNonNull(sink, "sink");
        this.reload = Objects.requireNonNull(reload, "reload");
    }

    void subscribe(String channels, boolean enabled) {
        for (char channel : channels.toCharArray()) {
            if (enabled) {
                mutedChannels.remove(channel);
            } else {
                mutedChannels.add(channel);
            }
        }
    }

    @Override
    public void notify(GameNotification notification) {
        switch (notification) {
            case GameNotification.PlayerAppeared appeared ->
                    sink.send(new InGameResponse.ActorsAdded(List.of(InGameMapper.toActor(appeared.actor()))));
            case GameNotification.PlayerMoving moving -> sink.send(new InGameResponse.MovementStarted(
                    InGameHandler.MOVEMENT_ACTION_ID, moving.characterId().value(), moving.path().start(),
                    InGameMapper.toSegments(moving.path())));
            case GameNotification.MonsterGroupMoving moving -> sink.send(new InGameResponse.MovementStarted(
                    InGameHandler.MOVEMENT_ACTION_ID, moving.actorId(), moving.path().start(),
                    InGameMapper.toSegments(moving.path())));
            case GameNotification.InhabitantsAppeared appeared -> {
                List<ActorView> actors = new ArrayList<>();
                appeared.npcs().forEach(npc -> actors.add(InGameMapper.toNpc(npc)));
                appeared.monsterGroups().forEach(group -> actors.add(InGameMapper.toMonsterGroup(group)));
                sink.send(new InGameResponse.ActorsAdded(actors));
            }
            case GameNotification.InhabitantRemoved removed ->
                    sink.send(new InGameResponse.ActorRemoved(removed.actorId()));
            case GameNotification.PlayerDisappeared disappeared ->
                    sink.send(new InGameResponse.ActorRemoved(disappeared.characterId().value()));
            case GameNotification.EmotesChanged changed ->
                    sink.send(new InGameResponse.EmoteList(changed.emotes().mask(), 0));
            case GameNotification.EmoteLearned learned ->
                    sink.send(new InGameResponse.EmoteLearned(learned.emoteId()));
            case GameNotification.EmotePlayed emote ->
                    sink.send(new InGameResponse.EmotePlayed(emote.characterId().value(), emote.emoteId()));
            case GameNotification.SmileyShown smiley ->
                    sink.send(new InGameResponse.SmileyShown(smiley.characterId().value(), smiley.smileyId()));
            case GameNotification.InteractiveObjectUsed used -> sink.send(new InGameResponse.InteractiveObjectUsed(
                    InGameHandler.MOVEMENT_ACTION_ID, used.characterId().value(), used.cellId(),
                    used.durationMillis(), used.animation()));
            case GameNotification.InteractiveObjectChanged changed ->
                    sink.send(new InGameResponse.InteractiveObjectFrames(List.of(new InGameResponse
                            .InteractiveObjectFrames.Frame(changed.cellId(), changed.frame().frame(),
                            changed.usable()))));
            case GameNotification.PassagesChanged changed ->
                    sink.send(new InGameResponse.PassagesChanged(changed.cellIds(), changed.open()));
            case GameNotification.DirectionChanged turn ->
                    sink.send(new InGameResponse.DirectionChanged(turn.characterId().value(), turn.orientation().id()));
            case GameNotification.ItemAdded added -> sink.send(new InGameResponse.ItemAdded(
                    InGameMapper.toItem(added.item())));
            case GameNotification.ItemQuantityChanged changed -> sink.send(new InGameResponse.ItemQuantityChanged(
                    changed.itemId().value(), changed.quantity()));
            case GameNotification.ItemMoved moved -> sink.send(new InGameResponse.ItemMoved(moved.itemId().value(),
                    InGameMapper.positionOf(moved.slot())));
            case GameNotification.GroundItemsShown shown -> sink.send(InGameMapper.toGroundItems(shown.items()));
            case GameNotification.GroundItemGone gone -> sink.send(new InGameResponse.GroundItemGone(gone.cellId()));
            case GameNotification.ItemRemoved removed ->
                    sink.send(new InGameResponse.ItemRemoved(removed.itemId().value()));
            case GameNotification.ItemChanged changed ->
                    sink.send(new InGameResponse.ItemChanged(InGameMapper.toItem(changed.item())));
            case GameNotification.ItemSetChanged changed -> sink.send(InGameMapper.toItemSet(changed));
            case GameNotification.SpellBoosted boosted -> sink.send(new InGameResponse.GearSpellBoost(
                    boosted.boost().effectId(), boosted.boost().spellId(), boosted.boost().value()));
            case GameNotification.ItemsReceived received -> sink.send(new ChatResponse.InfoMessage(ITEMS_RECEIVED,
                    received.quantity() + "~" + received.templateId()));
            case GameNotification.FavoriteItemKept kept -> sink.send(new ChatResponse.InfoMessage(
                    InGameHandler.FAVORITE_ITEM_MESSAGE_ID, ""));
            case GameNotification.ItemsGiven given -> sink.send(new ChatResponse.InfoMessage(ITEMS_GIVEN,
                    given.quantity() + "~" + given.templateId()));
            case GameNotification.AchievementAdvanced advanced -> sink.send(new InGameResponse.AchievementProgress(
                    advanced.achievementId(), advanced.objectiveId(), advanced.progress()));
            case GameNotification.AchievementCompleted completed -> {
                sink.send(new InGameResponse.AchievementScore(completed.score()));
                sink.send(new InGameResponse.AchievementCompleted(completed.achievementId(),
                        completed.at().toEpochMilli()));
                if (completed.rewardAvailable()) {
                    sink.send(new InGameResponse.AchievementReward(completed.achievementId(), false));
                }
            }
            case GameNotification.AchievementRewarded rewarded ->
                    sink.send(new InGameResponse.AchievementReward(rewarded.achievementId(), true));
            case GameNotification.QuestStarted started ->
                    sink.send(new ChatResponse.InfoMessage(QUEST_STARTED, String.valueOf(started.questId())));
            case GameNotification.QuestUpdated updated ->
                    sink.send(new ChatResponse.InfoMessage(QUEST_UPDATED, String.valueOf(updated.questId())));
            case GameNotification.QuestFinished finished ->
                    sink.send(new ChatResponse.InfoMessage(QUEST_FINISHED, String.valueOf(finished.questId())));
            case GameNotification.KamasReceived received ->
                    sink.send(new ChatResponse.InfoMessage(KAMAS_RECEIVED, String.valueOf(received.amount())));
            case GameNotification.PodsChanged pods -> sink.send(new InGameResponse.Pods(pods.used(), pods.max()));
            case GameNotification.CharacteristicsChanged changed ->
                    sink.send(new InGameResponse.Characteristics(InGameMapper.toSheet(changed.sheet())));
            case GameNotification.LevelChanged changed -> sink.send(new InGameResponse.LevelChanged(changed.level()));
            case GameNotification.SpellsChanged changed ->
                    sink.send(new InGameResponse.SpellList(InGameMapper.toSpells(changed.spellbook())));
            case GameNotification.LifeRegenerationChanged changed ->
                    sink.send(new InGameResponse.LifeRegeneration(changed.intervalMillis()));
            case GameNotification.LifeRestored restored ->
                    sink.send(new ChatResponse.InfoMessage(LIFE_RESTORED, String.valueOf(restored.points())));
            case GameNotification.EnergyRestored restored ->
                    sink.send(new ChatResponse.InfoMessage(ENERGY_RESTORED, String.valueOf(restored.points())));
            case GameNotification.EnergyLost lost -> {
                sink.send(new ChatResponse.InfoMessage(ENERGY_LOST, String.valueOf(lost.points())));
                sink.send(new InGameResponse.TipShown(Tip.FIGHT_LOST));
            }
            case GameNotification.EnergyLow low ->
                    sink.send(new ChatResponse.ServerDialog(ENERGY_LOW_MESSAGE, String.valueOf(low.points())));
            case GameNotification.SpecializationChanged changed ->
                    sink.send(new InGameResponse.SpecializationChanged(changed.specializationId()));
            case GameNotification.AllegianceChanged changed -> sink.send(new ChatResponse.InfoMessage(
                    allegianceMessage(changed.event()), changed.values().stream().map(String::valueOf)
                            .collect(Collectors.joining("~"))));
            case GameNotification.TombForbidden forbidden ->
                    sink.send(new ChatResponse.InfoMessage(TOMB_FORBIDDEN, ""));
            case GameNotification.LifeStateChanged changed -> showLifeState(changed.state());
            case GameNotification.ExperienceGained gained ->
                    sink.send(new ChatResponse.InfoMessage(EXPERIENCE_GAINED, String.valueOf(gained.points())));
            case GameNotification.CharacteristicGained gained -> sink.send(new ChatResponse.InfoMessage(
                    characteristicGained(gained.characteristic()), String.valueOf(gained.points())));
            case GameNotification.CharacteristicPointsGained gained -> sink.send(new ChatResponse.InfoMessage(
                    CHARACTERISTIC_POINTS_GAINED, String.valueOf(gained.points())));
            case GameNotification.SpellPointsGained gained ->
                    sink.send(new ChatResponse.InfoMessage(SPELL_POINTS_GAINED, String.valueOf(gained.points())));
            case GameNotification.SpellLevelForgotten forgotten -> sink.send(new ChatResponse.InfoMessage(
                    SPELL_LEVEL_FORGOTTEN, forgotten.level() + "~" + forgotten.points()));
            case GameNotification.SpellForgettingOpened opened ->
                    sink.send(new InGameResponse.SpellForgettingOpened());
            case GameNotification.ForbiddenOnMap forbidden ->
                    sink.send(new ChatResponse.InfoMessage(FORBIDDEN_ON_MAP, ""));
            case GameNotification.FireworkLaunched launched -> sink.send(new InGameResponse.FireworkLaunched(
                    launched.characterId().value(), launched.cellId(), launched.gfx(), launched.size()));
            case GameNotification.JobsShown shown -> InGameMapper.toJobBook(shown.jobs()).forEach(sink::send);
            case GameNotification.JobExperienceChanged changed ->
                    sink.send(InGameMapper.toJobExperience(changed.jobs()));
            case GameNotification.JobLearned learned -> {
                sink.send(new ChatResponse.InfoMessage(JOB_LEARNED, String.valueOf(learned.jobId())));
                sink.send(new InGameResponse.TipShown(Tip.RESOURCE_GATHERING));
            }
            case GameNotification.JobLearningRefused refused -> sink.send(switch (refused.refusal()) {
                case ALREADY_KNOWN -> new ChatResponse.InfoMessage(JOB_ALREADY_KNOWN, "");
                case OTHER_JOBS_TOO_LOW -> new ChatResponse.InfoMessage(OTHER_JOBS_TOO_LOW,
                        String.valueOf(CharacterJobs.LEVEL_FOR_ANOTHER_JOB));
                case BASE_JOB_TOO_LOW -> new ChatResponse.InfoMessage(JOB_NOT_LEARNABLE,
                        String.valueOf(refused.jobId()));
            });
            case GameNotification.JobLevelReached reached ->
                    sink.send(new InGameResponse.JobLevelReached(reached.jobId(), reached.level()));
            case GameNotification.JobForgotten forgotten -> sink.send(new InGameResponse.JobRemoved(forgotten.jobId()));
            case GameNotification.CurrentJobChanged current -> sink.send(new InGameResponse.CurrentJob(current.jobId()));
            case GameNotification.HarvestedQuantityShown shown ->
                    sink.send(new InGameResponse.HarvestedQuantity(shown.characterId().value(), shown.quantity()));
            case GameNotification.SpellLearned learned -> {
                sink.send(new ChatResponse.InfoMessage(SPELL_LEARNED, String.valueOf(learned.spellId())));
                sink.send(new InGameResponse.TipShown(Tip.SPELL_LEARNED));
            }
            case GameNotification.AccessoriesChanged changed -> sink.send(new InGameResponse.AccessoriesChanged(
                    changed.characterId().value(), InGameMapper.toAccessories(changed.accessories())));
            case GameNotification.AppearanceChanged changed ->
                    sink.send(new InGameResponse.ActorRefreshed(InGameMapper.toActor(changed.actor())));
            case GameNotification.CharacterReloaded reloaded -> reload.run();
            case GameNotification.PlayerRedrawn redrawn ->
                    sink.send(new InGameResponse.ActorReplaced(InGameMapper.toActor(redrawn.actor())));
            case GameNotification.TeleportedAway away -> {
                sink.send(new InGameResponse.MapChangeStarted(away.characterId().value()));
                sink.send(new InGameResponse.MapData(away.map().id(), away.map().version(), away.map().key()));
                sink.send(new InGameResponse.FightCount(0));
            }
            case GameNotification.ZaapDiscovered discovered ->
                    sink.send(new ChatResponse.InfoMessage(ZAAP_DISCOVERED_MESSAGE_ID, ""));
            case GameNotification.Information information ->
                    sink.send(new ChatResponse.ServerNotice(information.text(), NOTICE_COLOR));
            case GameNotification.Announcement announcement ->
                    sink.send(new ChatResponse.ServerNotice(announcement.text(), ANNOUNCEMENT_COLOR));
            case GameNotification.TradeRequested requested -> sink.send(new InGameResponse.TradeRequested(
                    requested.initiator().value(), requested.target().value()));
            case GameNotification.PetReacted reacted -> sink.send(new ChatResponse.InfoMessage(
                    petMessage(reacted.reaction()), ""));
            case GameNotification.BarterOpened opened ->
                    sink.send(new InGameResponse.BarterOpened(opened.npcActorId()));
            case GameNotification.BarterReadinessChanged changed ->
                    sink.send(new InGameResponse.TradeReadinessChanged(changed.npcActorId(), changed.ready()));
            case GameNotification.WeaponVanished vanished ->
                    sink.send(new ChatResponse.InfoMessage(WEAPON_VANISHED, ""));
            case GameNotification.IncarnationTooSoon tooSoon ->
                    sink.send(new ChatResponse.InfoMessage(INCARNATION_TOO_SOON, ""));
            case GameNotification.HandsFreed freed -> sink.send(new ChatResponse.InfoMessage(
                    freed.released() == ItemSuperType.SHIELD ? SHIELD_RELEASED : WEAPON_RELEASED, ""));
            case GameNotification.KennelOpened opened ->
                    sink.send(new InGameResponse.PetTableOpened(opened.npcActorId()));
            case GameNotification.PetResurrectionOpened opened ->
                    sink.send(new InGameResponse.PetTableOpened(opened.npcActorId()));
            case GameNotification.TaxCollectorAppeared appeared -> sink.send(new InGameResponse.ActorsAdded(List.of(
                    TaxCollectorMapper.toActor(appeared.collector(), appeared.guild(), appeared.level()))));
            case GameNotification.PrismAppeared appeared ->
                    sink.send(new InGameResponse.ActorsAdded(List.of(ConquestMapper.toActor(appeared.prism()))));
            case GameNotification.PrismAggressed aggressed -> sink.send(new InGameResponse.DefendedActorAttacked(
                    aggressed.attackerId().value(), aggressed.prism().id().actorId()));
            case GameNotification.HuntTargetChanged changed -> sink.send(HuntHandler.toTarget(changed));
            case GameNotification.HuntSearchChanged changed -> sink.send(HuntHandler.toStatus(changed));
            case GameNotification.HuntTargetNotFound lost ->
                    sink.send(new ChatResponse.InfoMessage(HuntHandler.TARGET_NOT_FOUND_MESSAGE, ""));
            case GameNotification.ConquestChanged changed ->
                    ConquestMapper.toMessages(changed.event()).forEach(sink::send);
            case GameNotification.TaxCollectorAggressed aggressed -> sink.send(new InGameResponse.DefendedActorAttacked(
                    aggressed.attackerId().value(), aggressed.targetId().actorId()));
            case GameNotification.MerchantAppeared appeared ->
                    sink.send(new InGameResponse.ActorsAdded(List.of(InGameMapper.toMerchant(appeared.merchant()))));
            case GameNotification.MerchantShopChanged changed -> sink.send(InGameMapper.toShopContent(changed.shop()));
            case GameNotification.JointCraftChanged changed ->
                    JointCraftHandler.toMessages(changed.event()).forEach(sink::send);
            case GameNotification.AuctionChanged changed -> auctionChanged(changed.event());
            case GameNotification.TradeOpened opened -> sink.send(new InGameResponse.TradeOpened());
            case GameNotification.TradeItemChanged changed -> sink.send(new InGameResponse.TradeItemChanged(
                    changed.own(), InGameMapper.toItem(changed.item()), changed.quantity()));
            case GameNotification.TradeKamasChanged changed ->
                    sink.send(new InGameResponse.TradeKamasChanged(changed.own(), changed.kamas()));
            case GameNotification.TradeReadinessChanged changed -> sink.send(new InGameResponse.TradeReadinessChanged(
                    changed.characterId().value(), changed.ready()));
            case GameNotification.ExchangeClosed closed ->
                    sink.send(new InGameResponse.ExchangeClosed(closed.completed()));
            case GameNotification.CraftEnded ended -> sink.send(new InGameResponse.CraftResult(
                    InGameResponse.CraftResult.Outcome.valueOf(ended.result().name()), ended.templateId()));
            case GameNotification.ForgemagicApplied applied -> forgemagicMessage(applied)
                    .ifPresent(message -> sink.send(new ChatResponse.InfoMessage(message, "")));
            case GameNotification.CraftLoopProgressed progressed ->
                    sink.send(new InGameResponse.CraftLoopProgress(progressed.done(), progressed.total()));
            case GameNotification.CraftQuantityChanged changed ->
                    sink.send(new InGameResponse.CraftQuantity(changed.quantity()));
            case GameNotification.CraftLoopStarted started ->
                    sink.send(new InGameResponse.CraftLoopStart(started.total()));
            case GameNotification.CraftLoopEnded ended -> sink.send(new InGameResponse.CraftLoopEnd(ended.end().code()));
            case GameNotification.BankItemChanged changed ->
                    sink.send(new InGameResponse.StorageItemChanged(InGameMapper.toItem(changed.item())));
            case GameNotification.BankItemRemoved removed ->
                    sink.send(new InGameResponse.StorageItemRemoved(removed.itemId().value()));
            case GameNotification.BankKamasChanged changed ->
                    sink.send(new InGameResponse.StorageKamas(changed.kamas()));
            case GameNotification.HouseChanged changed -> HouseMapper.toMessages(changed.event()).forEach(sink::send);
            case GameNotification.GuildChanged changed -> GuildMapper.toMessages(changed.event()).forEach(sink::send);
            case GameNotification.MountChanged changed -> sink.send(MountMapper.toMessage(changed.notice()));
            case GameNotification.FightJoined joined -> {
                fightTeam = joined.team();
                shownTraps.clear();
                sink.send(new InGameResponse.FightJoined(joined.placementMillis(), joined.type().code()));
                sink.send(new InGameResponse.FightPlaces(joined.places().challengers(), joined.places().defenders(),
                        joined.team().id()));
                // En combat, la vie ne remonte pas : le client arrête son compteur (relancé par ILS en sortant)
                sink.send(new InGameResponse.LifeRegenerationStopped(0));
            }
            case GameNotification.FightWatched watched -> {
                // D'aucun camp : il ne voit les pièges d'aucune équipe.
                fightTeam = null;
                shownTraps.clear();
                sink.send(new InGameResponse.FightWatched(watched.type().code()));
                sink.send(new InGameResponse.LifeRegenerationStopped(0));
            }
            case GameNotification.DocumentOpened opened -> sink.send(new InGameResponse.DocumentOpened(
                    opened.document().id(), opened.document().version()));
            case GameNotification.SpectatorArrived arrived ->
                    sink.send(new ChatResponse.InfoMessage(SPECTATOR_ARRIVED, arrived.name()));
            case GameNotification.SpectatorsAllowed spectators -> sink.send(new ChatResponse.InfoMessage(
                    spectators.allowed() ? SPECTATORS_ALLOWED : SPECTATORS_FORBIDDEN, ""));
            case GameNotification.FlagClosedToSpectators flag ->
                    sink.send(new InGameResponse.SpectatorsBlocked(flag.leaderId(), flag.closed()));
            case GameNotification.TeamOptionChanged changed -> sink.send(new ChatResponse.InfoMessage(
                    InGameMapper.toMessage(changed), ""));
            case GameNotification.FlagOptionChanged flag -> sink.send(new InGameResponse.FlagOption(flag.leaderId(),
                    InGameResponse.FlagOption.Option.valueOf(flag.option().name()), flag.enabled()));
            case GameNotification.CellPointed pointed ->
                    sink.send(new InGameResponse.ChallengeTargetShown(pointed.fighterId(), pointed.cellId()));
            case GameNotification.FightCountChanged count -> sink.send(new InGameResponse.FightCount(count.fights()));
            case GameNotification.FightersShown shown -> sink.send(new InGameResponse.ActorsAdded(
                    shown.fighters().stream().filter(Fighter::alive).map(InGameMapper::toFighter).toList()));
            case GameNotification.FighterPlaced placed -> sink.send(new InGameResponse.FightersPlaced(List.of(
                    new InGameResponse.FightersPlaced.FighterCell(placed.fighterId(), placed.cellId()))));
            case GameNotification.FighterReadinessChanged ready ->
                    sink.send(new InGameResponse.FighterReady(ready.fighterId(), ready.ready()));
            case GameNotification.FightStarted started -> {
                sink.send(new InGameResponse.FightersPlaced(InGameMapper.toFighterCells(started.fighters())));
                sink.send(new InGameResponse.FightStarted());
                sink.send(new InGameResponse.TurnOrder(started.order()));
                sink.send(InGameMapper.toFightersState(started.fighters()));
                // Les joueurs montés gardent leur dragodinde : état « Chevauchant »
                started.fighters().stream().filter(Fighter::alive)
                        .filter(fighter -> fighter.combatant() instanceof Combatant.Player player
                                && player.riding())
                        .forEach(fighter -> sink.send(new InGameResponse.StateChanged(fighter.id(), fighter.id(),
                                Fight.RIDING_STATE, true)));
            }
            case GameNotification.TurnStarted started ->
                    sink.send(new InGameResponse.TurnStarted(started.fighterId(), started.turnMillis(),
                            started.round()));
            case GameNotification.LastingEffectsTriggered triggered ->
                    triggered.events().forEach(event -> showEvent(triggered.fighterId(), event));
            case GameNotification.TrapTriggered triggered -> {
                Mark mark = triggered.trap().mark();
                sink.send(new InGameResponse.TrapTriggered(triggered.trap().fighterId(), mark.spell().spellId(),
                        mark.cellId(), mark.spell().grade(), mark.casterId()));
                showMark(mark, false);
                triggered.trap().events().forEach(event -> showEvent(mark.casterId(), event));
            }
            case GameNotification.MarksRemoved removed -> removed.marks().forEach(mark -> showMark(mark, false));
            case GameNotification.MarksShown shown -> shown.marks().forEach(mark -> showMark(mark, true));
            case GameNotification.BuffsEnded ended -> ended.buffs().forEach(this::endBuff);
            case GameNotification.BuffsShown shown -> shown.buffs().forEach((fighterId, buffs) ->
                    buffs.forEach(buff -> showBuff(fighterId, buff, false)));
            case GameNotification.TurnEnded ended -> {
                sink.send(new InGameResponse.TurnEnded(ended.fighterId()));
                sink.send(InGameMapper.toFightersState(ended.fighters()));
                sink.send(new InGameResponse.TurnReady(ended.fighterId()));
            }
            case GameNotification.FighterMoving moving -> {
                sink.send(new InGameResponse.FightActionStarted(moving.fighterId()));
                sink.send(new InGameResponse.MovementStarted(InGameHandler.MOVEMENT_ACTION_ID, moving.fighterId(),
                        moving.path().start(), InGameMapper.toSegments(moving.path())));
            }
            case GameNotification.FighterMoved moved -> {
                sink.send(new InGameResponse.MovementPointsUsed(moved.fighterId(), moved.movementPointsUsed()));
                sink.send(new InGameResponse.FightActionFinished(moved.fighterId()));
            }
            case GameNotification.SpellCast spell -> showSpell(spell);
            case GameNotification.FighterTackled tackled -> {
                sink.send(new InGameResponse.FightActionStarted(tackled.fighterId()));
                sink.send(new InGameResponse.FighterTackled(tackled.fighterId()));
                if (tackled.movementPointsLost() > 0) {
                    sink.send(new InGameResponse.MovementPointsUsed(tackled.fighterId(), tackled.movementPointsLost()));
                }
                sink.send(new InGameResponse.FightActionFinished(tackled.fighterId()));
            }
            case GameNotification.FightEnded ended -> sink.send(InGameMapper.toFightEnd(ended));
            case GameNotification.ChallengeShown shown -> sink.send(new InGameResponse.FightChallengeShown(
                    shown.challenge().type().id(), shown.challenge().target(), shown.challenge().bonus(),
                    shown.challenge().bonus()));
            case GameNotification.TrialShown trial -> sink.send(new InGameResponse.FightTrialShown(
                    trial.challengeId(), trial.target(), trial.achievementId()));
            case GameNotification.ChallengeTargetShown target ->
                    sink.send(new InGameResponse.ChallengeTargetShown(target.fighterId(), target.cellId()));
            case GameNotification.ChallengeResolved resolved ->
                    sink.send(new InGameResponse.FightChallengeResolved(resolved.challengeId(), resolved.succeeded()));
            case GameNotification.FightLeft left -> sink.send(new InGameResponse.FightLeft());
            case GameNotification.FightFlagShown shown -> {
                sink.send(new InGameResponse.FightFlagShown(shown.fightId(), shown.type().code(), shown.flags().stream()
                        .map(flag -> new InGameResponse.FightFlagShown.Flag(flag.leaderId(), flag.cellId(),
                                InGameMapper.toSide(flag),
                                flag.alignment().map(alignment -> OptionalInt.of(alignment.id()))
                                        .orElse(OptionalInt.empty())))
                        .toList()));
                shown.flags().forEach(flag -> sink.send(new InGameResponse.FightTeamChanged(flag.leaderId(),
                        flag.members().stream().map(InGameMapper::toTeamMember).toList(), List.of())));
            }
            case GameNotification.FightFlagRemoved removed -> sink.send(new InGameResponse.FightFlagRemoved(
                    removed.fightId()));
            case GameNotification.FightTeamChanged changed -> sink.send(new InGameResponse.FightTeamChanged(
                    changed.leaderId(), changed.added().stream().map(InGameMapper::toTeamMember).toList(),
                    changed.removed()));
            case GameNotification.FighterFled fled -> {
                sink.send(new InGameResponse.FighterDied(fled.fighterId(), fled.fighterId()));
                sink.send(new ChatResponse.ServerNotice(fled.name() + " a abandonné le combat.", NOTICE_COLOR));
            }
            case GameNotification.PartyInvited invited ->
                    sink.send(new InGameResponse.PartyInvited(invited.inviterName(), invited.invitedName()));
            case GameNotification.PartyInvitationClosed closed -> sink.send(new InGameResponse.PartyInvitationClosed());
            case GameNotification.PartyJoined joined -> {
                sink.send(new InGameResponse.PartyCreated(joined.leaderName()));
                sink.send(new InGameResponse.PartyLeader(joined.leaderId()));
                sink.send(new InGameResponse.PartyMembersAdded(
                        joined.members().stream().map(InGameMapper::toPartyMember).toList()));
            }
            case GameNotification.PartyMemberJoined joined -> sink.send(new InGameResponse.PartyMembersAdded(
                    List.of(InGameMapper.toPartyMember(joined.member()))));
            case GameNotification.PartyMemberChanged changed -> sink.send(new InGameResponse.PartyMemberChanged(
                    InGameMapper.toPartyMember(changed.member())));
            case GameNotification.PartyMemberFollowed member -> {
                sink.send(new InGameResponse.PartyMemberFollowed(member.memberId()));
                sink.send(new InGameResponse.CompassPointed(member.position().map(InGameMapper::toPoint)));
            }
            case GameNotification.FollowedMemberMoved moved -> sink.send(new InGameResponse.CompassPointed(
                    Optional.of(InGameMapper.toPoint(moved.position()))));
            case GameNotification.CompassCleared cleared -> sink.send(new InGameResponse.CompassPointed(
                    Optional.empty()));
            case GameNotification.MarriageAsked asked -> sink.send(new InGameResponse.MarriageAsked(asked.askedId(),
                    asked.otherId(), asked.priestActorId()));
            case GameNotification.MarriageConcluded concluded -> sink.send(new InGameResponse.MarriageConcluded(
                    concluded.firstId(), concluded.secondId(), concluded.priestActorId(), concluded.married()));
            case GameNotification.Divorced divorced ->
                    sink.send(new ChatResponse.InfoMessage(DIVORCED, divorced.formerSpouse()));
            case GameNotification.CompassPointed compass -> sink.send(new InGameResponse.CompassPointed(
                    Optional.of(InGameMapper.toPoint(compass.position()))));
            case GameNotification.PartyLocated located -> sink.send(new InGameResponse.PartyLocated(
                    located.members().stream().map(member -> new InGameResponse.MemberLocation(member.id(),
                            member.name(), member.mapId(), InGameMapper.toPoint(member.position()))).toList()));
            case GameNotification.PartyMemberLeft left -> sink.send(new InGameResponse.PartyMemberRemoved(left.memberId()));
            case GameNotification.PartyLeaderChanged leader -> sink.send(new InGameResponse.PartyLeader(leader.leaderId()));
            case GameNotification.PartyLeft left -> sink.send(new InGameResponse.PartyLeft(left.kickerId()));
            case GameNotification.ChallengeProposed proposed ->
                    sink.send(new InGameResponse.ChallengeProposed(proposed.challengerId(), proposed.targetId()));
            case GameNotification.ChallengeAnswered answered -> sink.send(new InGameResponse.ChallengeAnswered(
                    answered.challengerId(), answered.targetId(), answered.accepted()));
            case GameNotification.PlayerAggressed aggressed ->
                    sink.send(new InGameResponse.PlayerAggressed(aggressed.attackerId(), aggressed.targetId()));
            case GameNotification.HunterSurvived survived ->
                    sink.send(new ChatResponse.InfoMessage(HUNTER_SURVIVED, survived.hunterName()));
            case GameNotification.EnemyRevivalRefused refused ->
                    sink.send(new ChatResponse.InfoMessage(ENEMY_REVIVAL_REFUSED, ""));
            case GameNotification.FighterDisconnected gone -> sink.send(new ChatResponse.InfoMessage(FIGHTER_GONE,
                    gone.name() + '~' + gone.turnsToComeBack()));
            case GameNotification.FighterStillAway away -> sink.send(new ChatResponse.InfoMessage(FIGHTER_STILL_AWAY,
                    away.name() + '~' + away.turnsToComeBack()));
            case GameNotification.FighterBack back ->
                    sink.send(new ChatResponse.InfoMessage(FIGHTER_BACK, back.name()));
            // Le nom du personnage ouvre le menu d'un joueur, comme dans le tchat.
            case GameNotification.FriendArrived friend -> sink.send(new ChatResponse.InfoMessage(FRIEND_ONLINE,
                    friend.accountNickname() + " (<b><a href='asfunction:onHref,ShowPlayerPopupMenu,"
                            + friend.characterName() + "'>" + friend.characterName() + "</a></b>)"));
            case GameNotification.FighterAbandoned abandoned -> {
                sink.send(new InGameResponse.FighterDied(abandoned.fighterId(), abandoned.fighterId()));
                sink.send(new ChatResponse.ServerNotice(abandoned.name() + " n'est pas revenu à temps.",
                        NOTICE_COLOR));
            }
            case GameNotification.DiceRolled rolled -> {
                if (!mutedChannels.contains(InGameMapper.subscriptionSymbol(rolled.channel()))) {
                    sink.send(new ChatResponse.DiceRolled(rolled.roller().id().value(),
                            rolled.roller().name().value(), rolled.dice().count(), rolled.dice().faces(),
                            rolled.total(), rolled.channel() == ChatChannel.GUILD ? "GUILD" : ""));
                }
            }
            case GameNotification.ChatMessageReceived message -> {
                if (!mutedChannels.contains(InGameMapper.subscriptionSymbol(message.channel()))) {
                    sink.send(new ChatResponse.ChatMessage(InGameMapper.outgoingSymbol(message.channel()),
                            message.speaker().id().value(), message.speaker().name().value(),
                            message.text().value(), message.attachments()));
                }
            }
        }
    }

    /** Le sort part (ou échoue), ses effets s'affichent un à un, puis les PA dépensés. */
    private void showSpell(GameNotification.SpellCast spell) {
        long caster = spell.casterId();
        sink.send(new InGameResponse.FightActionStarted(caster));
        if (spell.spellId() == Weapon.SPELL_ID) {
            showCloseCombat(spell);
            return;
        }
        if (spell.kind() == SpellCasting.Kind.CRITICAL_FAILURE) {
            sink.send(new InGameResponse.CriticalFailure(caster, spell.spellId()));
        } else {
            if (spell.kind() == SpellCasting.Kind.CRITICAL_HIT) {
                sink.send(new InGameResponse.CriticalHit(caster, spell.spellId()));
            }
            sink.send(new InGameResponse.SpellCastShown(caster, spell.spellId(), spell.cellId(),
                    spell.animation().spriteId(), spell.spellLevel(), spell.animation().spriteInfos()));
        }
        spell.events().forEach(event -> showEvent(caster, event));
        sink.send(new InGameResponse.ActionPointsUsed(caster, spell.actionPoints()));
        sink.send(new InGameResponse.SpellActionFinished(caster));
    }

    /** Un coup d'arme (ou à mains nues) : ses propres paquets 303, 304 et 305, puis ses effets comme un sort. */
    private void showCloseCombat(GameNotification.SpellCast attack) {
        long caster = attack.casterId();
        if (attack.kind() == SpellCasting.Kind.CRITICAL_FAILURE) {
            sink.send(new InGameResponse.CloseCombatCriticalFailure(caster));
        } else {
            if (attack.kind() == SpellCasting.Kind.CRITICAL_HIT) {
                sink.send(new InGameResponse.CloseCombatCriticalHit(caster));
            }
            sink.send(new InGameResponse.CloseCombatShown(caster, attack.cellId()));
        }
        attack.events().forEach(event -> showEvent(caster, event));
        sink.send(new InGameResponse.ActionPointsUsed(caster, attack.actionPoints()));
        sink.send(new InGameResponse.SpellActionFinished(caster));
    }

    /** Un effet de sort, vu depuis celui qui en est la source. */
    private void showEvent(long source, SpellCasting.Event event) {
        switch (event) {
            case SpellCasting.Event.LifeChanged life ->
                    sink.send(new InGameResponse.LifeChanged(source, life.fighterId(), life.delta(),
                            life.element().map(InGameMapper::toElement)));
            case SpellCasting.Event.Died died -> sink.send(new InGameResponse.FighterDied(source, died.fighterId()));
            case SpellCasting.Event.BuffAdded added -> showBuff(added.fighterId(), added.buff(), true);
            case SpellCasting.Event.PointsDodged dodged -> sink.send(new InGameResponse.PointsDodged(
                    dodged.actionPoints(), source, dodged.fighterId(), dodged.amount()));
            case SpellCasting.Event.DamageReduced reduced ->
                    sink.send(new InGameResponse.DamageReduced(reduced.fighterId(), reduced.amount()));
            case SpellCasting.Event.StateRemoved removed ->
                    sink.send(new InGameResponse.StateChanged(source, removed.fighterId(), removed.stateId(), false));
            case SpellCasting.Event.BuffsRemoved removed ->
                    sink.send(new InGameResponse.BuffsRemoved(source, removed.fighterId()));
            case SpellCasting.Event.TurnSkipped skipped ->
                    sink.send(new InGameResponse.TurnSkipped(source, skipped.fighterId()));
            case SpellCasting.Event.Slid slid ->
                    sink.send(new InGameResponse.FighterSlid(source, slid.fighterId(), slid.cellId()));
            case SpellCasting.Event.Teleported teleported ->
                    sink.send(new InGameResponse.FighterTeleported(source, teleported.fighterId(), teleported.cellId()));
            case SpellCasting.Event.Summoned summoned -> {
                sink.send(new InGameResponse.FighterSummoned(summoned.summonerId(),
                        InGameMapper.toFighter(summoned.summon())));
                sink.send(new InGameResponse.TurnOrder(summoned.order()));
            }
            case SpellCasting.Event.Revived revived -> {
                // comme une invocation : le client remet le combattant sur la carte, puis l'ordre de jeu
                sink.send(new InGameResponse.FighterSummoned(revived.casterId(),
                        InGameMapper.toFighter(revived.fighter())));
                sink.send(new InGameResponse.TurnOrder(revived.order()));
            }
            case SpellCasting.Event.KamasStolen stolen -> {
                // les kamas passent d'un inventaire à l'autre : le joueur reçoit sa fiche à jour
            }
            case SpellCasting.Event.MarkPlaced placed -> showMark(placed.mark(), true);
            case SpellCasting.Event.MarkRevealed revealed -> {
                if (revealed.mark().team() != fightTeam) {
                    revealMark(revealed.mark());
                }
            }
            case SpellCasting.Event.Revealed revealed ->
                    sink.send(new InGameResponse.Invisibility(source, revealed.fighterId(), 0));
            case SpellCasting.Event.Carried carried ->
                    sink.send(new InGameResponse.FighterCarried(carried.carrierId(), carried.carriedId()));
            case SpellCasting.Event.Thrown thrown ->
                    sink.send(new InGameResponse.FighterThrown(thrown.carrierId(), thrown.cellId()));
        }
    }

    /**
     * Le changement se voit tout de suite (texte au-dessus de la cible), puis l'effet rejoint sa liste.
     *
     * @param added l'effet vient d'être posé ; sinon il est remontré à un joueur qui revient en combat, dont la
     *              vue des combattants compte déjà ses bonus et malus
     */
    private void showBuff(long targetId, Buff buff, boolean added) {
        SpellEffect source = buff.source();
        String param1 = parameter(source.param1());
        String param2 = parameter(source.param2());
        String param3 = parameter(source.param3());
        switch (buff.effect()) {
            case Buff.Effect.Modifier modifier -> {
                if (added) {
                    sink.send(new InGameResponse.StatChanged(buff.effectId(), buff.casterId(), targetId,
                            modifier.amount(), buff.remainingTurns()));
                }
                param1 = String.valueOf(Math.abs(modifier.amount()));
                param2 = "";
            }
            case Buff.Effect.State state -> {
                sink.send(new InGameResponse.StateChanged(buff.casterId(), targetId, state.stateId(), true));
                param3 = String.valueOf(state.stateId());
            }
            case Buff.Effect.Armor armor -> param1 = String.valueOf(armor.shown());
            case Buff.Effect.Reflect reflect -> param1 = String.valueOf(reflect.amount());
            case Buff.Effect.Poison poison -> {
                // le jet se fait à chaque tour : les paramètres du sort suffisent
            }
            case Buff.Effect.CasterLifePoison poison -> {
                // le pourcentage est dans les paramètres du sort
            }
            case Buff.Effect.Invisible invisible -> sink.send(new InGameResponse.Invisibility(buff.casterId(),
                    targetId, buff.remainingTurns()));
            case Buff.Effect.DamageMultiplier multiplier -> param1 = String.valueOf(multiplier.factor());
            case Buff.Effect.Taming taming -> param1 = String.valueOf(taming.percent());
            case Buff.Effect.SoulCapture capture -> param1 = String.valueOf(capture.percent());
            case Buff.Effect.Erosion erosion -> param1 = String.valueOf(erosion.percent());
            case Buff.Effect.SpellBoost boost -> param1 = String.valueOf(boost.spellId());
            case Buff.Effect.Dodge dodge -> param1 = String.valueOf(dodge.percent());
            case Buff.Effect.SpellReflection reflection -> param2 = String.valueOf(reflection.maxGrade());
            case Buff.Effect.Sacrifice sacrifice -> {
                // rien à préciser
            }
            case Buff.Effect.WeaponMastery mastery -> {
                // type d'arme et pourcentage : les paramètres du sort, que le client affiche tels quels
            }
            case Buff.Effect.Appearance appearance -> {
                sink.send(new InGameResponse.AppearanceChanged(buff.casterId(), targetId, appearance.defaultGfxId(),
                        appearance.gfxId(), buff.remainingTurns()));
                param3 = String.valueOf(appearance.gfxId());
            }
            case Buff.Effect.ActionPointPoison poison -> {
                param1 = String.valueOf(poison.actionPoints());
                param2 = String.valueOf(poison.life());
            }
            case Buff.Effect.Gamble gamble -> {
                param1 = String.valueOf(gamble.damageFactor());
                param2 = String.valueOf(gamble.healFactor());
                param3 = String.valueOf(gamble.percent());
            }
            case Buff.Effect.FixedRolls rolls -> {
                // rien à préciser
            }
            case Buff.Effect.HealOnAttack heal -> param3 = String.valueOf(heal.percent());
            case Buff.Effect.TriggeredSpell triggered -> {
                param1 = String.valueOf(triggered.spellId());
                param2 = String.valueOf(triggered.grade());
            }
            case Buff.Effect.Punishment punishment -> {
                param1 = String.valueOf(punishment.statEffectId());
                param2 = String.valueOf(punishment.max());
                param3 = String.valueOf(punishment.turns());
            }
        }
        sink.send(new InGameResponse.BuffShown(buff.effectId(), targetId, param1, param2, param3,
                buff.remainingTurns(), buff.spellId()));
    }

    /**
     * Un effet parti : le client compte lui-même les tours de sa liste, mais il faut lui dire de retirer états,
     * invisibilité et apparence ; et, quand le lanceur est tombé avant la fin, de rendre les PA et PM.
     */
    private void endBuff(Fight.EndedBuff ended) {
        long fighterId = ended.fighterId();
        Buff buff = ended.buff();
        switch (buff.effect()) {
            case Buff.Effect.State state ->
                    sink.send(new InGameResponse.StateChanged(fighterId, fighterId, state.stateId(), false));
            case Buff.Effect.Invisible invisible ->
                    sink.send(new InGameResponse.Invisibility(buff.casterId(), fighterId, 0));
            case Buff.Effect.Appearance appearance -> sink.send(new InGameResponse.AppearanceChanged(fighterId,
                    fighterId, appearance.defaultGfxId(), appearance.defaultGfxId(), 0));
            case Buff.Effect.Modifier modifier when ended.casterFell() && modifier.amount() != 0
                    && (modifier.statistic() == Statistic.ACTION_POINTS
                    || modifier.statistic() == Statistic.MOVEMENT_POINTS) -> {
                boolean actionPoints = modifier.statistic() == Statistic.ACTION_POINTS;
                int effectId = modifier.amount() > 0 ? (actionPoints ? 101 : 127) : (actionPoints ? 111 : 128);
                sink.send(new InGameResponse.PointsChanged(effectId, fighterId, fighterId, -modifier.amount()));
            }
            default -> {
                // le client retire l'effet de sa liste tout seul
            }
        }
    }

    /**
     * Un glyphe se montre à tous. Un piège ne se montre qu'au camp de son poseur, et à ceux d'en face qui l'ont
     * découvert (Repérage, Perception) ; il ne disparaît que de l'écran de ceux qui le voyaient.
     */
    private void showMark(Mark mark, boolean added) {
        if (!mark.trap()) {
            sink.send(new InGameResponse.ZoneMarked(added, mark.cellId(), mark.size(), mark.color()));
        } else if (added && mark.team() == fightTeam) {
            revealMark(mark);
        } else if (!added && shownTraps.remove(mark.cellId())) {
            sink.send(new InGameResponse.ZoneMarked(false, mark.cellId(), mark.size(), mark.color()));
        }
    }

    private void revealMark(Mark mark) {
        if (shownTraps.add(mark.cellId())) {
            sink.send(new InGameResponse.ZoneMarked(true, mark.cellId(), mark.size(), mark.color()));
        }
    }

    /** Le message d'une rune passée ; aucun pour une réussite critique. */
    static Optional<String> forgemagicMessage(GameNotification.ForgemagicApplied applied) {
        return switch (applied.outcome()) {
            case CRITICAL_SUCCESS -> Optional.empty();
            case NEUTRAL_SUCCESS -> Optional.of(FORGE_NEUTRAL_SUCCESS);
            case FAILURE -> Optional.of(applied.lostPower() ? FORGE_FAILURE_WITH_LOSS : FORGE_FAILURE);
        };
    }

    private static String parameter(int value) {
        return value == 0 ? "" : String.valueOf(value);
    }

    /** « Tu as gagné %1 points de sagesse » (09) à « … d'intelligence » (014). */
    static String characteristicGained(Characteristic characteristic) {
        return switch (characteristic) {
            case WISDOM -> "09";
            case STRENGTH -> "010";
            case CHANCE -> "011";
            case AGILITY -> "012";
            case VITALITY -> "013";
            case INTELLIGENCE -> "014";
        };
    }

    /** Messages du client sur les familiers : INFOS_25 à 32 (0xx), ERROR_50 à 54 (1xx). */
    private static String petMessage(Pets.Reaction reaction) {
        return switch (reaction) {
            case HAPPY -> "025";
            case NOT_HUNGRY -> "026";
            case INDIGESTION -> "027";
            case RECOVERED -> "028";
            case SLIMMED -> "030";
            case STUFFED_WHILE_LEAN -> "031";
            case ENJOYED -> "032";
            case FORGOTTEN -> "150";
            case FORGOTTEN_WHILE_FAT -> "151";
            case FORGOTTEN_WHILE_LEAN -> "152";
            case DIED -> "154";
        };
    }

    private void auctionChanged(AuctionEvent event) {
        sink.send(switch (event) {
            case AuctionEvent.TemplateAppeared appeared ->
                    new AuctionResponse.TemplateChanged(true, appeared.templateId());
            case AuctionEvent.TemplateDisappeared disappeared ->
                    new AuctionResponse.TemplateChanged(false, disappeared.templateId());
            case AuctionEvent.LineChanged changed -> new AuctionResponse.LineChanged(changed.line().template().id(),
                    InGameMapper.toLineView(changed.line()));
            case AuctionEvent.LineRemoved removed -> new AuctionResponse.LineRemoved(removed.lineId());
            case AuctionEvent.ListingRemoved removed -> new AuctionResponse.ListingRemoved(removed.listingId());
            case AuctionEvent.ListingEnded ended -> switch (ended.notice().kind()) {
                case SOLD -> new ChatResponse.InfoMessage(AUCTION_SOLD_MESSAGE_ID,
                        AuctionHandler.saleParameters(ended.notice()));
                case EXPIRED -> new ChatResponse.InfoMessage(AuctionHandler.EXPIRED_MESSAGE_ID, "");
            };
        });
    }

    private void showLifeState(LifeState state) {
        sink.send(AfterlifeMapper.toRestrictions(state));
        sink.send(switch (state) {
            case ALIVE -> new ChatResponse.InfoMessage(RESURRECTED, "");
            case TOMB -> new ChatResponse.ServerDialog(AfterlifeHandler.DEAD_MESSAGE, "");
            case GHOST -> new ChatResponse.ServerDialog(GHOST_MESSAGE, "");
        });
        if (state != LifeState.ALIVE) {
            sink.send(new InGameResponse.TipShown(state == LifeState.TOMB ? Tip.TOMB : Tip.GHOST));
        }
    }

    /** Messages du client sur l'honneur, le déshonneur et le niveau d'alignement. */
    private static String allegianceMessage(GameNotification.AllegianceChanged.Event event) {
        return switch (event) {
            case HONOUR_WON -> "080";
            case HONOUR_LOST -> "081";
            case HONOUR_GIVEN_UP -> "076";
            case GRADE_UP -> "082";
            case GRADE_DOWN -> "083";
            case DISGRACE_WON -> "084";
            case DISGRACE_REDEEMED -> "085";
            case LEVEL_RAISED -> "043";
        };
    }
}
