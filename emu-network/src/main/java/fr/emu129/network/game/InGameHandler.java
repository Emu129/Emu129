package fr.emu129.network.game;

import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.OptionalInt;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import fr.emu129.application.port.in.character.SelectedCharacter;
import fr.emu129.application.port.in.game.EnterGameResult;
import fr.emu129.application.port.in.game.GameEntry;
import fr.emu129.application.port.in.world.UseInteractiveObjectUseCase;
import fr.emu129.application.port.out.ItemNotification;
import fr.emu129.domain.account.Account;
import fr.emu129.domain.alignment.Sanction;
import fr.emu129.domain.character.Characteristics;
import fr.emu129.domain.item.GroundItem;
import fr.emu129.network.transport.MessageSink;
import fr.emu129.protocol.incoming.GameRequest;
import fr.emu129.protocol.outgoing.ActorView;
import fr.emu129.protocol.outgoing.CharacterResponse;
import fr.emu129.protocol.outgoing.ChatResponse;
import fr.emu129.protocol.outgoing.FightFlagResponse;
import fr.emu129.protocol.outgoing.GameResponse;
import fr.emu129.protocol.outgoing.JobResponse;
import fr.emu129.protocol.outgoing.MapResponse;
import fr.emu129.protocol.outgoing.QuestResponse;
import fr.emu129.protocol.outgoing.SocialResponse;

/**
 * Le personnage choisi, de l'accueil jusqu'à la déconnexion. Séquence du client 1.29.1 :
 * ASK puis accueil ; GC crée le contexte (fiche, carte) ; GI demande le contenu de la carte chargée.
 */
final class InGameHandler {

    private static final Logger LOGGER = LoggerFactory.getLogger(InGameHandler.class);

    /** Canaux actifs par défaut, comme sur les serveurs officiels de l'époque. */
    static final String DEFAULT_CHANNELS = "*#%!pi$:?^e";
    static final String GAME_MASTER_CHANNELS = "@¤";
    static final String VIP_CHANNEL = "&";
    static final String RESTED_MESSAGE_ID = "092";
    static final int LIFE_REGENERATION_MILLIS = 2000;
    static final String WELCOME_MESSAGE_ID = "189";
    static final String PREVIOUS_CONNECTION_MESSAGE_ID = "0152";
    static final String CURRENT_ADDRESS_MESSAGE_ID = "0153";
    /** Année, mois, jour, heure et minutes : le client place chacun dans sa phrase. */
    private static final DateTimeFormatter CONNECTION_DATE = DateTimeFormatter.ofPattern("yyyy~MM~dd~HH~mm");
    /** Une seule action à la fois hors combat : son numéro est toujours 0, comme sur le serveur officiel. */
    static final int MOVEMENT_ACTION_ID = 0;
    private static final int ROLE_PLAY_CONTEXT = 1;
    private static final String ERROR_COLOR = "ff0000";

    private final MessageSink sink;
    private final GameSettings settings;
    private final GameUseCases useCases;
    private final Account account;
    private final SelectedCharacter selected;
    private final ActivePlayer player;
    private final MountHandler mounts;
    private final EquipmentSetHandler equipmentSets;
    private final ItemShortcutHandler itemShortcuts;
    private final AuctionHandler auctions;
    private final MerchantHandler merchants;
    private final AfterlifeHandler afterlife;
    private final JointCraftHandler jointCrafts;
    private final AllegianceHandler allegiance;
    private final AchievementHandler achievements;
    private final GuildHandler guilds;
    private final TaxCollectorHandler taxCollectors;
    private final SpouseHandler spouses;
    private final ConquestHandler conquest;
    private final AvailabilityHandler availability;
    private final HouseHandler houses;
    private final MovementHandler movements;
    private final DialogHandler dialogs;
    /** Une fonctionnalité chacun : la première qui reconnaît une demande y répond. */
    private final List<RequestHandler> features;
    /** Le personnage n'a pas encore chargé sa première carte depuis la connexion. */
    private boolean arriving = true;
    private SessionPlayerConnection connection;

