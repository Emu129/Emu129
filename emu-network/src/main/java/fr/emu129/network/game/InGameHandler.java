package fr.emu129.network.game;

import java.time.Clock;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import fr.emu129.application.port.in.admin.ConsoleReply;
import fr.emu129.application.port.in.character.SelectedCharacter;
import fr.emu129.application.port.in.character.SpellBoostResult;
import fr.emu129.application.port.in.chat.ChatCommandReply;
import fr.emu129.application.port.in.exchange.BankOpening;
import fr.emu129.application.port.in.exchange.ExchangeUseCase;
import fr.emu129.application.port.in.exchange.ShopOpening;
import fr.emu129.application.port.in.fight.FightUseCase;
import fr.emu129.application.port.in.game.EnterGameResult;
import fr.emu129.application.port.in.game.GameEntry;
import fr.emu129.application.port.in.game.MovementResult;
import fr.emu129.application.port.in.game.RollDiceResult;
import fr.emu129.application.port.in.game.SpeakCommand;
import fr.emu129.application.port.in.game.SpeakResult;
import fr.emu129.application.port.in.item.InventoryResult;
import fr.emu129.application.port.in.npc.DialogStep;
import fr.emu129.application.port.in.social.AddContactResult;
import fr.emu129.application.port.in.social.Contact;
import fr.emu129.application.port.in.world.UseInteractiveObjectUseCase;
import fr.emu129.application.port.in.world.UseZaapUseCase;
import fr.emu129.application.port.out.ItemNotification;
import fr.emu129.domain.account.Account;
import fr.emu129.domain.alignment.Sanction;
import fr.emu129.domain.bank.Bank;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.Characteristics;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.chat.ChatChannel;
import fr.emu129.domain.fight.TeamOption;
import fr.emu129.domain.item.GroundItem;
import fr.emu129.domain.social.ContactKind;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.MovementPath;
import fr.emu129.network.transport.MessageSink;
import fr.emu129.protocol.codec.PathCodec;
import fr.emu129.protocol.incoming.GameRequest;
import fr.emu129.protocol.outgoing.ActorView;
import fr.emu129.protocol.outgoing.CharacterResponse;
import fr.emu129.protocol.outgoing.ChatResponse;
import fr.emu129.protocol.outgoing.DialogResponse;
import fr.emu129.protocol.outgoing.ExchangeResponse;
import fr.emu129.protocol.outgoing.FightFlagResponse;
import fr.emu129.protocol.outgoing.GameResponse;
import fr.emu129.protocol.outgoing.ItemResponse;
import fr.emu129.protocol.outgoing.JobResponse;
import fr.emu129.protocol.outgoing.JointCraftResponse;
import fr.emu129.protocol.outgoing.MapResponse;
import fr.emu129.protocol.outgoing.PartyResponse;
import fr.emu129.protocol.outgoing.QuestResponse;
import fr.emu129.protocol.outgoing.SocialResponse;
import fr.emu129.protocol.outgoing.Tip;

/**
 * Le personnage choisi, de l'accueil jusqu'à la déconnexion. Séquence du client 1.29.1 :
 * ASK puis accueil ; GC crée le contexte (fiche, carte) ; GI demande le contenu de la carte chargée.
 */
final class InGameHandler {

    private static final Logger LOGGER = LoggerFactory.getLogger(InGameHandler.class);

    /** Canaux actifs par défaut, comme sur les serveurs officiels de l'époque. */
    static final String DEFAULT_CHANNELS = "*#%!pi$:?^e";
    static final String GAME_MASTER_CHANNELS = "@¤";
    /** « Vous avez récupéré %1 points d'énergie en vous reposant. » */
    private static final String FLOOD_MESSAGE_ID = "0115";
    private static final String REPEATED_MESSAGE_ID = "184";
    static final String RESTED_MESSAGE_ID = "092";
    static final int LIFE_REGENERATION_MILLIS = 2000;
    static final String WELCOME_MESSAGE_ID = "189";
    static final String CURRENT_ADDRESS_MESSAGE_ID = "0153";
    /** « Tes caractéristiques ne conviennent pas » : conditions d'un objet non remplies. */
    static final String CONDITIONS_NOT_MET_MESSAGE_ID = "119";
    /** ERROR_161 : « Vous ne pouvez pas équiper un objet vivant directement, essayez plutôt de l'associer… » */
    static final String LIVING_ITEM_NEEDS_HOST_MESSAGE_ID = "1161";
    /** ERROR_162 : « Vous ne pouvez pas associer un objet vivant à un objet inanimé non échangeable. » */
    static final String LIVING_ITEM_HOST_NOT_EXCHANGEABLE_MESSAGE_ID = "1162";
    /** ERROR_163 : « Votre objet vivant n'a pas l'air de vouloir ingurgiter quoi que ce soit pour le moment. » */
    static final String LIVING_ITEM_NOT_HUNGRY_MESSAGE_ID = "1163";
    /** « Votre familier prend la ressource, la renifle un peu, ne semble pas convaincu et vous la rend. » */
    static final String PET_DISLIKES_FOOD_MESSAGE_ID = "153";
    /** « Cet objet est marqué comme favori… » (ERROR_900, ajouté à nos textes). */
    static final String FAVORITE_ITEM_MESSAGE_ID = "1900";
    /** « Vous êtes trop chargé. Jetez quelques objets afin de pouvoir bouger. » */
    static final String OVERLOADED_MESSAGE_ID = "112";
    /** Une seule action à la fois hors combat : son numéro est toujours 0, comme sur le serveur officiel. */
    static final int MOVEMENT_ACTION_ID = 0;
    private static final int ROLE_PLAY_CONTEXT = 1;
    private static final String ERROR_COLOR = "ff0000";
    static final String COMMAND_COLOR = "00a0c0";
    /** cMKT : copie d'un message privé envoyé, affichée « à destinataire ». */
    private static final String PRIVATE_ECHO = "T";
    /** Compétence « Utiliser » d'un zaap. */
    private static final int USE_ZAAP_SKILL = 114;
    /** Compétence « Se faire transporter » d'un zaapi. */
    private static final int USE_ZAAPI_SKILL = 157;
    /** Compétence « Sauvegarder » d'un zaap, et le message « position sauvegardée ». */
    private static final int SAVE_AT_ZAAP_SKILL = 44;
    /** Compétence « Accéder » de la barrière d'un enclos. */
    private static final int OPEN_MOUNT_PARK_SKILL = 175;
    /** Position d'inventaire de la dragodinde équipée : y déposer un objet la nourrit. */
    private static final int MOUNT_POSITION = 16;
    private static final String POSITION_SAVED_MESSAGE_ID = "06";
    /** « Vous n'exercez pas le métier nécessaire. » */
    static final String JOB_REQUIRED_MESSAGE_ID = "0209";
    /** « Vous devez équiper votre outil pour cette action. » */
    static final String TOOL_REQUIRED_MESSAGE_ID = "0210";
    /** « Incarnam ne vous est plus accessible désormais… » : statue de classe au-delà du niveau 15. */
    static final String INCARNAM_CLOSED_MESSAGE_ID = "1127";
    /** ERE : commerce impossible (cible absente…) ou joueur déjà occupé. */
    private static final char EXCHANGE_IMPOSSIBLE = 'E';
    private static final char EXCHANGE_BUSY = 'O';
    /** « Tu as dû donner %1 kamas pour pouvoir accéder à ce coffre. » */
    static final String BANK_PAID_MESSAGE_ID = "020";
    /** « Le montant de la transaction s'élève à %1 kamas… vous n'avez pas cette somme. » */
    static final String BANK_TOO_EXPENSIVE_MESSAGE_ID = "1128";

    private static final int NO_CELL = -1;

    private final MessageSink sink;
    private final GameSettings settings;
    private final GameUseCases useCases;
    private final Account account;
    private final SelectedCharacter selected;
    /** Rechargé quand un maître du jeu le renomme. */
    private volatile PlayerCharacter character;
    private final MountHandler mounts;
    private final FightWatchingHandler fightWatching;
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
    private boolean inGame;
    /** Le personnage n'a pas encore chargé sa première carte depuis la connexion. */
    private boolean arriving = true;
    private SessionPlayerConnection connection;
    private boolean moving;
    private GameRequest.Interaction pendingInteraction;
    /** La cellule cliquée au dernier déplacement : on y lit un panneau ou un avis en arrivant. */
    private int movementTarget = NO_CELL;
    /** Jeu à lancer dès que le client aura chargé la carte où il se joue. */
    private OptionalInt awaitedScenario = OptionalInt.empty();