    InGameHandler(MessageSink sink, GameSettings settings, GameUseCases useCases, Account account,
                  SelectedCharacter selected) {
        this.sink = Objects.requireNonNull(sink, "sink");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.useCases = Objects.requireNonNull(useCases, "useCases");
        this.account = Objects.requireNonNull(account, "account");
        this.selected = Objects.requireNonNull(selected, "selected");
        this.player = new ActivePlayer(sink, useCases.fight(), selected.character());
        this.mounts = new MountHandler(sink, useCases.mounts(), useCases.mountBags(), useCases.guildParks(),
                player.id());
        this.equipmentSets = new EquipmentSetHandler(sink, useCases.equipmentSets(), player.id());
        this.itemShortcuts = new ItemShortcutHandler(sink, useCases.itemShortcuts(), player.id());
        this.auctions = new AuctionHandler(sink, useCases.auctions(), player.id(), settings.clock());
        this.merchants = new MerchantHandler(sink, useCases.merchants(), player.id());
        this.afterlife = new AfterlifeHandler(sink, useCases.afterlife(), player.id());
        this.jointCrafts = new JointCraftHandler(sink, useCases.jointCrafts(), useCases.jointForges(), player.id());
        this.allegiance = new AllegianceHandler(sink, useCases.showWings(), player.id());
        this.achievements = new AchievementHandler(sink, useCases.achievements(), player.id());
        this.taxCollectors = new TaxCollectorHandler(sink, useCases.taxCollectors(), player.id());
        this.spouses = new SpouseHandler(sink, useCases.marriages(), player.id());
        this.conquest = new ConquestHandler(sink, useCases.conquest(), player.id(), player::changeMap);
        this.houses = new HouseHandler(sink, useCases.houses(), useCases.guildHouses(), player.character());
        this.guilds = new GuildHandler(sink, useCases.guilds(), taxCollectors, useCases.guildParks(),
                useCases.guildHouses(), player.id());
        this.availability = new AvailabilityHandler(sink, useCases.availability(), player.id());
        ExchangeHandler exchanges = new ExchangeHandler(sink, useCases, player, mounts, auctions, merchants,
                taxCollectors, jointCrafts, allegiance);
        InventoryHandler inventory = new InventoryHandler(sink, useCases, player, mounts);
        InteractionHandler interactions = new InteractionHandler(sink, useCases, player, exchanges, mounts,
                allegiance);
        this.movements = new MovementHandler(sink, useCases, player, interactions, inventory, afterlife, jointCrafts);
        this.dialogs = new DialogHandler(sink, useCases, player, exchanges, taxCollectors);
        this.features = List.of(movements, interactions, dialogs, exchanges, inventory,
                new FightHandler(sink, useCases, player,
                        new FightWatchingHandler(useCases.watchFights(), player.id(), sink,
                                settings.clock().getZone())),
                new ChatHandler(sink, useCases, player, availability, allegiance),
                new PartyHandler(sink, useCases, player),
                new ContactHandler(sink, useCases, player, spouses),
                new ProgressionHandler(sink, useCases, player));
    }

    /** Juste après ASK : tout ce que le client attend avant de demander le contexte de jeu. */
    void welcome() {
        sink.send(new CharacterResponse.AllItemDrops(settings.allItemDrops()));
        mounts.welcome();
        allegiance.sendSpecialization();
        sink.send(new ChatResponse.ChannelsEnabled(
                DEFAULT_CHANNELS + (account.isGameMaster() ? GAME_MASTER_CHANNELS : "")
                        + (useCases.vipMemberships().membershipOf(account.id()).isActive() ? VIP_CHANNEL : "")));
        sendCharacterState(selected);
        sink.send(new SocialResponse.FriendConnectionAlerts(
                useCases.manageContacts().wantsFriendAlerts(account.id())));
        sink.send(new ChatResponse.InfoMessage(WELCOME_MESSAGE_ID, ""));
        showConnections();
        if (!settings.welcomeMessage().isBlank()) {
            sink.send(new ChatResponse.ServerNotice(settings.welcomeMessage(), settings.welcomeColor()));
        }
        if (selected.restedEnergy() > 0) {
            sink.send(new ChatResponse.InfoMessage(RESTED_MESSAGE_ID, String.valueOf(selected.restedEnergy())));
        }
        if (selected.restedLife() > 0) {
            sink.send(new ChatResponse.InfoMessage(CharacterNotificationTranslator.LIFE_RESTORED,
                    String.valueOf(selected.restedLife())));
        }
        sink.send(new CharacterResponse.LifeRegeneration(LIFE_REGENERATION_MILLIS));
    }

    /** La connexion précédente du compte, puis celle-ci : le joueur voit si quelqu'un d'autre est passé. */
    private void showConnections() {
        String address = MaskedAddress.of(sink.remoteAddress());
        useCases.recordConnection().recordConnection(account.id(), address).ifPresent(previous ->
                sink.send(new ChatResponse.InfoMessage(PREVIOUS_CONNECTION_MESSAGE_ID,
                        CONNECTION_DATE.format(previous.at().atZone(settings.clock().getZone()))
                                + '~' + previous.maskedAddress())));
        sink.send(new ChatResponse.InfoMessage(CURRENT_ADDRESS_MESSAGE_ID, address));
    }

    /** Ce que le client efface quand il reçoit ASK (LocalPlayer.clean) : il faut le lui renvoyer après. */
    private void sendCharacterState(SelectedCharacter state) {
        Characteristics characteristics = state.characteristics();
        sink.send(new CharacterResponse.SpellList(InGameMapper.toSpells(state.spellbook())));
        sink.send(new CharacterResponse.ExperienceLock(
                useCases.progressCharacter().isExperienceLocked(player.id())));
        itemShortcuts.sendAll();
        sink.send(new SocialResponse.EmoteList(useCases.express().emotesOf(player.id()).mask(), 0));
        sink.send(AfterlifeMapper.toRestrictions(state.character().energy().state()));
        sink.send(new CharacterResponse.Pods(state.inventory().usedPods(), characteristics.maxPods()));
        state.inventory().wornItemSets().forEach(worn ->
                sink.send(InGameMapper.toItemSet(ItemNotification.ItemSetChanged.of(worn))));
        state.inventory().spellBoosts().forEach(boost ->
                sink.send(new CharacterResponse.GearSpellBoost(boost.effectId(), boost.spellId(), boost.value())));
        if (!state.jobs().isEmpty()) {
            InGameMapper.toJobBook(state.jobs()).forEach(sink::send);
        }
        achievements.sendAll();
        guilds.welcome();
        conquest.welcome();
        houses.showEstate();
        state.currentJob().ifPresent(jobId -> sink.send(new JobResponse.CurrentJob(OptionalInt.of(jobId))));
    }

    /**
     * Recharge le personnage dans le client, comme à sa sélection : ASK (nom, niveau, objets), puis ce que le
     * client efface en le recevant. Le client recrée ensuite son contexte de jeu (GC1) et recharge la carte.
     */
    private void reload() {
        useCases.selectCharacter().selectCharacter(account.id(), player.id()).ifPresent(fresh -> {
            player.reload(fresh.character());
            sink.send(new GameResponse.CharacterSelected(
                    CharacterSummaryMapper.toSummary(fresh.character(), fresh.inventory().accessories()),
                    fresh.inventory().items().stream().map(InGameMapper::toItem).toList()));
            allegiance.sendSpecialization();
            sendCharacterState(fresh);
            LOGGER.info("{} reloaded", player.name().value());
        });
    }

    /** Les titres qu'il possède et celui qu'il porte, pour la fenêtre Titres du client Retro. */
    private void sendTitles() {
        OptionalInt worn = useCases.titles().worn(player.id())
                .map(title -> OptionalInt.of(title.id())).orElse(OptionalInt.empty());
        sink.send(new CharacterResponse.TitleList(worn, useCases.titles().owned(player.id()).stream()
                .map(title -> new CharacterResponse.TitleList.TitleEntry(title.id(), title.parameter()))
                .toList()));
    }