    InGameHandler(MessageSink sink, GameSettings settings, GameUseCases useCases, Account account,
                  SelectedCharacter selected) {
        this.sink = Objects.requireNonNull(sink, "sink");
        this.settings = Objects.requireNonNull(settings, "settings");
        this.useCases = Objects.requireNonNull(useCases, "useCases");
        this.account = Objects.requireNonNull(account, "account");
        this.selected = Objects.requireNonNull(selected, "selected");
        this.character = selected.character();
        this.mounts = new MountHandler(sink, useCases.mounts(), useCases.mountBags(), useCases.guildParks(),
                character.id());
        this.fightWatching = new FightWatchingHandler(useCases.watchFights(), character.id(), sink);
        this.equipmentSets = new EquipmentSetHandler(sink, useCases.equipmentSets(), character.id());
        this.itemShortcuts = new ItemShortcutHandler(sink, useCases.itemShortcuts(), character.id());
        this.auctions = new AuctionHandler(sink, useCases.auctions(), character.id(), Clock.systemUTC());
        this.merchants = new MerchantHandler(sink, useCases.merchants(), character.id());
        this.afterlife = new AfterlifeHandler(sink, useCases.afterlife(), character.id());
        this.jointCrafts = new JointCraftHandler(sink, useCases.jointCrafts(), useCases.jointForges(), character.id());
        this.allegiance = new AllegianceHandler(sink, useCases.showWings(), character.id());
        this.achievements = new AchievementHandler(sink, useCases.achievements(), character.id());
        this.taxCollectors = new TaxCollectorHandler(sink, useCases.taxCollectors(), character.id());
        this.spouses = new SpouseHandler(sink, useCases.marriages(), character.id());
        this.conquest = new ConquestHandler(sink, useCases.conquest(), character.id(), this::sendMapChange);
        this.houses = new HouseHandler(sink, useCases.houses(), useCases.guildHouses(), character);
        this.guilds = new GuildHandler(sink, useCases.guilds(), taxCollectors, useCases.guildParks(),
                useCases.guildHouses(), character.id());
        this.availability = new AvailabilityHandler(sink, useCases.availability(), character.id());
    }

    /** Juste après ASK : tout ce que le client attend avant de demander le contexte de jeu. */
    void welcome() {
        mounts.welcome();
        allegiance.sendSpecialization();
        sink.send(new ChatResponse.ChannelsEnabled(
                DEFAULT_CHANNELS + (account.isGameMaster() ? GAME_MASTER_CHANNELS : "")));
        sendCharacterState(selected);
        sink.send(new SocialResponse.FriendConnectionAlerts(
                useCases.manageContacts().wantsFriendAlerts(account.id())));
        sink.send(new ChatResponse.InfoMessage(WELCOME_MESSAGE_ID, ""));
        sink.send(new ChatResponse.InfoMessage(CURRENT_ADDRESS_MESSAGE_ID, hostOf(sink.remoteAddress())));
        if (!settings.welcomeMessage().isBlank()) {
            sink.send(new ChatResponse.ServerNotice(settings.welcomeMessage(), settings.welcomeColor()));
        }
        if (selected.restedEnergy() > 0) {
            sink.send(new ChatResponse.InfoMessage(RESTED_MESSAGE_ID, String.valueOf(selected.restedEnergy())));
        }
        sink.send(new CharacterResponse.LifeRegeneration(LIFE_REGENERATION_MILLIS));
    }

    /** Ce que le client efface quand il reçoit ASK (LocalPlayer.clean) : il faut le lui renvoyer après. */
    private void sendCharacterState(SelectedCharacter state) {
        Characteristics characteristics = state.characteristics();
        sink.send(new CharacterResponse.SpellList(InGameMapper.toSpells(state.spellbook())));
        sink.send(new CharacterResponse.ExperienceLock(
                useCases.progressCharacter().isExperienceLocked(character.id())));
        itemShortcuts.sendAll();
        sink.send(new SocialResponse.EmoteList(useCases.express().emotesOf(character.id()).mask(), 0));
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
        useCases.selectCharacter().selectCharacter(account.id(), character.id()).ifPresent(fresh -> {
            character = fresh.character();
            sink.send(new GameResponse.CharacterSelected(
                    CharacterSummaryMapper.toSummary(fresh.character(), fresh.inventory().accessories()),
                    fresh.inventory().items().stream().map(InGameMapper::toItem).toList()));
            allegiance.sendSpecialization();
            sendCharacterState(fresh);
            LOGGER.info("{} reloaded", character.name().value());
        });
    }

    /** Les titres qu'il possède et celui qu'il porte, pour la fenêtre Titres du client Retro. */
    private void sendTitles() {
        OptionalInt worn = useCases.titles().worn(character.id())
                .map(title -> OptionalInt.of(title.id())).orElse(OptionalInt.empty());
        sink.send(new CharacterResponse.TitleList(worn, useCases.titles().owned(character.id()).stream()
                .map(title -> new CharacterResponse.TitleList.TitleEntry(title.id(), title.parameter()))
                .toList()));
    }

    /** @return false si le message ne concerne pas le jeu */
    boolean handle(GameRequest request) {
        if (inGame && afterlife.refuses(request)) {
            return true;
        }
        switch (request) {
            case GameRequest.GameContextCreation creation -> createContext(creation.type());
            case GameRequest.MapInformation information -> describeMap();
            case GameRequest.AwayToggle away -> availability.toggleAway();
            case GameRequest.InvisibleToggle invisible -> availability.toggleInvisible();
            case GameRequest.WhoIsRequest who -> availability.whoIs(who.name());
            case GameRequest.ChatMessage message -> speak(message);
            case GameRequest.ChannelSubscription subscription -> subscribe(subscription);
            case GameRequest.DiceRollRequest dice -> rollDice(dice);
            case GameRequest.MovementRequest movement -> startMovement(movement);
            case GameRequest.ActionFinished finished -> finishMovement();
            case GameRequest.FightPlaceChange place -> useCases.fight().changePlace(character.id(), place.cellId());
            case GameRequest.SpellCastRequest spell -> {
                if (!useCases.fight().castSpell(character.id(), spell.spellId(), spell.cellId())) {
                    sink.send(new MapResponse.ActionRefused());
                }
            }
            case GameRequest.CloseCombatRequest attack -> {
                if (!useCases.fight().attackWithWeapon(character.id(), attack.cellId())) {
                    sink.send(new MapResponse.ActionRefused());
                }
            }
            case GameRequest.FightReady ready -> useCases.fight().setReady(character.id(), ready.ready());
            case GameRequest.TurnPass pass -> useCases.fight().passTurn(character.id());
            case GameRequest.TurnAcknowledged acknowledged -> LOGGER.trace("Turn end shown");
            case GameRequest.FightLeave flee -> useCases.fight().flee(character.id());
            case GameRequest.SoulRelease release -> {
                if (inGame) {
                    afterlife.release().ifPresent(this::sendMapChange);
                }
            }
            case GameRequest.WingsLossQuery query -> allegiance.tellWingsLoss();
            case GameRequest.WingsToggle toggle -> allegiance.showWings(toggle.shown());
            case GameRequest.ServerTimeRequest time -> sendServerTime();
            case GameRequest.DialogStart start -> startDialog(start.npcActorId());
            case GameRequest.DialogAnswer answer -> showDialogStep(
                    useCases.talkToNpc().answer(character.id(), answer.questionId(), answer.answerId()));
            case GameRequest.DialogLeave leave -> {
                useCases.talkToNpc().leaveDialog(character.id());
                sink.send(new DialogResponse.DialogClosed());
            }
            case GameRequest.DocumentQuest quest -> {
                if (inGame && !useCases.documents().acceptQuest(character.id(), quest.questId())) {
                    LOGGER.debug("Quest {} not started by {}", quest.questId(), character.name().value());
                }
            }
            case GameRequest.DocumentClose close -> sink.send(new MapResponse.DocumentClosed());
            case GameRequest.TitleList list -> sendTitles();
            case GameRequest.TitleChoice choice -> {
                if (useCases.titles().choose(character.id(), choice.titleId())) {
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
                    useCases.quests().journal(character.id()).stream()
                            .map(entry -> new QuestResponse.QuestList.QuestEntry(entry.questId(), entry.finished()))
                            .toList()));
            case GameRequest.QuestSteps steps -> useCases.quests().page(character.id(), steps.questId())
                    .ifPresent(page -> sink.send(new QuestResponse.QuestStep(page.questId(), page.stepId(),
                            page.objectives().stream()
                                    .map(objective -> new QuestResponse.QuestStep.Objective(objective.id(),
                                            objective.completed()))
                                    .toList(),
                            page.previousSteps(), page.nextSteps())));
            case GameRequest.Interaction interaction -> interact(interaction);
            case GameRequest.ZaapTravel travel -> travelByZaap(travel.mapId());
            case GameRequest.ZaapSave save -> saveAtZaap();
            case GameRequest.ZaapClose close -> sink.send(new DialogResponse.ZaapClosed());
            case GameRequest.ZaapiTravel travel -> travelByZaapi(travel.mapId());
            case GameRequest.ZaapiClose close -> sink.send(new DialogResponse.ZaapiClosed());
            case GameRequest.Challenge challenge -> {
                if (!useCases.fight().challenge(character.id(), new CharacterId(challenge.targetId()))) {
                    sink.send(new MapResponse.ActionRefused());
                }
            }
            case GameRequest.ChallengeAnswer answer -> useCases.fight().answerChallenge(character.id(),
                    new CharacterId(answer.otherId()), answer.accept());
            case GameRequest.FightJoin join -> {
                FightUseCase.Joining joining = useCases.fight().joinFight(character.id(), join.fightId(),
                        join.teamId());
                if (joining == FightUseCase.Joining.TEAM_CLOSED) {
                    sink.send(new FightFlagResponse.TeamClosed());
                } else if (joining == FightUseCase.Joining.REFUSED) {
                    sink.send(new MapResponse.ActionRefused());
                }
            }
            case GameRequest.TeamOptionToggle toggle -> useCases.fight().toggleTeamOption(character.id(),
                    TeamOption.valueOf(toggle.kind().name()));
            case GameRequest.CellPointing pointing -> useCases.fight().showCell(character.id(), pointing.cellId());
            case GameRequest.ChallengeTargetQuery query -> useCases.fight().showChallengeTarget(character.id(),
                    query.challengeId());
            case GameRequest.FightWatching watching -> fightWatching.watch(watching.fightId());
            case GameRequest.FriendFightWatching watching -> fightWatching.watchPlayer(watching.playerId());
            case GameRequest.FightList list -> fightWatching.list();
            case GameRequest.FightDetails details -> fightWatching.describe(details.fightId());
            case GameRequest.SpectatorsToggle toggle -> useCases.watchFights().toggleSpectators(character.id());
            case GameRequest.Aggression aggression -> {
                if (!useCases.fight().aggress(character.id(), new CharacterId(aggression.targetId()))) {
                    sink.send(new MapResponse.ActionRefused());
                }
            }
            case GameRequest.PartyInvite invite -> invite(invite.name());
            case GameRequest.PartyAccept accept -> useCases.party().accept(character.id());
            case GameRequest.PartyRefuse refuse -> useCases.party().refuse(character.id());
            case GameRequest.PartyLeave leaving -> {
                if (leaving.memberId().isEmpty() || leaving.memberId().getAsLong() == character.id().value()) {
                    useCases.party().leave(character.id());
                } else if (!useCases.party().kick(character.id(), new CharacterId(leaving.memberId().getAsLong()))) {
                    sink.send(new MapResponse.ActionRefused());
                }
            }
            case GameRequest.PartyPromotion promotion -> {
                if (!useCases.party().promote(character.id(), new CharacterId(promotion.memberId()))) {
                    sink.send(new MapResponse.ActionRefused());
                }
            }
            case GameRequest.PartyFollow follow -> follow(follow);
            case GameRequest.PartyLocation location -> useCases.party().locate(character.id());
            case GameRequest.AdminCommand command -> runConsole(
                    () -> useCases.adminConsole().execute(character.id(), command.commandLine()));
            case GameRequest.AdminWorldMapTeleport click -> runConsole(
                    () -> useCases.adminConsole().teleportOnWorldMap(character.id(), click.x(), click.y()));
            case GameRequest.ActionInterrupted interrupted -> {
                if (fighting()) {
                    useCases.fight().finishMove(character.id());
                } else {
                    movementTarget = NO_CELL;
                    MovementResult outcome = useCases.move().interruptMovement(character.id(), interrupted.cellId());
                    if (outcome instanceof MovementResult.Arrived arrived && arrived.cellId() != interrupted.cellId()) {
                        // Le client croit être ailleurs : ses prochains trajets partiront d'une autre cellule.
                        LOGGER.warn("{} stopped on cell {} for the client but cell {} for the server",
                                character.name().value(), interrupted.cellId(), arrived.cellId());
                    }
                    sendMovementOutcome(outcome);
                }
            }
            case GameRequest.ContactList list -> {
                sink.send(new SocialResponse.ContactList(list.kind(),
                        useCases.manageContacts().list(character.id(), kindOf(list.kind())).stream()
                                .map(InGameHandler::toEntry).toList()));
                if (list.kind() == GameRequest.ContactListKind.FRIENDS) {
                    spouses.showSpouse();
                }
            }
            case GameRequest.ContactAddition addition -> addContact(addition);
            case GameRequest.ContactNoteChange change -> {
                useCases.manageContacts().writeNote(character.id(), kindOf(change.kind()), change.accountNickname(),
                        change.note());
                sink.send(new MapResponse.Acknowledged());
            }
            case GameRequest.ContactRemoval removal -> sink.send(new SocialResponse.ContactRemoved(removal.kind(),
                    useCases.manageContacts().remove(character.id(), kindOf(removal.kind()), removal.target())));
            case GameRequest.FriendConnectionNotice notice -> {
                useCases.manageContacts().changeFriendAlerts(character.id(), notice.enabled());
                sink.send(new SocialResponse.FriendConnectionAlerts(notice.enabled()));
            }
            case GameRequest.EmoteUse emote -> {
                if (!useCases.express().useEmote(character.id(), emote.emoteId())) {
                    sink.send(new SocialResponse.EmoteRefused());
                } else {
                    mounts.emote(emote.emoteId());
                }
            }
            case GameRequest.SmileyUse smiley -> useCases.express().showSmiley(character.id(), smiley.smileyId());
            case GameRequest.DirectionChange direction -> useCases.express().turn(character.id(), direction.direction());
            case GameRequest.ItemMove move -> {
                if (move.position() == MOUNT_POSITION) {
                    mounts.feed(move);
                } else {
                    refuseIfNeeded(useCases.manageInventory().moveItem(character.id(), move.itemId(), move.position()));
                }
            }
            case GameRequest.LivingItemDissociation dissociation -> refuseIfNeeded(
                    useCases.livingItems().dissociate(character.id(), dissociation.itemId()));
            case GameRequest.LivingItemFeeding feeding -> refuseIfNeeded(
                    useCases.livingItems().feed(character.id(), feeding.itemId(), feeding.foodId()));
            case GameRequest.LivingItemSkinChange change -> refuseIfNeeded(
                    useCases.livingItems().changeSkin(character.id(), change.itemId(), change.skin()));
            case GameRequest.ItemDestruction destruction -> refuseIfNeeded(
                    useCases.manageInventory().destroyItem(character.id(), destruction.itemId(), destruction.quantity()));
            case GameRequest.ItemDrop drop -> refuseIfNeeded(
                    useCases.dropItems().drop(character.id(), drop.itemId(), drop.quantity()));
            case GameRequest.ItemFavorite mark -> refuseIfNeeded(
                    useCases.manageInventory().markFavorite(character.id(), mark.itemId(), mark.favorite()));
            case GameRequest.ItemUse use -> {
                if (inGame && !mounts.useItem(use)) {
                    refuseIfNeeded(useCases.manageInventory().useItems(character.id(), use.itemId(), use.targetId(),
                            use.cellId(), use.quantity()));
                }
            }
            case GameRequest.CharacteristicBoost boost -> boostCharacteristic(boost);
            case GameRequest.ExperienceLock lock -> lockExperience(lock.locked());
            case GameRequest.SpellBoost boost -> boostSpell(boost.spellId());
            case GameRequest.SpellForgetting forgetting -> {
                if (inGame) {
                    useCases.talkToNpc().forgetSpell(character.id(), forgetting.spellId());
                }
            }
            case GameRequest.ScenarioEnd end -> {
                if (inGame) {
                    useCases.talkToNpc().finishScenario(character.id(), end.outcome())
                            .ifPresent(back -> sendMapChange(back.map()));
                }
            }
            case GameRequest.SpellMove move -> {
                if (inGame) {
                    useCases.progressCharacter().moveSpell(character.id(), move.spellId(), move.position());
                }
            }
            case GameRequest.SpellRemoval removal -> {
                if (inGame && useCases.progressCharacter().removeSpellFromBar(character.id(), removal.position())) {
                    sink.send(new CharacterResponse.SpellRemoved(removal.position()));
                }
            }
            case GameRequest.ExchangeRequest exchange -> requestExchange(exchange);
            case GameRequest.ExchangeAccept accept -> {
                if (!jointCrafts.accept()) {
                    useCases.exchange().acceptTrade(character.id());
                }
            }
            case GameRequest.ExchangeReady ready -> {
                if (!jointCrafts.toggleReady()) {
                    useCases.exchange().toggleReady(character.id());
                }
            }
            case GameRequest.CraftPaymentItem item -> jointCrafts.pay(item);
            case GameRequest.CraftPaymentKamas kamas -> jointCrafts.pay(kamas);
            case GameRequest.CraftPublicMode mode -> {
                if (inGame) {
                    jointCrafts.setPublic(mode.enabled());
                }
            }
            case GameRequest.JobOptionsChange change -> jointCrafts.changeOptions(change);
            case GameRequest.CraftersOfJob crafters -> jointCrafts.showCrafters(crafters.jobId());
            case GameRequest.ExchangeLeave leaveExchange -> {
                mounts.leavePark();
                if (!useCases.taxCollectors().closeCollection(character.id())) {
                    useCases.exchange().leave(character.id());
                }
            }
            case GameRequest.MountRequest mount -> {
                if (inGame) {
                    mounts.handle(mount);
                }
            }
            case GameRequest.ShopBuy buy -> sink.send(new ExchangeResponse.ShopBought(
                    useCases.merchants().isVisiting(character.id())
                            ? useCases.merchants().buy(character.id(), buy.itemId(), buy.quantity())
                            : useCases.exchange().buy(character.id(), buy.itemId(), buy.quantity())));
            case GameRequest.ShopSell sell -> sink.send(new ExchangeResponse.ShopSold(
                    useCases.exchange().sell(character.id(), sell.itemId(), sell.quantity())));
            case GameRequest.ExchangeItemMove move -> moveExchangeItem(move);
            case GameRequest.ExchangeItemMoves batch -> batch.moves().forEach(this::moveExchangeItem);
            case GameRequest.TransferAll transfer -> {
                if (!mounts.loadAll(transfer)) {
                    useCases.exchange().transferAll(character.id(), transfer.onlyStored(), transfer.itemIds());
                }
            }
            case GameRequest.PricedItemOffer offer -> {
                // Une seule des deux fenêtres peut être ouverte ; l'autre ignore la demande.
                auctions.sell(offer);
                merchants.offer(offer);
            }
            case GameRequest.MerchantQuote quote -> merchants.quote(mounts.inPark());
            case GameRequest.MerchantStart start -> becomeMerchant();
            case GameRequest.AuctionRequest auction -> auctions.handle(auction);
            case GameRequest.SpouseRequest asked -> {
                if (inGame) {
                    spouses.handle(asked);
                }
            }
            case GameRequest.ConquestRequest asked -> {
                if (inGame) {
                    conquest.handle(asked);
                }
            }
            case GameRequest.HuntRequest asked -> {
                if (inGame) {
                    HuntHandler.handle(asked, useCases.hunts(), character.id());
                }
            }
            case GameRequest.HouseRequest house -> {
                if (inGame) {
                    houses.handle(house);
                }
            }
            case GameRequest.GuildTravelRequest travel -> {
                if (inGame) {
                    guilds.handle(travel);
                }
            }
            case GameRequest.GuildRequest guild -> guilds.handle(guild);
            case GameRequest.ExchangeKamas kamas -> {
                // Prendre des kamas à un percepteur s'écrit comme en prendre au coffre : un montant négatif.
                if (!useCases.taxCollectors().withdrawKamas(character.id(), -kamas.amount())) {
                    useCases.exchange().offerKamas(character.id(), kamas.amount());
                }
            }
            case GameRequest.CraftRepeat repeat -> useCases.exchange().repeatCraft(character.id(), repeat.times());
            case GameRequest.CraftRepeatStop stop -> {
                if (!jointCrafts.stop()) {
                    useCases.exchange().stopCraft(character.id());
                }
            }
            case GameRequest.CraftQuantity quantity -> {
                if (!jointCrafts.setQuantity(quantity.quantity())) {
                    useCases.exchange().setCraftQuantity(character.id(), quantity.quantity());
                }
            }
            case GameRequest.CraftSignature signature -> jointCrafts.sign(signature.signed());
            case GameRequest.ForgeBagChange change -> jointCrafts.changeBag(change);
            case GameRequest.ForgeBenchMove move -> jointCrafts.moveOnBench(move);
            case GameRequest.ForgeBagLock lock -> jointCrafts.lockBag(lock.locked());
            case GameRequest.ForgeAll all -> jointCrafts.forgeAll(all.started());
            case GameRequest.CraftReplay replay -> useCases.exchange().replayCraft(character.id());
            default -> {
                return false;
            }
        }
        return true;
    }