    /** @return false si le message ne concerne pas le jeu */
    boolean handle(GameRequest request) {
        if (player.inGame() && afterlife.refuses(request)) {
            return true;
        }
        switch (request) {
            case GameRequest.GameContextCreation creation -> createContext(creation.type());
            case GameRequest.MapInformation information -> describeMap();
            case GameRequest.AwayToggle away -> availability.toggleAway();
            case GameRequest.InvisibleToggle invisible -> availability.toggleInvisible();
            case GameRequest.WhoIsRequest who -> availability.whoIs(who.name());
            case GameRequest.ChannelSubscription subscription -> subscribe(subscription);
            case GameRequest.SoulRelease release -> {
                if (player.inGame()) {
                    afterlife.release().ifPresent(player::changeMap);
                }
            }
            case GameRequest.WingsLossQuery query -> allegiance.tellWingsLoss();
            case GameRequest.WingsToggle toggle -> allegiance.showWings(toggle.shown());
            case GameRequest.ServerTimeRequest time -> sendServerTime();
            case GameRequest.TitleList list -> sendTitles();
            case GameRequest.TitleChoice choice -> {
                if (useCases.titles().choose(player.id(), choice.titleId())) {
                    sendTitles();
                }
            }
            case GameRequest.EquipmentSetList list -> equipmentSets.sendAll();
            case GameRequest.EquipmentSetEdition edition -> equipmentSets.edit(edition);
            case GameRequest.EquipmentSetSave save -> equipmentSets.saveWorn(save.number());
            case GameRequest.EquipmentSetDeletion deletion -> equipmentSets.delete(deletion.number());
            case GameRequest.EquipmentSetEquip equip -> equipmentSets.equip(equip.number());
            case GameRequest.ItemShortcutAddition addition -> itemShortcuts.add(addition);
            case GameRequest.ItemShortcutMove move -> itemShortcuts.move(move);
            case GameRequest.ItemShortcutRemoval removal -> itemShortcuts.remove(removal.position());
            case GameRequest.AchievementRewardClaim claim -> achievements.claim(claim.achievementId());
            case GameRequest.QuestList list -> sink.send(new QuestResponse.QuestList(
                    useCases.quests().journal(player.id()).stream()
                            .map(entry -> new QuestResponse.QuestList.QuestEntry(entry.questId(), entry.finished()))
                            .toList()));
            case GameRequest.QuestSteps steps -> useCases.quests().page(player.id(), steps.questId())
                    .ifPresent(page -> sink.send(new QuestResponse.QuestStep(page.questId(), page.stepId(),
                            page.objectives().stream()
                                    .map(objective -> new QuestResponse.QuestStep.Objective(objective.id(),
                                            objective.completed()))
                                    .toList(),
                            page.previousSteps(), page.nextSteps())));
            case GameRequest.EmoteUse emote -> {
                if (!useCases.express().useEmote(player.id(), emote.emoteId())) {
                    sink.send(new SocialResponse.EmoteRefused());
                } else {
                    mounts.emote(emote.emoteId());
                }
            }
            case GameRequest.SmileyUse smiley -> useCases.express().showSmiley(player.id(), smiley.smileyId());
            case GameRequest.DirectionChange direction -> useCases.express().turn(player.id(), direction.direction());
            case GameRequest.MountRequest mount -> {
                if (player.inGame()) {
                    mounts.handle(mount);
                }
            }
            case GameRequest.MerchantStart start -> becomeMerchant();
            case GameRequest.SpouseRequest asked -> {
                if (player.inGame()) {
                    spouses.handle(asked);
                }
            }
            case GameRequest.ConquestRequest asked -> {
                if (player.inGame()) {
                    conquest.handle(asked);
                }
            }
            case GameRequest.HuntRequest asked -> {
                if (player.inGame()) {
                    HuntHandler.handle(asked, useCases.hunts(), player.id());
                }
            }
            case GameRequest.HouseRequest house -> {
                if (player.inGame()) {
                    houses.handle(house);
                }
            }
            case GameRequest.GuildTravelRequest travel -> {
                if (player.inGame()) {
                    guilds.handle(travel);
                }
            }
            case GameRequest.GuildRequest guild -> guilds.handle(guild);
            default -> {
                return features.stream().anyMatch(feature -> feature.handle(request));
            }
        }
        return true;
    }