    private void boostCharacteristic(GameRequest.CharacteristicBoost boost) {
        if (!inGame) {
            return;
        }
        InGameMapper.characteristic(boost.characteristicId()).ifPresentOrElse(
                characteristic -> {
                    if (boost.times().isPresent()) {
                        useCases.progressCharacter().boostCharacteristic(character.id(), characteristic,
                                boost.times().getAsInt());
                    } else {
                        useCases.progressCharacter().boostCharacteristic(character.id(), characteristic);
                    }
                },
                () -> LOGGER.debug("Unknown characteristic {} boosted by {}", boost.characteristicId(),
                        character.name().value()));
    }

    private void lockExperience(boolean locked) {
        if (!inGame) {
            return;
        }
        useCases.progressCharacter().lockExperience(character.id(), locked);
        sink.send(new CharacterResponse.ExperienceLock(locked));
    }

    private void boostSpell(int spellId) {
        if (!inGame) {
            return;
        }
        switch (useCases.progressCharacter().boostSpell(character.id(), spellId)) {
            case SpellBoostResult.Boosted boosted ->
                    sink.send(new CharacterResponse.SpellBoosted(boosted.spellId(), boosted.level()));
            case SpellBoostResult.Refused refused -> {
                LOGGER.debug("Spell boost of {} refused: {}", character.name().value(), refused.reason());
                sink.send(new CharacterResponse.SpellBoostRefused());
            }
        }
    }

    /**
     * ER0 ouvre l'étal d'un PNJ, ER1 propose un échange à un joueur, ER4 ouvre l'étal d'un marchand, ER6 son
     * propre magasin, ER15 l'inventaire de sa dragodinde, ER10 et ER11 un hôtel de vente, ER12 et ER13 un atelier à
     * deux ; les autres commerces viendront plus tard.
     */
    private void requestExchange(GameRequest.ExchangeRequest request) {
        if (!inGame) {
            return;
        }
        switch (request.type()) {
            case GameRequest.ExchangeRequest.NPC_SHOP -> {
                ShopOpening opening = request.targetId() < Integer.MIN_VALUE || request.targetId() > Integer.MAX_VALUE
                        ? new ShopOpening.Refused("NPC id out of range")
                        : useCases.exchange().openShop(character.id(), (int) request.targetId());
                switch (opening) {
                    case ShopOpening.Opened opened -> {
                        sink.send(new ExchangeResponse.ShopOpened(opened.npcActorId()));
                        sink.send(new ExchangeResponse.ShopItems(opened.offered().stream()
                                .map(InGameMapper::toShopItem).toList()));
                    }
                    case ShopOpening.Refused refused -> {
                        LOGGER.debug("Shop of {} refused: {}", character.name().value(), refused.reason());
                        sink.send(new ExchangeResponse.ExchangeRequestRefused(EXCHANGE_IMPOSSIBLE));
                    }
                }
            }
            case GameRequest.ExchangeRequest.PLAYER_TRADE -> {
                // Un identifiant nul ou négatif ne désigne aucun joueur (les PNJ ont des identifiants négatifs).
                ExchangeUseCase.TradeRequest outcome = request.targetId() <= 0
                        ? ExchangeUseCase.TradeRequest.UNKNOWN_TARGET
                        : useCases.exchange().requestTrade(character.id(), request.targetId());
                if (outcome != ExchangeUseCase.TradeRequest.SENT) {
                    sink.send(new ExchangeResponse.ExchangeRequestRefused(
                            outcome == ExchangeUseCase.TradeRequest.BUSY ? EXCHANGE_BUSY : EXCHANGE_IMPOSSIBLE));
                }
            }
            case GameRequest.ExchangeRequest.AUCTION_SELL, GameRequest.ExchangeRequest.AUCTION_BUY -> {
                if (allegiance.refuses(Sanction.AUCTION_HOUSE)) {
                    return;
                }
                boolean selling = request.type() == GameRequest.ExchangeRequest.AUCTION_SELL;
                if (!auctions.open((int) request.targetId(), selling)) {
                    sink.send(new ExchangeResponse.ExchangeRequestRefused(EXCHANGE_IMPOSSIBLE));
                }
            }
            case GameRequest.ExchangeRequest.MERCHANT -> {
                if (!merchants.visit(request.targetId())) {
                    sink.send(new ExchangeResponse.ExchangeRequestRefused(EXCHANGE_IMPOSSIBLE));
                }
            }
            case GameRequest.ExchangeRequest.TAX_COLLECTOR -> {
                if (!taxCollectors.collect(request.targetId())) {
                    sink.send(new ExchangeResponse.ExchangeRequestRefused(EXCHANGE_IMPOSSIBLE));
                }
            }
            case GameRequest.ExchangeRequest.OWN_SHOP -> {
                if (!merchants.organize()) {
                    sink.send(new ExchangeResponse.ExchangeRequestRefused(EXCHANGE_BUSY));
                }
            }
            case GameRequest.ExchangeRequest.CRAFT_FOR_CLIENT, GameRequest.ExchangeRequest.ASK_CRAFTER ->
                    jointCrafts.request(request);
            case GameRequest.ExchangeRequest.MOUNT_BAG -> {
                if (!mounts.openBag()) {
                    sink.send(new ExchangeResponse.ExchangeRequestRefused(EXCHANGE_IMPOSSIBLE));
                }
            }
            case GameRequest.ExchangeRequest.NPC_BARTER, GameRequest.ExchangeRequest.MOUNT_BARTER -> {
                if (!useCases.exchange().openBarter(character.id(), (int) request.targetId())) {
                    sink.send(new ExchangeResponse.ExchangeRequestRefused(EXCHANGE_IMPOSSIBLE));
                }
            }
            case GameRequest.ExchangeRequest.KENNEL -> {
                if (!useCases.exchange().openKennel(character.id(), (int) request.targetId())) {
                    sink.send(new ExchangeResponse.ExchangeRequestRefused(EXCHANGE_IMPOSSIBLE));
                }
            }
            case GameRequest.ExchangeRequest.PET_RESURRECTION -> {
                if (!useCases.exchange().openPetResurrection(character.id(), (int) request.targetId())) {
                    sink.send(new ExchangeResponse.ExchangeRequestRefused(EXCHANGE_IMPOSSIBLE));
                }
            }
            default -> {
                LOGGER.debug("Exchange type {} not supported yet", request.type());
                sink.send(new ExchangeResponse.ExchangeRequestRefused(EXCHANGE_IMPOSSIBLE));
            }
        }
    }

    private void refuseIfNeeded(InventoryResult result) {
        if (result instanceof InventoryResult.Refused refused) {
            LOGGER.debug("Item action of {} refused: {}", character.name().value(), refused.reason());
            Optional<String> errorMessage = switch (refused.reason()) {
                case CONDITIONS_NOT_MET -> Optional.of(CONDITIONS_NOT_MET_MESSAGE_ID);
                case LIVING_ITEM_NEEDS_HOST -> Optional.of(LIVING_ITEM_NEEDS_HOST_MESSAGE_ID);
                case LIVING_ITEM_HOST_NOT_EXCHANGEABLE -> Optional.of(LIVING_ITEM_HOST_NOT_EXCHANGEABLE_MESSAGE_ID);
                case PET_DISLIKES_FOOD -> Optional.of(PET_DISLIKES_FOOD_MESSAGE_ID);
                case LIVING_ITEM_NOT_HUNGRY -> Optional.of(LIVING_ITEM_NOT_HUNGRY_MESSAGE_ID);
                case FAVORITE_ITEM -> Optional.of(FAVORITE_ITEM_MESSAGE_ID);
                default -> Optional.empty();
            };
            if (errorMessage.isPresent()) {
                sink.send(new ChatResponse.InfoMessage(errorMessage.get(), ""));
                return;
            }
            if (refused.reason() == InventoryResult.Reason.NOT_DROPPABLE
                    || refused.reason() == InventoryResult.Reason.NO_ROOM_ON_GROUND) {
                sink.send(new ItemResponse.DropRefused(
                        refused.reason() == InventoryResult.Reason.NO_ROOM_ON_GROUND));
                return;
            }
            sink.send(new ItemResponse.ItemRefused(switch (refused.reason()) {
                case LEVEL_TOO_LOW -> ItemResponse.ItemRefused.Reason.LEVEL_TOO_LOW;
                case ALREADY_EQUIPPED -> ItemResponse.ItemRefused.Reason.ALREADY_EQUIPPED;
                case INVENTORY_FULL -> ItemResponse.ItemRefused.Reason.INVENTORY_FULL;
                case NOT_IN_GAME, UNKNOWN_ITEM, WRONG_SLOT, CONDITIONS_NOT_MET, NOT_USABLE, USELESS, FORBIDDEN_ON_MAP,
                     LIVING_ITEM_NEEDS_HOST, LIVING_ITEM_HOST_NOT_EXCHANGEABLE, LIVING_ITEM_NOT_HUNGRY,
                     PET_DISLIKES_FOOD, FAVORITE_ITEM, NOT_DROPPABLE, NO_ROOM_ON_GROUND ->
                        ItemResponse.ItemRefused.Reason.OTHER;
            }));
        }
    }

    private void invite(String name) {
        PartyResponse.PartyInvitationFailed.Reason reason = switch (useCases.party().invite(character.id(), name)) {
            case SENT -> null;
            case NOT_FOUND -> PartyResponse.PartyInvitationFailed.Reason.NOT_FOUND;
            case ALREADY_IN_PARTY -> PartyResponse.PartyInvitationFailed.Reason.ALREADY_IN_PARTY;
            case FULL -> PartyResponse.PartyInvitationFailed.Reason.FULL;
        };
        if (reason != null) {
            sink.send(new PartyResponse.PartyInvitationFailed(reason, name));
        }
    }

    private void follow(GameRequest.PartyFollow follow) {
        CharacterId followed = new CharacterId(follow.memberId());
        if (follow.everyone()) {
            useCases.party().followAll(character.id(), followed, follow.follow());
        } else {
            useCases.party().follow(character.id(), followed, follow.follow());
        }
        sink.send(new MapResponse.Acknowledged());
    }

    private void addContact(GameRequest.ContactAddition addition) {
        AddContactResult result = useCases.manageContacts().add(character.id(), kindOf(addition.kind()),
                addition.target());
        sink.send(switch (result) {
            case AddContactResult.Added added -> new SocialResponse.ContactAdded(addition.kind(), toEntry(added.contact()));
            case AddContactResult.NotFound notFound -> new SocialResponse.ContactNotAdded(addition.kind(), 'f');
            case AddContactResult.Self self -> new SocialResponse.ContactNotAdded(addition.kind(), 'y');
            case AddContactResult.AlreadyListed already -> new SocialResponse.ContactNotAdded(addition.kind(), 'a');
            case AddContactResult.ListFull full -> new SocialResponse.ContactNotAdded(addition.kind(), 'm');
        });
    }

    private static ContactKind kindOf(GameRequest.ContactListKind kind) {
        return kind == GameRequest.ContactListKind.FRIENDS ? ContactKind.FRIEND : ContactKind.ENEMY;
    }

    private static SocialResponse.ContactEntry toEntry(Contact contact) {
        return new SocialResponse.ContactEntry(contact.accountNickname(), contact.note().text(),
                contact.online().map(online -> new SocialResponse.OnlineContact(online.id().value(),
                        online.name().value(), online.level().value(), online.gender().id(),
                        online.breed().skinFor(online.gender()), contact.mutual(), contact.fighting())));
    }