    /** @return false si aucun module de gameplay n'attend cette demande */
    boolean handleExtension(String packet) {
        return player.inGame() && useCases.extensionPackets().receive(player.id(), packet);
    }

    /** À la déconnexion : les autres joueurs de la carte voient le personnage disparaître. */
    void leave() {
        if (player.inGame()) {
            player.leaveGame();
            attempt("fight", () -> useCases.fight().disconnect(player.id()));
            attempt("tax collector", () -> useCases.taxCollectors().leaveGame(player.id()));
            attempt("conquest", () -> useCases.conquest().leaveGame(player.id()));
            attempt("hunt", () -> useCases.hunts().leaveGame(player.id()));
            attempt("house", () -> useCases.houses().leaveGame(player.id()));
            attempt("exchange", () -> useCases.exchange().leave(player.id()));
            attempt("public workshop", () -> jointCrafts.setPublic(false));
            attempt("mount park", mounts::leavePark);
            attempt("mount park sale", () -> useCases.guildParks().leaveGame(player.id()));
            attempt("dialog", () -> useCases.talkToNpc().leaveDialog(player.id()));
            attempt("scenario", () -> useCases.talkToNpc().leaveScenario(player.id()));
            attempt("guild", () -> useCases.guilds().leaveGame(player.id()));
            attempt("party", () -> useCases.party().leave(player.id()));
            attempt("marriage", () -> useCases.marriages().leaveGame(player.id()));
            attempt("map", () -> useCases.leaveGame().leaveGame(player.id()));
        }
    }

    /** Le personnage quitte le jeu, puis son étal apparaît là où il était. */
    private void becomeMerchant() {
        if (player.inGame() && !allegiance.refuses(Sanction.MERCHANT) && merchants.start(mounts.inPark())) {
            LOGGER.info("{} becomes a merchant", player.name().value());
            leave();
            useCases.merchants().showStand(player.id());
            sink.close();
        }
    }

    /** Une étape du départ : son échec est noté, mais ne laisse pas le personnage en jeu. */
    private void attempt(String step, Runnable action) {
        try {
            action.run();
        } catch (RuntimeException failure) {
            LOGGER.error("{} failed to leave: {}", player.name().value(), step, failure);
        }
    }

    private void createContext(int type) {
        if (type == ROLE_PLAY_CONTEXT && player.inGame()) {
            resumeContext();
            return;
        }
        if (type != ROLE_PLAY_CONTEXT) {
            LOGGER.debug("Ignored game context {} (already in game: {})", type, player.inGame());
            return;
        }
        connection = new SessionPlayerConnection(sink, this::reload, settings.clock());
        useCases.merchants().closeStand(player.id());
        EnterGameResult result = useCases.enterGame().enterGame(player.character(), connection, account.isGameMaster());
        switch (result) {
            case EnterGameResult.Entered entered -> {
                player.enterGame();
                GameEntry entry = entered.entry();
                LOGGER.info("{} entered map {} at cell {}", player.name().value(), entry.map().id(),
                        entry.sheet().character().position().cellId());
                sink.send(new MapResponse.GameContextCreated(player.name().value()));
                sink.send(new CharacterResponse.Characteristics(InGameMapper.toSheet(entry.sheet())));
                sink.send(new MapResponse.MapData(entry.map().id(), entry.map().version(), entry.map().key()));
                sink.send(new FightFlagResponse.FightCount(0));
                if (useCases.fight().rejoin(player.id())) {
                    LOGGER.info("{} rejoined a fight", player.name().value());
                }
                useCases.manageInventory().welcomeByPets(player.id());
                auctions.tellNotices();
                useCases.houses().welcome(player.id());
                useCases.hunts().enterGame(player.id());
                useCases.manageContacts().announceArrival(player.id());
                useCases.guildParks().welcome(player.id());
                useCases.merchants().collectEarnings(player.id());
            }
            case EnterGameResult.MapNotFound missing -> {
                LOGGER.error("Map {} of {} does not exist: is the world imported?", missing.mapId(),
                        player.name().value());
                sink.send(new ChatResponse.ServerNotice("Carte " + missing.mapId()
                        + " introuvable dans la base monde.", ERROR_COLOR));
            }
        }
    }