    /** À la déconnexion : les autres joueurs de la carte voient le personnage disparaître. */
    void leave() {
        if (inGame) {
            inGame = false;
            attempt("fight", () -> useCases.fight().disconnect(character.id()));
            attempt("tax collector", () -> useCases.taxCollectors().leaveGame(character.id()));
            attempt("conquest", () -> useCases.conquest().leaveGame(character.id()));
            attempt("hunt", () -> useCases.hunts().leaveGame(character.id()));
            attempt("house", () -> useCases.houses().leaveGame(character.id()));
            attempt("exchange", () -> useCases.exchange().leave(character.id()));
            attempt("public workshop", () -> jointCrafts.setPublic(false));
            attempt("mount park", mounts::leavePark);
            attempt("mount park sale", () -> useCases.guildParks().leaveGame(character.id()));
            attempt("dialog", () -> useCases.talkToNpc().leaveDialog(character.id()));
            attempt("scenario", () -> useCases.talkToNpc().leaveScenario(character.id()));
            attempt("guild", () -> useCases.guilds().leaveGame(character.id()));
            attempt("party", () -> useCases.party().leave(character.id()));
            attempt("marriage", () -> useCases.marriages().leaveGame(character.id()));
            attempt("map", () -> useCases.leaveGame().leaveGame(character.id()));
        }
    }

    /** Le personnage quitte le jeu, puis son étal apparaît là où il était. */
    private void becomeMerchant() {
        if (inGame && !allegiance.refuses(Sanction.MERCHANT) && merchants.start(mounts.inPark())) {
            LOGGER.info("{} becomes a merchant", character.name().value());
            leave();
            useCases.merchants().showStand(character.id());
            sink.close();
        }
    }

    /** Une étape du départ : son échec est noté, mais ne laisse pas le personnage en jeu. */
    private void attempt(String step, Runnable action) {
        try {
            action.run();
        } catch (RuntimeException failure) {
            LOGGER.error("{} failed to leave: {}", character.name().value(), step, failure);
        }
    }

    private void createContext(int type) {
        if (type == ROLE_PLAY_CONTEXT && inGame) {
            resumeContext();
            return;
        }
        if (type != ROLE_PLAY_CONTEXT) {
            LOGGER.debug("Ignored game context {} (already in game: {})", type, inGame);
            return;
        }
        connection = new SessionPlayerConnection(sink, this::reload);
        useCases.merchants().closeStand(character.id());
        EnterGameResult result = useCases.enterGame().enterGame(character, connection, account.isGameMaster());
        switch (result) {
            case EnterGameResult.Entered entered -> {
                inGame = true;
                GameEntry entry = entered.entry();
                LOGGER.info("{} entered map {} at cell {}", character.name().value(), entry.map().id(),
                        entry.sheet().character().position().cellId());
                sink.send(new MapResponse.GameContextCreated(character.name().value()));
                sink.send(new CharacterResponse.Characteristics(InGameMapper.toSheet(entry.sheet())));
                sink.send(new MapResponse.MapData(entry.map().id(), entry.map().version(), entry.map().key()));
                sink.send(new FightFlagResponse.FightCount(0));
                if (useCases.fight().rejoin(character.id())) {
                    LOGGER.info("{} rejoined a fight", character.name().value());
                }
                useCases.manageInventory().welcomeByPets(character.id());
                auctions.tellNotices();
                useCases.houses().welcome(character.id());
                useCases.hunts().enterGame(character.id());
                useCases.manageContacts().announceArrival(character.id());
                useCases.guildParks().welcome(character.id());
                useCases.merchants().collectEarnings(character.id());
            }
            case EnterGameResult.MapNotFound missing -> {
                LOGGER.error("Map {} of {} does not exist: is the world imported?", missing.mapId(),
                        character.name().value());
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
        useCases.enterGame().resume(character.id()).ifPresentOrElse(entry -> {
            sink.send(new MapResponse.GameContextCreated(character.name().value()));
            sink.send(new CharacterResponse.Characteristics(InGameMapper.toSheet(entry.sheet())));
            sink.send(new CharacterResponse.LifeRegeneration(LIFE_REGENERATION_MILLIS));
            sink.send(new MapResponse.MapData(entry.map().id(), entry.map().version(), entry.map().key()));
            sink.send(new FightFlagResponse.FightCount(0));
        }, () -> LOGGER.debug("Game context of {} not recreated (in fight or gone)", character.name().value()));
    }

    private boolean fighting() {
        return useCases.fight().isFighting(character.id());
    }

    private void describeMap() {
        if (!inGame) {
            return;
        }
        if (fighting()) {
            useCases.fight().showFighters(character.id());
            sink.send(new MapResponse.MapLoaded());
            return;
        }
        // Une téléportation interrompt la marche sans que le client l'annonce.
        moving = false;
        List<ActorView> actors = new ArrayList<>(
                InGameMapper.toActors(useCases.describeMap().describeMapOf(character.id())));
        actors.addAll(merchants.merchantsAround());
        actors.addAll(taxCollectors.collectorsAround());
        actors.addAll(conquest.prismsAround());
        actors.addAll(mounts.mountsAround());
        sink.send(new MapResponse.ActorsAdded(actors));
        afterlife.describe();
        jointCrafts.describe();
        useCases.party().arrived(character.id());
        useCases.marriages().arrived(character.id());
        describeObjects();
        sink.send(new MapResponse.MapLoaded());
        sink.send(new FightFlagResponse.FightCount(useCases.fight().showFightsOnMap(character.id())));
        mounts.showPark();
        awaitedScenario.ifPresent(scenarioId -> sink.send(new MapResponse.ScenarioStarted(scenarioId)));
        awaitedScenario = OptionalInt.empty();
        List<GroundItem> groundItems = useCases.dropItems().itemsAround(character.id());
        if (!groundItems.isEmpty()) {
            sink.send(InGameMapper.toGroundItems(groundItems));
        }
        if (arriving) {
            arriving = false;
            if (useCases.enterGame().introduce(character.id())) {
                sink.send(new MapResponse.Introduction());
            }
        }
    }

    /** Maisons de la carte (pour le menu de leurs portes), puis objets du décor qui ne sont pas pleins. */
    private void describeObjects() {
        houses.showSigns();
        useCases.useInteractiveObject().passagesAround(character.id()).stream()
                .collect(Collectors.groupingBy(UseInteractiveObjectUseCase.Passage::open,
                        Collectors.mapping(UseInteractiveObjectUseCase.Passage::cellId, Collectors.toList())))
                .forEach((open, cells) -> sink.send(new MapResponse.PassagesChanged(cells, open)));
        List<UseInteractiveObjectUseCase.ObjectFrame> objects = useCases.useInteractiveObject()
                .objectsAround(character.id());
        if (!objects.isEmpty()) {
            sink.send(new MapResponse.InteractiveObjectFrames(objects.stream()
                    .map(frame -> new MapResponse.InteractiveObjectFrames.Frame(frame.cellId(),
                            frame.frame().frame(), frame.frame().usable()))
                    .toList()));
        }
    }

    private void speak(GameRequest.ChatMessage message) {
        if (!inGame) {
            return;
        }
        Optional<ChatCommandReply> commandReply = useCases.chatCommands().run(character.id(), message.text());
        if (commandReply.isPresent()) {
            showCommandReply(commandReply.get());
            return;
        }
        ChatChannel channel = InGameMapper.incomingChannel(message.channel());
        SpeakCommand command = channel == ChatChannel.PRIVATE
                ? SpeakCommand.whisper(character.id(), message.channel(), message.text(), message.attachments())
                : new SpeakCommand(character.id(), channel, message.text(), message.attachments());
        switch (useCases.speak().speak(command)) {
            case SpeakResult.Sent sent -> LOGGER.trace("{} listeners", sent.listeners());
            case SpeakResult.Whispered whispered -> {
                sink.send(new ChatResponse.ChatMessage(PRIVATE_ECHO,
                        whispered.recipient().id().value(), whispered.recipient().name().value(),
                        whispered.text().value(), whispered.attachments()));
                availability.remindWhenAway();
            }
            case SpeakResult.RecipientUnreachable away -> availability.explainUnreachable(away.name());
            case SpeakResult.RecipientNotFound notFound -> sink.send(new ChatResponse.RecipientOffline(notFound.name()));
            case SpeakResult.TooSoon early ->
                    sink.send(new ChatResponse.InfoMessage(FLOOD_MESSAGE_ID, String.valueOf(early.secondsLeft())));
            case SpeakResult.Repeated repeated ->
                    sink.send(new ChatResponse.InfoMessage(REPEATED_MESSAGE_ID, ""));
            case SpeakResult.Unavailable closed when channel == ChatChannel.ALIGNMENT -> allegiance.explainChannel();
            case SpeakResult result -> LOGGER.debug("Message of {} not sent: {}", character.name().value(), result);
        }
    }

    private void rollDice(GameRequest.DiceRollRequest dice) {
        RollDiceResult result = useCases.rollDice().rollDice(character.id(),
                InGameMapper.incomingChannel(dice.channel()), dice.count(), dice.faces());
        if (result instanceof RollDiceResult.Refused refused) {
            sink.send(new ChatResponse.DiceRefused(switch (refused.reason()) {
                case TOO_FEW_DICE -> "DICE_ERROR_MIN_DICES_COUNT";
                case TOO_MANY_DICE -> "DICE_ERROR_MAX_DICES_COUNT";
                case TOO_FEW_FACES -> "DICE_ERROR_MIN_FACES_COUNT";
                case TOO_MANY_FACES -> "DICE_ERROR_MAX_FACES_COUNT";
                case TOO_SOON -> "DICE_ERROR_RATE_LIMITED";
            }, refused.limit()));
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

    private void startDialog(int npcActorId) {
        if (taxCollectors.talkTo(npcActorId)) {
            return;
        }
        DialogStep step = useCases.talkToNpc().startDialog(character.id(), npcActorId);
        if (step instanceof DialogStep.Question) {
            sink.send(new DialogResponse.DialogOpened(npcActorId));
        }
        showDialogStep(step);
    }

    private void showDialogStep(DialogStep step) {
        switch (step) {
            case DialogStep.Question question -> sink.send(new DialogResponse.DialogQuestion(
                    question.questionId(), question.parameters(), question.answers()));
            case DialogStep.Ended ended -> sink.send(new DialogResponse.DialogClosed());
            case DialogStep.BankRequested bank -> {
                sink.send(new DialogResponse.DialogClosed());
                openBank();
            }
            case DialogStep.FightRequested fight -> {
                sink.send(new DialogResponse.DialogClosed());
                useCases.fight().fightMonsters(character.id(), fight.monsters());
            }
            case DialogStep.Teleported teleported -> {
                sink.send(new DialogResponse.DialogClosed());
                sendMapChange(teleported.destination().map());
            }
            case DialogStep.ScenarioRequested scenario -> {
                sink.send(new DialogResponse.DialogClosed());
                if (scenario.arrival().isPresent()) {
                    awaitedScenario = OptionalInt.of(scenario.scenarioId());
                    sendMapChange(scenario.arrival().get().map());
                } else {
                    sink.send(new MapResponse.ScenarioStarted(scenario.scenarioId()));
                }
            }
            case DialogStep.Refused refused -> {
                LOGGER.debug("Dialog of {} refused: {}", character.name().value(), refused.reason());
                sink.send(new DialogResponse.DialogRefused());
            }
        }
    }

    /** Coffre en banque : la consultation est payée avant que le coffre s'affiche. */
    private void openBank() {
        if (allegiance.refuses(Sanction.BANK)) {
            return;
        }
        switch (useCases.exchange().openBank(character.id())) {
            case BankOpening.Opened opened -> {
                if (opened.paid() > 0) {
                    sink.send(new ChatResponse.InfoMessage(BANK_PAID_MESSAGE_ID, String.valueOf(opened.paid())));
                }
                showStorage(opened.bank());
            }
            case BankOpening.TooExpensive expensive -> sink.send(new ChatResponse.InfoMessage(
                    BANK_TOO_EXPENSIVE_MESSAGE_ID, String.valueOf(expensive.cost())));
            case BankOpening.Refused refused ->
                    LOGGER.debug("Bank of {} refused: {}", character.name().value(), refused.reason());
        }
    }

    /** Le client envoie GA500 dès le clic : si le personnage marche encore, on attend qu'il arrive. */
    private void interact(GameRequest.Interaction interaction) {
        if (moving) {
            pendingInteraction = interaction;
            return;
        }
        if (!inGame) {
            return;
        }
        if (sanctionOn(interaction.skillId()).filter(allegiance::refuses).isPresent()) {
            return;
        }
        if (interaction.skillId() == USE_ZAAP_SKILL) {
            switch (useCases.useZaap().open(character.id())) {
                case UseZaapUseCase.Opened opened -> sink.send(new DialogResponse.ZaapList(opened.savedMapId(),
                        opened.destinations().stream()
                                .map(destination -> new DialogResponse.ZaapList.ZaapDestination(destination.mapId(),
                                        destination.cost()))
                                .toList()));
                case UseZaapUseCase.NoZaapHere none -> LOGGER.debug("No zaap on the map of {}",
                        character.name().value());
            }
        } else if (interaction.skillId() == USE_ZAAPI_SKILL) {
            useCases.useZaapi().open(character.id()).ifPresent(menu -> sink.send(new DialogResponse.ZaapiList(
                    menu.currentMapId(), menu.destinationMapIds(), menu.cost())));
        } else if (interaction.skillId() == OPEN_MOUNT_PARK_SKILL) {
            mounts.openPark();
        } else if (useCases.guildParks().handles(interaction.skillId())) {
            useCases.guildParks().use(character.id(), interaction.skillId());
        } else if (interaction.skillId() == SAVE_AT_ZAAP_SKILL) {
            saveAtZaap();
        } else if (useCases.houses().handles(interaction.skillId())) {
            useCases.houses().use(character.id(), interaction.cellId(), interaction.skillId());
        } else {
            useObject(interaction);
        }
    }

    /** Un coffre dans la fenêtre de la banque. */
    private void showStorage(Bank content) {
        sink.send(new ExchangeResponse.BankOpened());
        sink.send(new ExchangeResponse.StorageContent(content.items().items().stream()
                .map(InGameMapper::toItem).toList(), content.kamas().amount()));
    }

    /** Le déshonneur qui ferme ce service. */
    private static Optional<Sanction> sanctionOn(int skillId) {
        return switch (skillId) {
            case USE_ZAAP_SKILL -> Optional.of(Sanction.ZAAP);
            case USE_ZAAPI_SKILL -> Optional.of(Sanction.ZAAPI);
            case OPEN_MOUNT_PARK_SKILL -> Optional.of(Sanction.MOUNT_PARK);
            default -> Optional.empty();
        };
    }

    /** Puits, sources, statues, ressources et ateliers des métiers. */
    private void useObject(GameRequest.Interaction interaction) {
        show(useCases.useInteractiveObject().use(character.id(), interaction.cellId(), interaction.skillId()),
                interaction.cellId());
    }

    private void show(UseInteractiveObjectUseCase.InteractionResult result, int cellId) {
        switch (result) {
            case UseInteractiveObjectUseCase.Started started -> LOGGER.debug("{} uses the object on cell {}",
                    character.name().value(), cellId);
            case UseInteractiveObjectUseCase.WorkshopOpened workshop ->
                    sink.send(new JobResponse.WorkshopOpened(workshop.slots(), workshop.skillId()));
            case UseInteractiveObjectUseCase.CrafterBookOpened book ->
                    sink.send(new JointCraftResponse.CrafterBook(book.jobIds()));
            case UseInteractiveObjectUseCase.Healed healed -> LOGGER.debug("{} regenerated {} life points",
                    character.name().value(), healed.points());
            case UseInteractiveObjectUseCase.Teleported teleported -> {
                LOGGER.info("{} went to map {} through the object on cell {}", character.name().value(),
                        teleported.teleported().map().id(), cellId);
                sendMapChange(teleported.teleported().map(), teleported.cinematicId());
            }
            case UseInteractiveObjectUseCase.ChestOpened chest -> showStorage(chest.content());
            case UseInteractiveObjectUseCase.FightRequested fight ->
                    useCases.fight().fightMonsters(character.id(), List.of(fight.monster()));
            case UseInteractiveObjectUseCase.Refused refused -> {
                LOGGER.debug("Object on cell {} refused to {}: {}", cellId, character.name().value(),
                        refused.reason());
                switch (refused.reason()) {
                    case JOB_REQUIRED -> sink.send(new ChatResponse.InfoMessage(JOB_REQUIRED_MESSAGE_ID, ""));
                    case TOOL_REQUIRED -> sink.send(new ChatResponse.InfoMessage(TOOL_REQUIRED_MESSAGE_ID, ""));
                    case INCARNAM_CLOSED -> sink.send(new ChatResponse.InfoMessage(INCARNAM_CLOSED_MESSAGE_ID, ""));
                    default -> {
                        // Rien à dire au joueur : le client ne propose pas ces actions.
                    }
                }
            }
        }
    }

    /** Par la compétence du zaap ou par le bouton de la liste, que le client met alors à jour. */
    private void saveAtZaap() {
        useCases.useZaap().save(character.id()).ifPresent(mapId -> {
            sink.send(new DialogResponse.ZaapSaved(mapId));
            sink.send(new ChatResponse.InfoMessage(POSITION_SAVED_MESSAGE_ID, ""));
            sink.send(new MapResponse.TipShown(Tip.POSITION_SAVED));
        });
    }

    private void moveExchangeItem(GameRequest.ExchangeItemMove move) {
        if (jointCrafts.move(move)) {
            LOGGER.trace("Joint craft changed");
        } else if (mounts.moveItem(move)) {
            LOGGER.trace("Mount bag changed");
        } else if (move.added()) {
            useCases.exchange().offerItem(character.id(), move.itemId(), move.quantity());
        } else if (useCases.taxCollectors().withdrawItem(character.id(), move.itemId(), move.quantity())) {
            LOGGER.trace("Tax collector changed");
        } else if (!auctions.withdraw(move.itemId()) && !merchants.withdraw(move.itemId(), move.quantity())) {
            useCases.exchange().withdrawItem(character.id(), move.itemId(), move.quantity());
        }
    }

    private void travelByZaap(int mapId) {
        if (allegiance.refuses(Sanction.ZAAP)) {
            return;
        }
        useCases.useZaap().travel(character.id(), mapId).ifPresentOrElse(teleported -> {
            sink.send(new DialogResponse.ZaapClosed());
            LOGGER.info("{} took the zaap to map {}", character.name().value(), teleported.map().id());
            sendMapChange(teleported.map());
        }, () -> sink.send(new DialogResponse.ZaapRefused()));
    }

    private void travelByZaapi(int mapId) {
        if (allegiance.refuses(Sanction.ZAAPI)) {
            return;
        }
        useCases.useZaapi().travel(character.id(), mapId).ifPresentOrElse(teleported -> {
            sink.send(new DialogResponse.ZaapiClosed());
            LOGGER.info("{} took the zaapi to map {}", character.name().value(), teleported.map().id());
            sendMapChange(teleported.map());
        }, () -> sink.send(new DialogResponse.ZaapiRefused()));
    }

    /** GA;2 puis GDM : le client quitte sa carte et charge la nouvelle, puis demandera son contenu (GI). */
    private void sendMapChange(GameMap map) {
        sendMapChange(map, OptionalInt.empty());
    }

    private void sendMapChange(GameMap map, OptionalInt cinematicId) {
        sink.send(new MapResponse.MapChangeStarted(character.id().value(), cinematicId));
        sink.send(new MapResponse.MapData(map.id(), map.version(), map.key()));
        sink.send(new FightFlagResponse.FightCount(0));
    }

    private void sendServerTime() {
        ZonedDateTime now = ZonedDateTime.now();
        sink.send(new MapResponse.ServerDate(now.toLocalDate()));
        sink.send(new MapResponse.ServerTime(now.toInstant().toEpochMilli()
                + now.getOffset().getTotalSeconds() * 1000L));
    }

    /** Réponse à une commande « ! » du tchat : rien n'est diffusé aux autres joueurs. */
    private void showCommandReply(ChatCommandReply reply) {
        for (ChatCommandReply.Line line : reply.lines()) {
            sink.send(switch (line.target()) {
                case CHAT -> new ChatResponse.ServerNotice(line.text(), COMMAND_COLOR);
                case CONSOLE -> new ChatResponse.ConsoleMessage(InGameMapper.consoleType(ConsoleReply.Level.SUCCESS),
                        line.text());
            });
        }
        reply.teleported().ifPresent(teleported -> sendMapChange(teleported.map()));
    }

    private void runConsole(Supplier<ConsoleReply> command) {
        if (!inGame) {
            return;
        }
        ConsoleReply reply = command.get();
        for (ConsoleReply.ConsoleLine line : reply.lines()) {
            sink.send(new ChatResponse.ConsoleMessage(InGameMapper.consoleType(line.level()), line.text()));
        }
        reply.teleported().ifPresent(teleported -> {
            LOGGER.info("{} teleported to map {} cell {}", character.name().value(), teleported.map().id(),
                    teleported.cellId());
            sendMapChange(teleported.map());
        });
    }

    private void startMovement(GameRequest.MovementRequest request) {
        if (!inGame) {
            return;
        }
        if (fighting()) {
            boolean moved = InGameMapper.toSteps(request.path())
                    .map(steps -> useCases.fight().move(character.id(), steps))
                    .orElse(false);
            if (!moved) {
                sink.send(new MapResponse.ActionRefused());
            }
            return;
        }
        MovementResult result = InGameMapper.toSteps(request.path())
                .map(steps -> useCases.move().startMovement(character.id(), steps))
                .orElseGet(() -> new MovementResult.Refused("unknown direction"));
        if (result instanceof MovementResult.Overloaded) {
            LOGGER.debug("Movement of {} refused: overloaded", character.name().value());
            sink.send(new MapResponse.ActionRefused());
            sink.send(new ChatResponse.InfoMessage(OVERLOADED_MESSAGE_ID, ""));
        } else if (result instanceof MovementResult.Refused refused) {
            // Visible sans activer le mode debug : un trajet refusé laisse le personnage sur place.
            LOGGER.info("Movement of {} refused: {} (requested {})", character.name().value(), refused.reason(),
                    PathCodec.encode(request.path()));
            sink.send(new MapResponse.ActionRefused());
            if (!moving) {
                // Déjà devant ce qu'il a cliqué : rien à marcher.
                examine(targetOf(request));
            }
        } else {
            if (result instanceof MovementResult.Started started) {
                logShortenedPath(request, started.path());
            }
            moving = true;
            pendingInteraction = null;
            movementTarget = targetOf(request);
        }
    }

    /** Il est devant l'objet cliqué : celui qui fonde une guilde, un panneau ou un avis à lire, ou un objet à toucher. */
    private void examine(int cellId) {
        if (!useCases.guilds().openCreation(character.id(), cellId)
                && !useCases.documents().read(character.id(), cellId)) {
            show(useCases.useInteractiveObject().touch(character.id(), cellId), cellId);
        }
    }

    /** La cellule cliquée : le trajet s'arrête devant quand elle porte un objet. */
    private static int targetOf(GameRequest.MovementRequest request) {
        return request.path().getLast().cellId();
    }

    /**
     * Trace un trajet que le serveur a raccourci (obstacle, objet interactif) : le personnage s'arrête alors avant
     * la cellule visée par le client. Sert à diagnostiquer les personnages qui « butent ».
     */
    private void logShortenedPath(GameRequest.MovementRequest request, MovementPath accepted) {
        List<PathCodec.Segment> requested = request.path();
        int target = requested.getLast().cellId();
        if (accepted.destination() != target) {
            LOGGER.info("Movement of {} shortened: from cell {} towards {} stops on {} (requested {})",
                    character.name().value(), accepted.start(), target, accepted.destination(),
                    PathCodec.encode(requested));
        }
    }

    private void finishMovement() {
        if (inGame && fighting()) {
            useCases.fight().finishMove(character.id());
        } else if (inGame) {
            sendMovementOutcome(useCases.move().finishMovement(character.id()));
        }
    }

    private void sendMovementOutcome(MovementResult result) {
        moving = false;
        GameRequest.Interaction pending = pendingInteraction;
        pendingInteraction = null;
        switch (result) {
            case MovementResult.Arrived arrived -> {
                sink.send(new MapResponse.Acknowledged());
                afterlife.arrived();
                jointCrafts.arrived();
                refuseIfNeeded(useCases.dropItems().pickUp(character.id()));
                if (useCases.fight().engageMonsters(character.id())) {
                    LOGGER.info("{} attacked a monster group", character.name().value());
                } else if (pending != null) {
                    interact(pending);
                } else if (movementTarget != NO_CELL) {
                    examine(movementTarget);
                }
            }
            case MovementResult.ChangedMap changed -> {
                LOGGER.info("{} went to map {} cell {}", character.name().value(), changed.map().id(),
                        changed.cellId());
                sendMapChange(changed.map());
            }
            default -> LOGGER.debug("Movement outcome ignored: {}", result);
        }
    }

    /** « 127.0.0.1:52344 » devient « 127.0.0.1 ». */
    private static String hostOf(String remoteAddress) {
        int separator = remoteAddress.lastIndexOf(':');
        return separator > 0 ? remoteAddress.substring(0, separator) : remoteAddress;
    }
}