    /**
     * À la fin d'un combat, le client quitte le mode combat puis recrée son contexte (GC1) : il reçoit de
     * nouveau sa fiche et la carte, qu'il rechargera avant d'en demander le contenu.
     */
    private void resumeContext() {
        useCases.enterGame().resume(player.id()).ifPresentOrElse(entry -> {
            sink.send(new MapResponse.GameContextCreated(player.name().value()));
            sink.send(new CharacterResponse.Characteristics(InGameMapper.toSheet(entry.sheet())));
            sink.send(new CharacterResponse.LifeRegeneration(LIFE_REGENERATION_MILLIS));
            sink.send(new MapResponse.MapData(entry.map().id(), entry.map().version(), entry.map().key()));
            sink.send(new FightFlagResponse.FightCount(0));
        }, () -> LOGGER.debug("Game context of {} not recreated (in fight or gone)", player.name().value()));
    }

    private void describeMap() {
        if (!player.inGame()) {
            return;
        }
        if (player.fighting()) {
            useCases.fight().showFighters(player.id());
            sink.send(new MapResponse.MapLoaded());
            return;
        }
        movements.stop();
        List<ActorView> actors = new ArrayList<>(
                InGameMapper.toActors(useCases.describeMap().describeMapOf(player.id()),
                        settings.clock().instant()));
        actors.addAll(merchants.merchantsAround());
        actors.addAll(taxCollectors.collectorsAround());
        actors.addAll(conquest.prismsAround());
        actors.addAll(mounts.mountsAround());
        sink.send(new MapResponse.ActorsAdded(actors));
        afterlife.describe();
        jointCrafts.describe();
        useCases.party().arrived(player.id());
        useCases.marriages().arrived(player.id());
        describeObjects();
        sink.send(new MapResponse.MapLoaded());
        sink.send(new FightFlagResponse.FightCount(useCases.fight().showFightsOnMap(player.id())));
        mounts.showPark();
        dialogs.startAwaitedScenario();
        List<GroundItem> groundItems = useCases.dropItems().itemsAround(player.id());
        if (!groundItems.isEmpty()) {
            sink.send(InGameMapper.toGroundItems(groundItems));
        }
        if (arriving) {
            arriving = false;
            if (useCases.enterGame().introduce(player.id())) {
                sink.send(new MapResponse.Introduction());
            }
        }
    }

    /** Maisons de la carte (pour le menu de leurs portes), puis objets du décor qui ne sont pas pleins. */
    private void describeObjects() {
        houses.showSigns();
        useCases.useInteractiveObject().passagesAround(player.id()).stream()
                .collect(Collectors.groupingBy(UseInteractiveObjectUseCase.Passage::open,
                        Collectors.mapping(UseInteractiveObjectUseCase.Passage::cellId, Collectors.toList())))
                .forEach((open, cells) -> sink.send(new MapResponse.PassagesChanged(cells, open)));
        List<UseInteractiveObjectUseCase.ObjectFrame> objects = useCases.useInteractiveObject()
                .objectsAround(player.id());
        if (!objects.isEmpty()) {
            sink.send(new MapResponse.InteractiveObjectFrames(objects.stream()
                    .map(frame -> new MapResponse.InteractiveObjectFrames.Frame(frame.cellId(),
                            frame.frame().frame(), frame.frame().usable()))
                    .toList()));
        }
    }

    private void subscribe(GameRequest.ChannelSubscription subscription) {
        if (connection != null) {
            connection.subscribe(subscription.channels(), subscription.enabled());
        }
        sink.send(subscription.enabled()
                ? new ChatResponse.ChannelsEnabled(subscription.channels())
                : new ChatResponse.ChannelsDisabled(subscription.channels()));
    }

    private void sendServerTime() {
        ZonedDateTime now = ZonedDateTime.now(settings.clock());
        sink.send(new MapResponse.ServerDate(now.toLocalDate()));
        sink.send(new MapResponse.ServerTime(now.toInstant().toEpochMilli()
                + now.getOffset().getTotalSeconds() * 1000L));
    }
}
