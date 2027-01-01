package fr.emu129.network.game;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.OptionalLong;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import fr.emu129.application.port.in.achievement.AchievementOverview;
import fr.emu129.application.port.in.achievement.AchievementsUseCase;
import fr.emu129.application.port.in.admin.AdminConsoleUseCase;
import fr.emu129.application.port.in.admin.ConsoleReply.ConsoleLine;
import fr.emu129.application.port.in.admin.ConsoleReply;
import fr.emu129.application.port.in.character.AfterlifeUseCase;
import fr.emu129.application.port.in.character.ChooseTitleUseCase;
import fr.emu129.application.port.in.character.CreateCharacterResult;
import fr.emu129.application.port.in.character.DeleteCharacterResult;
import fr.emu129.application.port.in.character.ProgressCharacterUseCase;
import fr.emu129.application.port.in.character.SelectedCharacter;
import fr.emu129.application.port.in.character.ShowWingsUseCase;
import fr.emu129.application.port.in.character.SpellBoostResult;
import fr.emu129.application.port.in.chat.ChatCommandReply;
import fr.emu129.application.port.in.exchange.BankOpening;
import fr.emu129.application.port.in.exchange.ExchangeUseCase;
import fr.emu129.application.port.in.exchange.MerchantUseCase;
import fr.emu129.application.port.in.exchange.ShopOpening;
import fr.emu129.application.port.in.exchange.WorkshopOpening;
import fr.emu129.application.port.in.fight.FightUseCase;
import fr.emu129.application.port.in.fight.WatchFightUseCase;
import fr.emu129.application.port.in.game.EnterGameResult;
import fr.emu129.application.port.in.game.EnterGameUseCase;
import fr.emu129.application.port.in.game.GameEntry;
import fr.emu129.application.port.in.game.MapContents;
import fr.emu129.application.port.in.game.MoveUseCase;
import fr.emu129.application.port.in.game.MovementResult;
import fr.emu129.application.port.in.game.RollDiceResult;
import fr.emu129.application.port.in.game.SpeakCommand;
import fr.emu129.application.port.in.game.SpeakResult;
import fr.emu129.application.port.in.game.TeleportResult;
import fr.emu129.application.port.in.item.InventoryResult;
import fr.emu129.application.port.in.item.ManageEquipmentSetsUseCase;
import fr.emu129.application.port.in.item.ManageInventoryUseCase;
import fr.emu129.application.port.in.item.ManageItemShortcutsUseCase;
import fr.emu129.application.port.in.item.ManageLivingItemsUseCase;
import fr.emu129.application.port.in.mount.MountUseCase;
import fr.emu129.application.port.in.npc.DialogStep;
import fr.emu129.application.port.in.npc.TalkToNpcUseCase;
import fr.emu129.application.port.in.quest.QuestJournalEntry;
import fr.emu129.application.port.in.quest.QuestJournalPage;
import fr.emu129.application.port.in.quest.QuestJournalUseCase;
import fr.emu129.application.port.in.social.AddContactResult;
import fr.emu129.application.port.in.social.Contact;
import fr.emu129.application.port.in.social.ExpressUseCase;
import fr.emu129.application.port.in.social.ManageContactsUseCase;
import fr.emu129.application.port.in.social.MarriageUseCase;
import fr.emu129.application.port.in.social.PartyUseCase;
import fr.emu129.application.port.in.world.UseInteractiveObjectUseCase;
import fr.emu129.application.port.in.world.UseZaapUseCase;
import fr.emu129.application.port.in.world.UseZaapiUseCase;
import fr.emu129.application.port.out.AllegianceNotification;
import fr.emu129.application.port.out.CharacterNotification;
import fr.emu129.application.port.out.ChatNotification;
import fr.emu129.application.port.out.ExchangeNotification;
import fr.emu129.application.port.out.ExtensionNotification;
import fr.emu129.application.port.out.FightFlagNotification;
import fr.emu129.application.port.out.FightNotification;
import fr.emu129.application.port.out.GuildEvent;
import fr.emu129.application.port.out.ItemNotification;
import fr.emu129.application.port.out.JobNotification;
import fr.emu129.application.port.out.MapNotification;
import fr.emu129.application.port.out.MountMessage;
import fr.emu129.application.port.out.MountNotice;
import fr.emu129.application.port.out.ParkSign;
import fr.emu129.application.port.out.ParkedMount;
import fr.emu129.application.port.out.PartyNotification;
import fr.emu129.application.port.out.PlayerConnection;
import fr.emu129.application.port.out.QuestNotification;
import fr.emu129.domain.account.Account;
import fr.emu129.domain.account.AccountConnection;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.account.PasswordHash;
import fr.emu129.domain.account.SecretChallenge;
import fr.emu129.domain.account.Username;
import fr.emu129.domain.account.VipMembership;
import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.alignment.Allegiance;
import fr.emu129.domain.bank.Bank;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.CharacterSheet;
import fr.emu129.domain.character.Characteristic;
import fr.emu129.domain.character.Characteristics;
import fr.emu129.domain.character.Colors;
import fr.emu129.domain.character.Gender;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.Level;
import fr.emu129.domain.character.LifeState;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Progress;
import fr.emu129.domain.character.SpellSlot;
import fr.emu129.domain.character.Spellbook;
import fr.emu129.domain.character.Title;
import fr.emu129.domain.chat.ChatChannel;
import fr.emu129.domain.chat.ChatText;
import fr.emu129.domain.chat.Dice;
import fr.emu129.domain.fight.ArrangedFight;
import fr.emu129.domain.fight.Buff;
import fr.emu129.domain.fight.Combatant;
import fr.emu129.domain.fight.Element;
import fr.emu129.domain.fight.FightPlaces;
import fr.emu129.domain.fight.FightTeam;
import fr.emu129.domain.fight.FightType;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.fight.FighterStats;
import fr.emu129.domain.fight.SpellCasting;
import fr.emu129.domain.fight.Statistic;
import fr.emu129.domain.fight.TeamOption;
import fr.emu129.domain.fight.Weapon;
import fr.emu129.domain.guild.GuildEstate;
import fr.emu129.domain.item.Accessories;
import fr.emu129.domain.item.EquipmentSet;
import fr.emu129.domain.item.EquipmentSlot;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemId;
import fr.emu129.domain.item.ItemShortcut;
import fr.emu129.domain.item.ItemSuperType;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.job.Forgemagic;
import fr.emu129.domain.monster.MonsterGroup;
import fr.emu129.domain.monster.MonsterTemplate;
import fr.emu129.domain.monster.Resistances;
import fr.emu129.domain.monster.SummonedMonster;
import fr.emu129.domain.mount.Ancestry;
import fr.emu129.domain.mount.Breeding;
import fr.emu129.domain.mount.BreedingItem;
import fr.emu129.domain.mount.BreedingItemKind;
import fr.emu129.domain.mount.ExperienceShare;
import fr.emu129.domain.mount.LaidObject;
import fr.emu129.domain.mount.Mount;
import fr.emu129.domain.mount.MountBag;
import fr.emu129.domain.mount.MountGauges;
import fr.emu129.domain.mount.MountId;
import fr.emu129.domain.mount.MountLook;
import fr.emu129.domain.mount.MountModel;
import fr.emu129.domain.mount.MountParent;
import fr.emu129.domain.mount.MountPark;
import fr.emu129.domain.mount.MountPlace;
import fr.emu129.domain.mount.MountSheet;
import fr.emu129.domain.mount.MountStorageCounts;
import fr.emu129.domain.npc.Npc;
import fr.emu129.domain.npc.NpcTemplate;
import fr.emu129.domain.scene.MapActor;
import fr.emu129.domain.scene.MapPopulation;
import fr.emu129.domain.social.ContactKind;
import fr.emu129.domain.social.ContactNote;
import fr.emu129.domain.social.Emotes;
import fr.emu129.domain.spell.AreaOfEffect;
import fr.emu129.domain.spell.SpellAnimation;
import fr.emu129.domain.spell.SpellEffect;
import fr.emu129.domain.world.GameMap;
import fr.emu129.domain.world.InteractiveObjectFrame;
import fr.emu129.domain.world.MapCoordinates;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.domain.world.MovementPath;
import fr.emu129.domain.world.Orientation;
import fr.emu129.domain.world.PathStep;
import fr.emu129.domain.world.ReadableDocument;
import fr.emu129.network.account.ConnectionRegistry;
import fr.emu129.network.transport.RecordingSink;
import fr.emu129.protocol.outgoing.MountResponse;

class GameSessionTest {

    private static final Account ADMIN = new Account(new AccountId(1), new Username("admin"), new PasswordHash("x"),
            "Admin", new SecretChallenge("", ""), 0, false);
    private static final PlayerCharacter CRA = new PlayerCharacter(new CharacterId(9), ADMIN.id(),
            new CharacterName("Archer"), Breed.CRA, Gender.MALE, new Level(1), new Progress(0, 0, 0),
            Colors.DEFAULT, Kamas.ZERO, new MapPosition(7411, 311));
    private static final GameMap ASTRUB = new GameMap(7411, "0711291819", "6b6579", 15, 17,
            new MapCoordinates(4, -19, 440), "");

    private static final GameMap NEXT_MAP = new GameMap(7412, "0711291819", "", 15, 17, MapCoordinates.UNKNOWN, "");

    private final RecordingSink sink = new RecordingSink();
    private final List<String> recordedAddresses = new ArrayList<>();
    private Optional<AccountConnection> previousConnection = Optional.empty();
    private SpeakResult speech = new SpeakResult.Sent(1);
    private VipMembership vipMembership = VipMembership.NONE;
    private Optional<String> perkRefusal = Optional.empty();
    private int restedEnergy;
    private int restedLife;
    private CreateCharacterResult creation = new CreateCharacterResult.AccountFull();
    private DeleteCharacterResult deletion = new DeleteCharacterResult.NotFound();
    private final List<Long> deletedIds = new ArrayList<>();
    private final ConnectionRegistry connections = new ConnectionRegistry("game");
    private final List<SpeakCommand> spoken = new ArrayList<>();
    private final List<CharacterId> left = new ArrayList<>();
    private final List<String> livingItemRequests = new ArrayList<>();
    private final List<String> itemTargets = new ArrayList<>();
    private int wornTitle;
    private Optional<EquipmentSet> equipmentSet = Optional.empty();
    private final Map<Integer, ItemShortcut> itemShortcuts = new TreeMap<>();
    private final FakeGroundItems groundItems = new FakeGroundItems();
    private final FakeHouses houses = new FakeHouses();
    private final FakeMarriages marriages = new FakeMarriages();
    private final FakeMerchants merchants = new FakeMerchants();
    private final FakeMountBags mountBags = new FakeMountBags();
    /** Un déplacement finit sur la carte, au lieu d'en changer. */
    private boolean staysOnMap;
    private final FakeDocuments documents = new FakeDocuments();
    private final FakeFightsToWatch fightsToWatch = new FakeFightsToWatch();
    private PlayerConnection connection;
    private boolean newcomer;
    private Inventory inventory = Inventory.EMPTY;
    private final List<String> exchanges = new ArrayList<>();
    private BankOpening bankOpening = new BankOpening.TooExpensive(3);
    private final List<String> progression = new ArrayList<>();
    private final List<String> fightCalls = new ArrayList<>();
    private boolean fightLeaveFails;
    private final List<String> extensionPackets = new ArrayList<>();
    private final List<String> partyCalls = new ArrayList<>();
    private final List<String> notes = new ArrayList<>();
    private final List<String> objectCalls = new ArrayList<>();
    private final FakeMountUseCase mounts = new FakeMountUseCase();
    private final FakeGuildParks guildParks = new FakeGuildParks();
    private final FakeGuildHouses guildHouses = new FakeGuildHouses();
    private boolean inFight;
    private Allegiance allegiance = Allegiance.NEUTRAL;
    private static final Spellbook SPELLS = new Spellbook(List.of(new SpellSlot(161, 1, 1), new SpellSlot(169, 1, 2),
            new SpellSlot(164, 1, 3)));
    private static final ItemTemplate BREAD = new ItemTemplate(2025, "Pain", 33, ItemSuperType.FOOD, 1, 1, 10,
            List.of());

    private GameSession session(Optional<PlayerCharacter> selectable, boolean mapExists) {
        return session(sink, selectable, mapExists);
    }

    private EnterGameUseCase arrival(boolean mapExists) {
        return new EnterGameUseCase() {
            @Override
            public EnterGameResult enterGame(PlayerCharacter character, PlayerConnection playerConnection,
                                             boolean gameMaster) {
                connection = playerConnection;
                return mapExists
                        ? new EnterGameResult.Entered(new GameEntry(new CharacterSheet(character,
                                Characteristics.of(character), 0, 110), ASTRUB, inventory))
                        : new EnterGameResult.MapNotFound(7411);
            }

            @Override
            public boolean introduce(CharacterId characterId) {
                return newcomer;
            }
        };
    }

    private GameSession session(RecordingSink target, Optional<PlayerCharacter> selectable, boolean mapExists) {
        return new GameSession(target, new GameSettings(1, 1000, "Bienvenue !", "00ff00", true,
                Clock.systemUTC()), new GameUseCases(
                ticket -> ticket.value().equals("good") ? Optional.of(ADMIN) : Optional.empty(),
                accountId -> List.of(),
                command -> creation,
                command -> {
                    deletedIds.add(command.characterId().value());
                    return deletion;
                },
                (accountId, characterId) -> selectable.map(character -> new SelectedCharacter(character, inventory,
                        Characteristics.of(character, inventory.equipmentStats()), SPELLS,
                        List.of(), OptionalInt.empty(), restedEnergy, restedLife)),
                () -> new CharacterName("Random"),
                arrival(mapExists),
                characterId -> new MapContents(List.of(new MapActor(CRA, Orientation.DEFAULT)), new MapPopulation(
                        List.of(new Npc(-1, new NpcTemplate(772, "Garde", 9048, 100, 100, 0, -1, -1, -1, "0,0,0,0", -1, 0, -1),
                                262, Orientation.SOUTH_EAST)),
                        List.of(new MonsterGroup(-2, 200, Orientation.SOUTH_WEST, List.of(new MonsterGroup.Member(
                                new MonsterTemplate(31, "Larve Bleue", 1563, "-1,-1,-1", List.of(2)), 2)))))),
                left::add,
                command -> {
                    spoken.add(command);
                    return speech;
                },
                (roller, channel, count, faces) -> new RollDiceResult.Refused(RollDiceResult.Reason.TOO_SOON, 2),
                new MoveUseCase() {
                    @Override
                    public MovementResult startMovement(CharacterId characterId, List<PathStep> requestedPath) {
                        if (requestedPath.getLast().cellId() == 0) {
                            return new MovementResult.Refused("test");
                        }
                        if (requestedPath.getLast().cellId() == 1) {
                            return new MovementResult.Overloaded(1001, 1000);
                        }
                        MovementPath path = new MovementPath(311, requestedPath);
                        connection.notify(new MapNotification.PlayerMoving(characterId, path));
                        return new MovementResult.Started(path);
                    }

                    @Override
                    public MovementResult finishMovement(CharacterId characterId) {
                        return staysOnMap ? new MovementResult.Arrived(337) : new MovementResult.ChangedMap(NEXT_MAP, 36);
                    }

                    @Override
                    public MovementResult interruptMovement(CharacterId characterId, int reachedCellId) {
                        return new MovementResult.Arrived(reachedCellId);
                    }
                },
                new AdminConsoleUseCase() {
                    @Override
                    public ConsoleReply execute(CharacterId gameMaster, String commandLine) {
                        return commandLine.startsWith("TP")
                                ? new ConsoleReply(List.of(ConsoleLine.success("Téléporté.")),
                                        Optional.of(new TeleportResult.Teleported(NEXT_MAP, 200)))
                                : ConsoleReply.of(ConsoleLine.error("Commande inconnue : " + commandLine));
                    }

                    @Override
                    public ConsoleReply teleportOnWorldMap(CharacterId gameMaster, int x, int y) {
                        return execute(gameMaster, "TP");
                    }
                },
                new TalkToNpcUseCase() {
                    @Override
                    public DialogStep startDialog(CharacterId characterId, int npcActorId) {
                        return npcActorId == -1 ? new DialogStep.Question(-1, 1, List.of("Archer"), List.of(11, 12))
                                : new DialogStep.Refused("mute");
                    }

                    @Override
                    public DialogStep answer(CharacterId characterId, int questionId, int answerId) {
                        if (answerId == 13) {
                            return new DialogStep.BankRequested();
                        }
                        if (answerId == 14) {
                            return new DialogStep.FightRequested(List.of(new SummonedMonster(1002, 2)));
                        }
                        return answerId == 11 ? new DialogStep.Ended()
                                : new DialogStep.Teleported(new TeleportResult.Teleported(NEXT_MAP, 100));
                    }

                    @Override
                    public void leaveDialog(CharacterId characterId) {
                        spoken.clear();
                    }
                },
                new UseZaapUseCase() {
                    @Override
                    public ZaapMenu open(CharacterId characterId) {
                        return new Opened(7411, List.of(new Destination(7411, 0), new Destination(7412, 0)));
                    }

                    @Override
                    public ZaapMenu openAnywhere(CharacterId characterId) {
                        return perkRefusal.<ZaapMenu>map(Refused::new)
                                .orElseGet(() -> new Opened(7411, List.of(new Destination(7411, 20))));
                    }

                    @Override
                    public Optional<TeleportResult.Teleported> travel(CharacterId characterId, int mapId) {
                        return mapId == 7412 ? Optional.of(new TeleportResult.Teleported(NEXT_MAP, 300))
                                : Optional.empty();
                    }

                    @Override
                    public Optional<Integer> save(CharacterId characterId) {
                        return Optional.of(7411);
                    }
                },
                new UseInteractiveObjectUseCase() {
                    @Override
                    public InteractionResult use(CharacterId characterId, int cellId, int skillId) {
                        objectCalls.add(cellId + ";" + skillId);
                        return switch (skillId) {
                            case 102 -> {
                                connection.notify(new MapNotification.InteractiveObjectUsed(characterId, cellId,
                                        1500, 4));
                                connection.notify(new MapNotification.InteractiveObjectChanged(cellId,
                                        InteractiveObjectFrame.EMPTYING, false));
                                yield new Started(1500);
                            }
                            case 185 -> new Teleported(new TeleportResult.Teleported(NEXT_MAP, 150));
                            case 6 -> new Refused(Reason.JOB_REQUIRED);
                            default -> new Refused(Reason.NOT_SUPPORTED);
                        };
                    }

                    @Override
                    public InteractionResult touch(CharacterId characterId, int cellId) {
                        objectCalls.add("touch " + cellId);
                        return new Refused(Reason.NO_SUCH_OBJECT);
                    }

                    @Override
                    public List<Passage> passagesAround(CharacterId characterId) {
                        return List.of();
                    }

                    @Override
                    public List<ObjectFrame> objectsAround(CharacterId characterId) {
                        return List.of(new ObjectFrame(301, InteractiveObjectFrame.EMPTY));
                    }
                },
                new ManageContactsUseCase() {
                    @Override
                    public List<Contact> list(CharacterId characterId, ContactKind kind) {
                        return kind == ContactKind.FRIEND
                                ? List.of(new Contact("Bobby", new ContactNote("mon ami"), Optional.of(CRA), true, true),
                                        new Contact("Absent", ContactNote.NONE, Optional.empty(), false, false))
                                : List.of();
                    }

                    @Override
                    public AddContactResult add(CharacterId characterId, ContactKind kind, String name) {
                        return name.equals("%Bob") ? new AddContactResult.Added(new Contact("Bobby", ContactNote.NONE,
                                Optional.of(CRA), false, true)) : new AddContactResult.NotFound();
                    }

                    @Override
                    public boolean remove(CharacterId characterId, ContactKind kind, String name) {
                        return name.equals("Bobby");
                    }

                    @Override
                    public void writeNote(CharacterId characterId, ContactKind kind, String accountNickname,
                                          String note) {
                        notes.add(kind + " " + accountNickname + " " + note);
                    }

                    @Override
                    public void announceArrival(CharacterId characterId) {
                    }

                    @Override
                    public boolean wantsFriendAlerts(AccountId accountId) {
                        return true;
                    }

                    @Override
                    public void changeFriendAlerts(CharacterId characterId, boolean wanted) {
                        notes.add("alerts " + wanted);
                    }
                },
                new ExpressUseCase() {
                    @Override
                    public Emotes emotesOf(CharacterId characterId) {
                        return Emotes.STARTING;
                    }

                    @Override
                    public boolean useEmote(CharacterId characterId, int emoteId) {
                        if (emoteId != 1) {
                            return false;
                        }
                        connection.notify(new ChatNotification.EmotePlayed(characterId, OptionalInt.of(1)));
                        return true;
                    }

                    @Override
                    public void showSmiley(CharacterId characterId, int smileyId) {
                        connection.notify(new ChatNotification.SmileyShown(characterId, smileyId));
                    }

                    @Override
                    public void turn(CharacterId characterId, int direction) {
                        connection.notify(new MapNotification.DirectionChanged(characterId,
                                Orientation.fromId(direction).orElseThrow()));
                    }
                },
                new ManageInventoryUseCase() {
                    @Override
                    public void welcomeByPets(CharacterId characterId) {
                    }

                    @Override
                    public InventoryResult moveItem(CharacterId characterId, long itemId, int position) {
                        if (itemId == 99) {
                            return new InventoryResult.Refused(InventoryResult.Reason.LEVEL_TOO_LOW);
                        }
                        if (itemId == 98) {
                            return new InventoryResult.Refused(InventoryResult.Reason.CONDITIONS_NOT_MET);
                        }
                        connection.notify(new ItemNotification.ItemMoved(new ItemId(itemId),
                                EquipmentSlot.fromPosition(position)));
                        return new InventoryResult.Done();
                    }

                    @Override
                    public InventoryResult useItems(CharacterId characterId, long itemId, OptionalLong targetId,
                                                    OptionalInt cellId, int quantity) {
                        exchanges.add("use " + itemId + "x" + quantity);
                        return useItem(characterId, itemId, targetId, cellId);
                    }

                    @Override
                    public InventoryResult markFavorite(CharacterId characterId, long itemId, boolean favorite) {
                        exchanges.add("favorite " + itemId + ' ' + favorite);
                        return new InventoryResult.Done();
                    }

                    @Override
                    public InventoryResult destroyItem(CharacterId characterId, long itemId, int quantity) {
                        if (itemId == 97) {
                            return new InventoryResult.Refused(InventoryResult.Reason.FAVORITE_ITEM);
                        }
                        return new InventoryResult.Refused(InventoryResult.Reason.UNKNOWN_ITEM);
                    }

                    @Override
                    public InventoryResult useItem(CharacterId characterId, long itemId, OptionalLong targetId,
                                                   OptionalInt cellId) {
                        targetId.ifPresent(target -> itemTargets.add(itemId + " on " + target));
                        if (itemId == 66 && cellId.isPresent()) {
                            connection.notify(new MapNotification.FireworkLaunched(characterId, cellId.getAsInt(),
                                    2900, 2));
                            return new InventoryResult.Done();
                        }
                        if (itemId != 77) {
                            return new InventoryResult.Refused(InventoryResult.Reason.NOT_USABLE);
                        }
                        connection.notify(new CharacterNotification.LifeRestored(10));
                        return new InventoryResult.Done();
                    }
                },
                groundItems,
                new ManageLivingItemsUseCase() {
                    @Override
                    public InventoryResult feed(CharacterId characterId, long itemId, long foodId) {
                        livingItemRequests.add("feed " + itemId + " " + foodId);
                        return new InventoryResult.Refused(InventoryResult.Reason.LIVING_ITEM_NOT_HUNGRY);
                    }

                    @Override
                    public InventoryResult dissociate(CharacterId characterId, long itemId) {
                        livingItemRequests.add("dissociate " + itemId);
                        return new InventoryResult.Done();
                    }

                    @Override
                    public InventoryResult changeSkin(CharacterId characterId, long itemId, int skin) {
                        livingItemRequests.add("skin " + itemId + " " + skin);
                        return new InventoryResult.Done();
                    }
                },
                new ExchangeUseCase() {
                    @Override
                    public ShopOpening openShop(CharacterId characterId, int npcActorId) {
                        return npcActorId == -1
                                ? new ShopOpening.Opened(-1, Stream.of(BREAD, new ItemTemplate(8243, "Coiffe du Bouftou",
                                        16, ItemSuperType.HAT, 1, 5, 300, List.of(new ItemEffect(125, 1, 30))))
                                        .map(ShopOpening.Offer::inKamas).toList())
                                : new ShopOpening.Refused("no shop");
                    }

                    @Override
                    public void showOgrines(CharacterId characterId) {
                        exchanges.add("ogrines");
                    }

                    @Override
                    public boolean buy(CharacterId characterId, int templateId, int quantity) {
                        exchanges.add("buy " + templateId + "x" + quantity);
                        return templateId == BREAD.id();
                    }

                    @Override
                    public boolean sell(CharacterId characterId, long itemId, int quantity) {
                        exchanges.add("sell " + itemId + "x" + quantity);
                        return itemId == 12;
                    }

                    @Override
                    public boolean openBarter(CharacterId characterId, int npcActorId) {
                        exchanges.add("barter with " + npcActorId);
                        return npcActorId == -2;
                    }

                    @Override
                    public boolean openKennel(CharacterId characterId, int npcActorId) {
                        return false;
                    }

                    @Override
                    public boolean openPetResurrection(CharacterId characterId, int npcActorId) {
                        return false;
                    }

                    @Override
                    public BankOpening openBank(CharacterId characterId) {
                        return bankOpening;
                    }

                    @Override
                    public TradeRequest requestTrade(CharacterId characterId, long targetId) {
                        if (targetId == 4) {
                            connection.notify(new ExchangeNotification.TradeRequested(characterId, new CharacterId(4)));
                            return TradeRequest.SENT;
                        }
                        return targetId == 5 ? TradeRequest.BUSY : TradeRequest.UNKNOWN_TARGET;
                    }

                    @Override
                    public void acceptTrade(CharacterId characterId) {
                        connection.notify(new ExchangeNotification.TradeOpened());
                    }

                    @Override
                    public WorkshopOpening openWorkshop(CharacterId characterId, int skillId) {
                        return new WorkshopOpening.Opened(skillId, 2);
                    }

                    @Override
                    public boolean openCrafterBook(CharacterId characterId) {
                        return false;
                    }

                    @Override
                    public void repeatCraft(CharacterId characterId, int times) {
                        exchanges.add("repeat " + times);
                    }

                    @Override
                    public void setCraftQuantity(CharacterId characterId, int quantity) {
                        exchanges.add("quantity " + quantity);
                    }

                    @Override
                    public void stopCraft(CharacterId characterId) {
                        exchanges.add("stop");
                    }

                    @Override
                    public void replayCraft(CharacterId characterId) {
                        exchanges.add("replay");
                    }

                    @Override
                    public void offerItem(CharacterId characterId, long itemId, int quantity) {
                        exchanges.add("offer " + itemId + "x" + quantity);
                    }

                    @Override
                    public void transferAll(CharacterId characterId, boolean onlyStored, Set<Long> itemIds) {
                        exchanges.add("transfer " + (onlyStored ? "stored " : "all ") + itemIds);
                    }

                    @Override
                    public void withdrawItem(CharacterId characterId, long itemId, int quantity) {
                        exchanges.add("withdraw " + itemId + "x" + quantity);
                    }

                    @Override
                    public void offerKamas(CharacterId characterId, long amount) {
                        exchanges.add("kamas " + amount);
                    }

                    @Override
                    public void toggleReady(CharacterId characterId) {
                        connection.notify(new ExchangeNotification.TradeReadinessChanged(characterId, true));
                    }

                    @Override
                    public void leave(CharacterId characterId) {
                        exchanges.add("leave");
                        if (connection != null) {
                            connection.notify(new ExchangeNotification.ExchangeClosed(false));
                        }
                    }
                },
                new ProgressCharacterUseCase() {
                    @Override
                    public boolean boostCharacteristic(CharacterId characterId, Characteristic characteristic) {
                        progression.add("boost " + characteristic);
                        return true;
                    }

                    @Override
                    public boolean boostCharacteristic(CharacterId characterId, Characteristic characteristic,
                            int times) {
                        progression.add("boost " + characteristic + " " + times + " times");
                        return true;
                    }

                    @Override
                    public boolean isExperienceLocked(CharacterId characterId) {
                        return progression.contains("experience lock true");
                    }

                    @Override
                    public void lockExperience(CharacterId characterId, boolean locked) {
                        progression.add("experience lock " + locked);
                    }

                    @Override
                    public SpellBoostResult boostSpell(CharacterId characterId, int spellId) {
                        return spellId == 161 ? new SpellBoostResult.Boosted(161, 2)
                                : new SpellBoostResult.Refused("test");
                    }

                    @Override
                    public void moveSpell(CharacterId characterId, int spellId, int position) {
                        progression.add("move " + spellId + " to " + position);
                    }

                    @Override
                    public boolean removeSpellFromBar(CharacterId characterId, int position) {
                        progression.add("clear cell " + position);
                        return position == 5;
                    }
                },
                new FightUseCase() {
                    @Override
                    public boolean engageMonsters(CharacterId characterId) {
                        fightCalls.add("engage");
                        return false;
                    }

                    @Override
                    public boolean fightMonsters(CharacterId characterId, ArrangedFight arranged) {
                        arranged.monsters().forEach(monster -> fightCalls.add(
                                "monster " + monster.monsterId() + " grade " + monster.grade()));
                        return true;
                    }

                    @Override
                    public boolean isFighting(CharacterId characterId) {
                        return inFight;
                    }

                    @Override
                    public Joining joinFight(CharacterId characterId, int fightId, long teamId) {
                        fightCalls.add("join " + fightId + " " + teamId);
                        return teamId == 0 ? Joining.TEAM_CLOSED : teamId == 1 ? Joining.TEAM_FULL : Joining.REFUSED;
                    }

                    @Override
                    public void toggleTeamOption(CharacterId characterId, TeamOption option) {
                        fightCalls.add("option " + option);
                    }

                    @Override
                    public void showCell(CharacterId characterId, int cellId) {
                        fightCalls.add("cell " + cellId);
                    }

                    @Override
                    public void showChallengeTarget(CharacterId characterId, int challengeNumber) {
                        fightCalls.add("target of " + challengeNumber);
                    }

                    @Override
                    public int showFightsOnMap(CharacterId characterId) {
                        return 0;
                    }

                    @Override
                    public boolean challenge(CharacterId characterId, CharacterId targetId) {
                        fightCalls.add("challenge " + targetId.value());
                        return targetId.value() != 0;
                    }

                    @Override
                    public void answerChallenge(CharacterId characterId, CharacterId otherId, boolean accept) {
                        fightCalls.add((accept ? "accept " : "refuse ") + otherId.value());
                    }

                    @Override
                    public boolean aggress(CharacterId characterId, CharacterId targetId) {
                        fightCalls.add("aggress " + targetId.value());
                        return true;
                    }

                    @Override
                    public void changePlace(CharacterId characterId, int cellId) {
                        fightCalls.add("place " + cellId);
                    }

                    @Override
                    public void setReady(CharacterId characterId, boolean ready) {
                        fightCalls.add("ready " + ready);
                    }

                    @Override
                    public boolean move(CharacterId characterId, List<PathStep> path) {
                        fightCalls.add("move " + path.getLast().cellId());
                        return path.getLast().cellId() != 0;
                    }

                    @Override
                    public boolean castSpell(CharacterId characterId, int spellId, int cellId) {
                        fightCalls.add("cast " + spellId + " on " + cellId);
                        return cellId != 0;
                    }

                    @Override
                    public boolean attackWithWeapon(CharacterId characterId, int cellId) {
                        fightCalls.add("weapon on " + cellId);
                        return cellId != 0;
                    }

                    @Override
                    public void finishMove(CharacterId characterId) {
                        fightCalls.add("moved");
                    }

                    @Override
                    public void passTurn(CharacterId characterId) {
                        fightCalls.add("pass");
                    }

                    @Override
                    public void expel(CharacterId leaderId, long fighterId) {
                        fightCalls.add("expel " + fighterId);
                    }

                    @Override
                    public void flee(CharacterId characterId) {
                        fightCalls.add("flee");
                    }

                    @Override
                    public void showFighters(CharacterId characterId) {
                        fightCalls.add("show");
                    }

                    @Override
                    public void disconnect(CharacterId characterId) {
                        fightCalls.add("disconnect");
                        if (fightLeaveFails) {
                            throw new IllegalStateException("Simulated failure");
                        }
                    }

                    @Override
                    public boolean rejoin(CharacterId characterId) {
                        fightCalls.add("rejoin");
                        return false;
                    }
                },
                new PartyUseCase() {
                    @Override
                    public Invitation invite(CharacterId inviterId, String invitedName) {
                        partyCalls.add("invite " + invitedName);
                        return invitedName.equals("Absent") ? Invitation.NOT_FOUND : Invitation.SENT;
                    }

                    @Override
                    public void accept(CharacterId invitedId) {
                        partyCalls.add("accept");
                    }

                    @Override
                    public void refuse(CharacterId characterId) {
                        partyCalls.add("refuse");
                    }

                    @Override
                    public void leave(CharacterId characterId) {
                        partyCalls.add("leave");
                    }

                    @Override
                    public boolean kick(CharacterId leaderId, CharacterId memberId) {
                        partyCalls.add("kick " + memberId.value());
                        return false;
                    }

                    @Override
                    public boolean promote(CharacterId leaderId, CharacterId memberId) {
                        partyCalls.add("promote " + memberId.value());
                        return false;
                    }

                    @Override
                    public void follow(CharacterId characterId, CharacterId followedId, boolean following) {
                        partyCalls.add((following ? "follow " : "stop following ") + followedId.value());
                    }

                    @Override
                    public void followAll(CharacterId leaderId, CharacterId followedId, boolean following) {
                        partyCalls.add((following ? "all follow " : "all stop following ") + followedId.value());
                    }

                    @Override
                    public void locate(CharacterId characterId) {
                        partyCalls.add("locate");
                    }

                    @Override
                    public void arrived(CharacterId characterId) {
                        partyCalls.add("arrived");
                    }

                    @Override
                    public List<CharacterId> partyOf(CharacterId characterId) {
                        return List.of();
                    }

                    @Override
                    public CharacterId leaderOf(CharacterId characterId) {
                        return characterId;
                    }
                }, mounts, (speaker, text) -> text.equals("!admin")
                        ? Optional.of(ChatCommandReply.of(ChatCommandReply.Line.console("Console ouverte."),
                                ChatCommandReply.Line.chat("Bonne partie.")))
                        : Optional.empty(), new QuestJournalUseCase() {
                    @Override
                    public List<QuestJournalEntry> journal(CharacterId characterId) {
                        return List.of(new QuestJournalEntry(183, false), new QuestJournalEntry(184, true));
                    }

                    @Override
                    public Optional<QuestJournalPage> page(CharacterId characterId, int questId) {
                        return questId == 183 ? Optional.of(new QuestJournalPage(183, 349,
                                List.of(new QuestJournalPage.Objective(757, true),
                                        new QuestJournalPage.Objective(785, false)), List.of(348), List.of(350, 351)))
                                : Optional.empty();
                    }
                }, new ChooseTitleUseCase() {
                    @Override
                    public List<Title> owned(CharacterId characterId) {
                        return List.of(new Title(1, "Bou"), new Title(3));
                    }

                    @Override
                    public Optional<Title> worn(CharacterId characterId) {
                        return owned(characterId).stream().filter(title -> title.id() == wornTitle).findFirst();
                    }

                    @Override
                    public boolean choose(CharacterId characterId, OptionalInt titleId) {
                        if (titleId.isPresent() && titleId.getAsInt() != 1 && titleId.getAsInt() != 3) {
                            return false;
                        }
                        wornTitle = titleId.orElse(0);
                        return true;
                    }
                }, new ManageEquipmentSetsUseCase() {
                    @Override
                    public List<EquipmentSet> sets(CharacterId characterId) {
                        return equipmentSet.stream().toList();
                    }

                    @Override
                    public boolean edit(CharacterId characterId, int number, int icon, String name) {
                        equipmentSet = Optional.of(new EquipmentSet(number, icon, name, List.of(
                                new EquipmentSet.Piece(EquipmentSlot.HAT, new ItemId(26), 8243,
                                        List.of(ItemEffect.fixed(125, 20))))));
                        return true;
                    }

                    @Override
                    public boolean saveWorn(CharacterId characterId, int number) {
                        return false;
                    }

                    @Override
                    public void delete(CharacterId characterId, int number) {
                        equipmentSet = Optional.empty();
                    }

                    @Override
                    public Result equip(CharacterId characterId, int number) {
                        return new Result.Equipped(List.of(8243, 39));
                    }
                }, new ManageItemShortcutsUseCase() {
                    @Override
                    public List<ItemShortcut> shortcuts(CharacterId characterId) {
                        return List.copyOf(itemShortcuts.values());
                    }

                    @Override
                    public boolean add(CharacterId characterId, int position, long itemId) {
                        if (itemId != 26) {
                            return false;
                        }
                        itemShortcuts.put(position, new ItemShortcut(position, 8243,
                                List.of(ItemEffect.fixed(125, 20))));
                        return true;
                    }

                    @Override
                    public boolean move(CharacterId characterId, int from, int to) {
                        itemShortcuts.put(to, itemShortcuts.remove(from).at(to));
                        return true;
                    }

                    @Override
                    public boolean remove(CharacterId characterId, int position) {
                        return itemShortcuts.remove(position) != null;
                    }
                }, new FakeAuctions(), merchants, new UseZaapiUseCase() {
                    @Override
                    public Optional<ZaapiMenu> open(CharacterId characterId) {
                        return Optional.of(new ZaapiMenu(7411, List.of(7411, 7412), 20));
                    }

                    @Override
                    public Optional<TeleportResult.Teleported> travel(CharacterId characterId, int mapId) {
                        return mapId == 7412 ? Optional.of(new TeleportResult.Teleported(NEXT_MAP, 300))
                                : Optional.empty();
                    }
                }, new AfterlifeUseCase() {
                    @Override
                    public LifeState stateOf(CharacterId characterId) {
                        return LifeState.ALIVE;
                    }

                    @Override
                    public Optional<GameMap> releaseSoul(CharacterId characterId) {
                        return Optional.of(NEXT_MAP);
                    }

                    @Override
                    public void approachPhoenix(CharacterId characterId) {
                        // Bien vivant.
                    }
                }, new NoJointCrafts(), new NoJointForges(), new FakeAchievements(), mountBags, fightsToWatch, documents,
                new NoGuilds(), new NoTaxCollectors(),
                new ShowWingsUseCase() {
                    @Override
                    public Allegiance of(CharacterId characterId) {
                        return allegiance;
                    }

                    @Override
                    public boolean showWings(CharacterId characterId, boolean shown) {
                        boolean changes = allegiance.wingsShown() != shown;
                        allegiance = shown ? allegiance.showingWings() : allegiance.hidingWings();
                        return changes;
                    }
                }, houses, marriages, guildParks, guildHouses, new NoConquest(), new NoHunts(),
                new FakeAvailability(),
                (accountId, address) -> {
                    recordedAddresses.add(accountId.value() + " " + address);
                    return previousConnection;
                },
                accountId -> vipMembership, (characterId, perk) -> perkRefusal,
                (senderId, packet) -> {
                    extensionPackets.add(senderId.value() + " " + packet);
                    return packet.startsWith("YT");
                }),
                connections);
    }

    @Test
    void aSecondGameConnectionOfTheAccountClosesTheFirstOne() {
        GameSession first = session(Optional.of(CRA), true);
        first.onConnected();
        first.onMessage("ATgood");

        RecordingSink otherSink = new RecordingSink();
        GameSession second = session(otherSink, Optional.of(CRA), true);
        second.onConnected();
        second.onMessage("ATgood");

        assertThat(sink.isClosed()).isTrue();
        assertThat(otherSink.isClosed()).isFalse();
    }

    @Test
    void aClosedGameConnectionNoLongerCountsForTheAccount() {
        GameSession session = session(Optional.of(CRA), true);
        session.onConnected();
        session.onMessage("ATgood");
        session.onDisconnected();

        assertThat(connections.disconnect(ADMIN.id())).isFalse();
    }

    @Test
    void wingsAreFoldedOnceThePlayerKnowsWhatItCosts() {
        allegiance = Allegiance.joining(Alignment.BONTA).gainingHonour(1000);
        GameSession session = session(Optional.of(CRA), true);
        session.onConnected();
        session.onMessage("ATgood");
        session.onMessage("AS9");
        assertThat(sink.sent()).contains("ZS1");
        session.onMessage("GC1");

        session.onMessage("GP*");
        assertThat(sink.last()).isEqualTo("GIP50");
        session.onMessage("GP-");
        assertThat(allegiance.wingsShown()).isFalse();
        session.onMessage("GP-");
        assertThat(sink.last()).as("already folded").isEqualTo("GA;0");
        session.onMessage("GP+");
        assertThat(allegiance.wingsShown()).isTrue();
    }

    @Test
    void disgraceClosesTheServicesOfTheCity() {
        allegiance = Allegiance.joining(Alignment.BONTA).gainingDisgrace(5);
        GameSession session = session(Optional.of(CRA), true);
        session.onConnected();
        session.onMessage("ATgood");
        session.onMessage("AS9");
        session.onMessage("GC1");

        for (String closed : List.of("GA500228;157", "Wu7412", "GA500228;114", "WU7412", "EQ")) {
            int before = sink.sent().size();
            session.onMessage(closed);
            assertThat(sink.sent().subList(before, sink.sent().size())).as(closed).containsExactly("Im183");
        }
    }

    @Test
    void aNewcomerSeesTheIntroductionOnceTheMapIsLoaded() {
        newcomer = true;
        GameSession session = session(Optional.of(CRA), true);
        session.onConnected();
        session.onMessage("ATgood");
        session.onMessage("AS9");
        session.onMessage("GC1");
        assertThat(sink.sent()).doesNotContain("TB");
        session.onMessage("GI");
        assertThat(sink.sent()).endsWith("TB");
        session.onMessage("GI");
        assertThat(sink.sent()).containsOnlyOnce("TB");
    }

    @Test
    void zaapisOfTheCity() {
        GameSession session = session(Optional.of(CRA), true);
        session.onConnected();
        session.onMessage("ATgood");
        session.onMessage("AS9");
        session.onMessage("GC1");
        session.onMessage("GA500228;157");
        assertThat(sink.sent()).endsWith("Wc7411|7411;20|7412;20");
        session.onMessage("Wv");
        assertThat(sink.sent()).endsWith("Wv");
        session.onMessage("Wu1");
        assertThat(sink.sent()).endsWith("WuE");
        session.onMessage("Wu7412");
        assertThat(sink.sent()).endsWith("Wv", "GA;2;9;", "GDM|7412|0711291819|", "fC0");
        session.onMessage("GF");
        assertThat(sink.sent()).endsWith("fC0", "GA;2;9;", "GDM|7412|0711291819|", "fC0");
    }

    @Test
    void aMerchantLeavesTheGameThenShowsHisStand() {
        GameSession session = session(Optional.of(CRA), true);
        session.onConnected();
        session.onMessage("ATgood");
        session.onMessage("AS9");
        session.onMessage("GC1");
        session.onMessage("EQ");
        assertThat(sink.isClosed()).as("merchant mode refused").isFalse();

        merchants.stand = new MerchantUseCase.StandOutcome.Accepted(2_000, 2);
        session.onMessage("EQ");
        assertThat(left).containsExactly(CRA.id());
        assertThat(merchants.shown).isTrue();
        assertThat(sink.isClosed()).isTrue();
    }

    @Test
    void fightRequestsGoToTheFightAndItsNewsReachTheClient() {
        GameSession session = session(Optional.of(CRA), true);
        session.onConnected();
        session.onMessage("ATgood");
        session.onMessage("AS9");
        session.onMessage("GC1");
        session.onMessage("GKE0|330");
        assertThat(fightCalls).containsExactly("rejoin", "engage");

        inFight = true;
        MonsterTemplate larva = new MonsterTemplate(31, "Larve Bleue", 1563, "-1,-1,-1", List.of(2));
        Fighter me = new Fighter(9, FightTeam.CHALLENGERS, new Combatant.Player(CRA, Accessories.NONE), 1, 228, 50,
                55, 6, 3, 10, Resistances.NONE, FighterStats.NONE, Map.of(), false, false);
        Fighter larvaFighter = new Fighter(-1, FightTeam.DEFENDERS, new Combatant.Monster(larva, 1), 2, 354, 12,
                12, 4, 2, 0, Resistances.NONE, FighterStats.NONE, Map.of(), true, false);
        connection.notify(new FightNotification.FightJoined(FightTeam.CHALLENGERS,
                new FightPlaces(List.of(228), List.of(354)), 45000, FightType.PVM));
        connection.notify(new FightNotification.FightersShown(List.of(me, larvaFighter)));
        assertThat(sink.sent()).endsWith("GJK2|0|1|0|45000|4", "GPdK|fI|0", "ILF0",
                "GM|+228;1;0;9;Archer;9;90^100;0;1;0,0,0,9;-1;-1;-1;,,,,;50;6;3;0;0;0;0;0;0;0;0;;0,0,0,0,0"
                        + "|+354;1;0;-1;31;-2;1563^100;1;-1;-1;-1;0,0,0,0;12;4;2;1");

        session.onMessage("Gp228");
        session.onMessage("GR1");
        session.onMessage("GA001bfr");
        session.onMessage("GA001baa");
        assertThat(sink.last()).isEqualTo("GA;0");
        session.onMessage("GKK0");
        session.onMessage("GA300161;0");
        assertThat(sink.last()).isEqualTo("GA;0");
        session.onMessage("GA300161;354");
        session.onMessage("GA303354");
        session.onMessage("Gt");
        session.onMessage("GT");
        session.onMessage("GI");
        assertThat(sink.last()).isEqualTo("GDK");
        session.onMessage("GQ12");
        session.onMessage("GQ");
        assertThat(fightCalls).containsExactly("rejoin", "engage", "place 228", "ready true", "move 337", "move 0", "moved",
                "cast 161 on 0", "cast 161 on 354", "weapon on 354", "pass", "show", "expel 12", "flee");

        connection.notify(new FightNotification.FightStarted(List.of(me, larvaFighter), List.of(9L, -1L)));
        assertThat(sink.sent()).endsWith("GIC|9;228;1|-1;354;1|", "GS", "GTL|9|-1", "GTM|9;0;50;6;3;228;;55|-1;0;12;4;2;354;;12");
        connection.notify(new FightNotification.FighterMoving(9, new MovementPath(228,
                List.of(new PathStep(Orientation.EAST, 230)))));
        connection.notify(new FightNotification.FighterMoved(9, 2));
        assertThat(sink.sent()).endsWith("GAS9", "GA0;1;9;adKadM", "GA;129;9;9,-2", "GAF2|9");
        connection.notify(new FightNotification.SpellCast(9, 161, 2, 354, SpellCasting.Kind.CRITICAL_HIT, 4,
                List.of(new SpellCasting.Event.LifeChanged(-1, -12, Optional.of(Element.AIR)), new SpellCasting.Event.Died(-1),
                        new SpellCasting.Event.LifeChanged(9, 6)), new SpellAnimation(102, "11,1,1")));
        assertThat(sink.sent()).endsWith("GAS9", "GA;301;9;161", "GA;300;9;161,354,102,2,11,1,1", "GA;100;9;-1,-12,4",
                "GA;103;9;-1", "GA;100;9;9,+6", "GA;102;9;9,-4", "GAF0|9");
        connection.notify(new FightNotification.SpellCast(9, 161, 2, 354, SpellCasting.Kind.CRITICAL_FAILURE, 4,
                List.of(), SpellAnimation.NONE));
        assertThat(sink.sent()).endsWith("GAS9", "GA;302;9;161", "GA;102;9;9,-4", "GAF0|9");
        connection.notify(new FightNotification.SpellCast(9, Weapon.SPELL_ID, 1, 354, SpellCasting.Kind.CRITICAL_HIT,
                4, List.of(new SpellCasting.Event.LifeChanged(-1, -25)), SpellAnimation.NONE));
        assertThat(sink.sent()).endsWith("GAS9", "GA;304;9;", "GA;303;9;354", "GA;100;9;-1,-25", "GA;102;9;9,-4",
                "GAF0|9");
        connection.notify(new FightNotification.SpellCast(9, Weapon.SPELL_ID, 1, 354,
                SpellCasting.Kind.CRITICAL_FAILURE, 4, List.of(), SpellAnimation.NONE));
        assertThat(sink.sent()).endsWith("GAS9", "GA;305;9;", "GA;102;9;9,-4", "GAF0|9");
        SpellEffect poison = new SpellEffect(99, 5, 9, 0, 2, 0, "1d5+4", AreaOfEffect.SINGLE_CELL);
        connection.notify(new FightNotification.SpellCast(9, 181, 1, 354, SpellCasting.Kind.NORMAL, 3,
                List.of(new SpellCasting.Event.PointsDodged(-1, true, 1),
                        new SpellCasting.Event.BuffAdded(-1, new Buff(9, 181,
                                new SpellEffect(101, 2, 0, 0, 1, 0, "", AreaOfEffect.SINGLE_CELL), 1,
                                new Buff.Effect.Modifier(Statistic.ACTION_POINTS, -1))),
                        new SpellCasting.Event.BuffAdded(-1, new Buff(9, 181, poison, 2,
                                new Buff.Effect.Poison(Optional.of(Element.FIRE), FighterStats.NONE)))),
                SpellAnimation.NONE));
        assertThat(sink.sent()).endsWith("GA;308;9;-1,1", "GA;101;9;-1,-1,1", "GIE101;-1;1;;;;1;181",
                "GIE99;-1;5;9;;;2;181", "GA;102;9;9,-3", "GAF0|9");
        connection.notify(new FightNotification.LastingEffectsTriggered(-1,
                List.of(new SpellCasting.Event.LifeChanged(-1, -7))));
        assertThat(sink.last()).isEqualTo("GA;100;-1;-1,-7");
        connection.notify(new FightNotification.FighterTackled(9, 3));
        assertThat(sink.sent()).endsWith("GAS9", "GA;104;9;9", "GA;129;9;9,-3", "GAF2|9");
        connection.notify(new FightNotification.FightLeft());
        assertThat(sink.last()).isEqualTo("GV");

        inFight = false;
        session.onMessage("GC1");
        assertThat(sink.last()).as("no context to resume in this fake").isEqualTo("GV");
    }

    @Test
    void pointsAreSpentAndLevelChangesAreShown() {
        GameSession session = session(Optional.of(CRA), true);
        session.onConnected();
        session.onMessage("ATgood");
        session.onMessage("AS9");
        session.onMessage("GC1");

        session.onMessage("AB10");
        session.onMessage("AB15");
        session.onMessage("AB99");
        session.onMessage("AB15|995");
        session.onMessage("AB15|0");
        session.onMessage("Au1");
        assertThat(sink.sent()).last().isEqualTo("Au1");
        session.onMessage("SM169|5");
        session.onMessage("SR5");
        assertThat(sink.sent()).last().isEqualTo("SR5");
        int sent = sink.sent().size();
        session.onMessage("SR6");
        assertThat(sink.sent()).as("the cell was already empty").hasSize(sent);
        assertThat(progression).containsExactly("boost STRENGTH", "boost INTELLIGENCE",
                "boost INTELLIGENCE 995 times", "experience lock true", "move 169 to 5", "clear cell 5", "clear cell 6");

        session.onMessage("SB161");
        assertThat(sink.last()).isEqualTo("SUK161~2");
        session.onMessage("SB169");
        assertThat(sink.last()).isEqualTo("SUE");

        connection.notify(new CharacterNotification.LevelChanged(12));
        connection.notify(new CharacterNotification.SpellLearned(171));
        connection.notify(new CharacterNotification.SpellsChanged(new Spellbook(List.of(new SpellSlot(171, 1, 0),
                new SpellSlot(161, 2, 2)))));
        assertThat(sink.sent()).endsWith("AN12", "Im03;171", "TT18", "SL161~2~c;171~1~_;");
    }

    @Test
    void theRetroTitleWindowListsTheTitlesAndWearsTheChosenOne() {
        GameSession session = session(Optional.of(CRA), true);
        session.onConnected();
        session.onMessage("ATgood");
        session.onMessage("AS9");
        session.onMessage("GC1");

        session.onMessage("nT");
        assertThat(sink.sent()).last().isEqualTo("nT0|1:1*Bou,3:3*");

        session.onMessage("nt3");
        assertThat(sink.sent()).last().isEqualTo("nT3|1:1*Bou,3:3*");

        int sent = sink.sent().size();
        session.onMessage("nt99");
        assertThat(sink.sent()).hasSize(sent);

        session.onMessage("nt0");
        assertThat(sink.sent()).last().isEqualTo("nT0|1:1*Bou,3:3*");
    }

    @Test
    void quickEquipmentShowsEverySlotThenEditsEquipsAndDeletesASet() {
        GameSession session = session(Optional.of(CRA), true);
        session.onConnected();
        session.onMessage("ATgood");
        session.onMessage("AS9");
        session.onMessage("GC1");

        session.onMessage("xG");
        assertThat(sink.sent()).endsWith("xC22|0", "xC23|0").contains("xC0|0");

        session.onMessage("xE4|12|Sagesse, PP");
        assertThat(sink.sent()).last().isEqualTo("xC4|12|Sagesse, PP|1a~2033~1~6~7d#14#0#0#0d0+20;");

        session.onMessage("xL4");
        assertThat(sink.sent()).last().isEqualTo("xL4|8243,39");

        session.onMessage("xD4");
        assertThat(sink.sent()).last().isEqualTo("xC4|0");
    }

    @Test
    void theItemBarIsSentOnEntryThenFollowsEachGesture() {
        itemShortcuts.put(1, new ItemShortcut(1, 468, List.of()));
        GameSession session = session(Optional.of(CRA), true);
        session.onConnected();
        session.onMessage("ATgood");
        session.onMessage("AS9");
        assertThat(sink.sent()).contains("OrA1;468;0;");

        session.onMessage("OrA3;26");
        assertThat(sink.sent()).last().isEqualTo("OrA3;8243;0;7d#14#0#0#0d0+20");

        session.onMessage("OrM3;14");
        assertThat(sink.sent()).endsWith("OrR3", "OrA14;8243;0;7d#14#0#0#0d0+20");

        session.onMessage("OrR14");
        assertThat(sink.sent()).last().isEqualTo("OrR14");

        int sent = sink.sent().size();
        session.onMessage("OrR14");
        session.onMessage("OrA3;27");
        assertThat(sink.sent()).as("nothing changed").hasSize(sent);
    }

    @Test
    void theQuestJournalListsTheQuestsThenShowsTheCurrentStep() {
        GameSession session = session(Optional.of(CRA), true);
        session.onConnected();
        session.onMessage("ATgood");
        session.onMessage("AS9");
        session.onMessage("GC1");

        session.onMessage("QL");
        assertThat(sink.sent()).last().isEqualTo("QL|183;0;0|184;1;1");
        session.onMessage("QS183");
        assertThat(sink.sent()).last().isEqualTo("QS183|349|757,1;785,0|348|350;351");
        int sent = sink.sent().size();
        session.onMessage("QS184|-1");
        assertThat(sink.sent()).hasSize(sent);

        connection.notify(new QuestNotification.QuestStarted(183));
        connection.notify(new QuestNotification.QuestUpdated(183));
        connection.notify(new QuestNotification.QuestFinished(183));
        connection.notify(new ItemNotification.ItemsGiven(289, 6));
        assertThat(sink.sent()).endsWith("Im054;183", "Im055;183", "Im056;183", "Im022;6~289");
    }

    @Test
    void theBankerOpensTheChestOnceItIsPaidFor() {
        GameSession session = session(Optional.of(CRA), true);
        session.onConnected();
        session.onMessage("ATgood");
        session.onMessage("AS9");
        session.onMessage("GC1");

        session.onMessage("DC-1");
        session.onMessage("DR1|13");
        assertThat(sink.sent()).endsWith("DV", "Im1128;3");

        Item bread = new Item(new ItemId(1000), BREAD, 3, Optional.empty(), List.of());
        bankOpening = new BankOpening.Opened(new Bank(new Inventory(List.of(bread)), new Kamas(250)), 1);
        session.onMessage("DC-1");
        session.onMessage("DR1|13");
        assertThat(sink.sent()).endsWith("DV", "Im020;1", "ECK5", "ELO3e8~7e9~3~~;G250");

        session.onMessage("EMO+12|2");
        session.onMessage("EMO-1000|1");
        session.onMessage("EMG-50");
        session.onMessage("Ec4");
        session.onMessage("EMR3");
        session.onMessage("EMr");
        session.onMessage("EL");
        assertThat(exchanges).containsExactly("offer 12x2", "withdraw 1000x1", "kamas -50", "quantity 4", "repeat 3",
                "stop", "replay");
        connection.notify(new JobNotification.CraftEnded(JobNotification.CraftResult.CRAFTED, 468));
        connection.notify(new JobNotification.CraftLoopProgressed(2, 5));
        connection.notify(new JobNotification.CraftLoopEnded(JobNotification.CraftLoopEnd.OUT_OF_INGREDIENTS));
        connection.notify(new JobNotification.ForgemagicApplied(Forgemagic.Outcome.CRITICAL_SUCCESS, false));
        connection.notify(new JobNotification.ForgemagicApplied(Forgemagic.Outcome.NEUTRAL_SUCCESS, true));
        connection.notify(new JobNotification.ForgemagicApplied(Forgemagic.Outcome.FAILURE, false));
        connection.notify(new JobNotification.ForgemagicApplied(Forgemagic.Outcome.FAILURE, true));
        assertThat(sink.sent()).endsWith("EcK;468", "EA2;5", "Ea3", "Im0194", "Im0183", "Im0117");
        connection.notify(new ExchangeNotification.BankItemChanged(new Item(new ItemId(1000), BREAD, 2, Optional.empty(),
                List.of(ItemEffect.fixed(125, 20), ItemEffect.fixed(ItemEffect.FORGE_WELL, 5)))));
        connection.notify(new ExchangeNotification.BankItemRemoved(new ItemId(1000)));
        connection.notify(new ExchangeNotification.BankKamasChanged(200));
        assertThat(sink.sent()).endsWith("EsKO+1000|2|2025|7d#14#0#0#0d0+20", "EsKO-1000", "EsKG200");

        bankOpening = new BankOpening.Opened(Bank.EMPTY, 0);
        session.onMessage("DC-1");
        session.onMessage("DR1|13");
        assertThat(sink.sent()).endsWith("DV", "ECK5", "EL");
    }

    @Test
    void shopsAndTradesAreRelayedToTheExchangeUseCase() {
        ItemTemplate hat = new ItemTemplate(8243, "Coiffe du Bouftou", 16, ItemSuperType.HAT, 1, 5, 300, List.of());
        GameSession session = session(Optional.of(CRA), true);
        session.onConnected();
        session.onMessage("ATgood");
        session.onMessage("EO");
        session.onMessage("AS9");
        session.onMessage("GC1");

        assertThat(exchanges).as("no character yet").isEmpty();
        session.onMessage("EO");
        assertThat(exchanges).containsExactly("ogrines");
        session.onMessage("ER0|-1");
        assertThat(sink.sent()).endsWith("ECK0|-1", "EL2025;|8243;7d#1#1e#0#1d30+0");
        session.onMessage("ER0|-7");
        assertThat(sink.last()).isEqualTo("EREE");
        session.onMessage("EB2025|3");
        assertThat(sink.last()).isEqualTo("EBK");
        session.onMessage("EB8243|1");
        assertThat(sink.last()).isEqualTo("EBE");
        session.onMessage("ES12|2");
        assertThat(sink.last()).isEqualTo("ESK");
        session.onMessage("EV");
        assertThat(sink.last()).isEqualTo("EV");

        session.onMessage("ER1|4");
        assertThat(sink.last()).isEqualTo("ERK9|4|1");
        session.onMessage("ER1|5");
        assertThat(sink.last()).isEqualTo("EREO");
        session.onMessage("EA");
        assertThat(sink.last()).isEqualTo("ECK1");
        session.onMessage("EMO+12|2");
        session.onMessage("EMO-12|1");
        session.onMessage("EMG150");
        session.onMessage("EK");
        assertThat(sink.last()).isEqualTo("EK19");

        Item offered = new Item(new ItemId(30), hat, 1, Optional.empty(), List.of(ItemEffect.fixed(125, 20)));
        connection.notify(new ExchangeNotification.TradeItemChanged(true, offered, 2));
        connection.notify(new ExchangeNotification.TradeItemChanged(false, offered, 1));
        connection.notify(new ExchangeNotification.TradeItemChanged(false, offered, 0));
        connection.notify(new ExchangeNotification.TradeKamasChanged(true, 150));
        connection.notify(new ExchangeNotification.TradeKamasChanged(false, 20));
        connection.notify(new ExchangeNotification.TradeReadinessChanged(new CharacterId(4), false));
        connection.notify(new ExchangeNotification.ExchangeClosed(true));
        assertThat(sink.sent()).endsWith("EMKO+30|2", "EmKO+30|1|8243|7d#14#0#0#0d0+20", "EmKO-30", "EMKG150",
                "EmKG20", "EK04", "EVa");
        assertThat(exchanges).containsExactly("ogrines", "buy 2025x3", "buy 8243x1", "sell 12x2", "leave", "offer 12x2",
                "withdraw 12x1", "kamas 150");

        session.onDisconnected();
        assertThat(exchanges).endsWith("leave");
    }

    @Test
    void anythingBeforeTheTicketClosesTheConnection() {
        GameSession session = session(Optional.empty(), true);
        session.onConnected();
        session.onMessage("AL");
        assertThat(sink.sent()).containsExactly("HG");
        assertThat(sink.isClosed()).isTrue();
    }

    @Test
    void badTicketIsRejected() {
        GameSession session = session(Optional.empty(), true);
        session.onConnected();
        session.onMessage("ATbad");
        assertThat(sink.last()).isEqualTo("ATE");
        assertThat(sink.isClosed()).isTrue();
    }

    @Test
    void mapsUseCaseResultsToResponses() {
        GameSession session = session(Optional.empty(), true);
        session.onConnected();
        session.onMessage("ATgood");
        session.onMessage("AL");
        session.onMessage("AP");
        session.onMessage("AAname|1|0|-1|-1|-1");
        session.onMessage("AD9|");
        session.onMessage("AS9");
        session.onMessage("AS-1");
        session.onMessage("ASnope");
        assertThat(sink.sent()).containsExactly("HG", "ATK0", "Av0", "ALK1000|0", "APKRandom", "AAEf", "ADE", "ASE", "ASE");
        assertThat(sink.isClosed()).isFalse();
    }

    @Test
    void theWelcomeShowsThePreviousConnectionAndWhatCameBackOffline() {
        previousConnection = Optional.of(
                new AccountConnection(Instant.parse("2026-12-08T09:05:59Z"), "***.***.***.7"));
        restedEnergy = 12;
        restedLife = 95;
        GameSession session = session(Optional.of(CRA), true);
        session.onConnected();
        session.onMessage("ATgood");

        session.onMessage("AS9");

        assertThat(sink.sent()).containsSubsequence("Im189", "Im0152;2026~12~08~09~05~***.***.***.7",
                "Im0153;***.***.***.214", "Im092;12", "Im01;95", "ILS2000");
        assertThat(recordedAddresses).containsExactly("1 ***.***.***.214");
    }

    @Test
    void theFirstConnectionOfAnAccountHasNothingBeforeIt() {
        GameSession session = session(Optional.of(CRA), true);
        session.onConnected();
        session.onMessage("ATgood");

        session.onMessage("AS9");

        assertThat(sink.sent()).contains("Im0153;***.***.***.214")
                .noneMatch(message -> message.startsWith("Im0152") || message.startsWith("Im092")
                        || message.startsWith("Im01;"));
    }

    @Test
    void aVipOpensTheBankAndTheZaapsFromAnywhere() {
        GameSession session = session(Optional.of(CRA), true);
        session.onConnected();
        session.onMessage("ATgood");
        session.onMessage("AS9");
        session.onMessage("VZ");
        session.onMessage("VB");
        assertThat(sink.sent()).as("not in game yet").noneMatch(message -> message.startsWith("WC")
                || message.startsWith("Im1128"));
        session.onMessage("GC1");

        session.onMessage("VZ");
        assertThat(sink.last()).isEqualTo("WC7411|7411;20");
        session.onMessage("VB");
        assertThat(sink.last()).as("the usual price").isEqualTo("Im1128;3");
        bankOpening = new BankOpening.Opened(Bank.EMPTY, 2);
        session.onMessage("VB");
        assertThat(sink.sent()).endsWith("Im020;2", "ECK5", "EL");

        perkRefusal = Optional.of("Réservé aux abonnés VIP.");
        String refusal = "cs<font color='#00a0c0'>Réservé aux abonnés VIP.</font>";
        session.onMessage("VZ");
        session.onMessage("VB");
        assertThat(sink.sent()).endsWith("EL", refusal, refusal);
    }

    @Test
    void aVipKnowsItAndReadsTheVipChannelLikeEveryone() {
        vipMembership = VipMembership.UNLIMITED;
        GameSession session = session(Optional.of(CRA), true);
        session.onConnected();
        session.onMessage("ATgood");
        session.onMessage("AL");
        assertThat(sink.sent()).endsWith("Av-1", "ALK1000|0");
        session.onMessage("AS9");
        assertThat(sink.sent()).contains("cC+*#%!pi$:?^e&");

        session.onMessage("GC1");
        session.onMessage("GI");
        session.onMessage("BM&|Salut les VIP|");
        assertThat(spoken).containsExactly(new SpeakCommand(CRA.id(), ChatChannel.VIP, "Salut les VIP", ""));
        connection.notify(new ChatNotification.ChatMessageReceived(ChatChannel.VIP, CRA, new ChatText("Salut"), ""));
        assertThat(sink.last()).isEqualTo("cMK&|9|Archer|Salut|");
        session.onMessage("cC-&");
        connection.notify(new ChatNotification.ChatMessageReceived(ChatChannel.VIP, CRA, new ChatText("Salut"), ""));
        assertThat(sink.last()).isEqualTo("cC-&");
    }

    @Test
    void theVipChannelTellsAPlayerWhyItIsClosed() {
        spoken.clear();
        speech = new SpeakResult.Unavailable("closed");
        GameSession session = session(Optional.of(CRA), true);
        session.onConnected();
        session.onMessage("ATgood");
        session.onMessage("AS9");
        session.onMessage("GC1");
        session.onMessage("BM&|Salut|");
        assertThat(sink.last()).contains("Seuls les joueurs VIP peuvent écrire");
    }

    @Test
    void entersTheGameLikeTheOriginalServer() {
        GameSession session = session(Optional.of(CRA), true);
        session.onConnected();
        session.onMessage("ATgood");
        session.onMessage("GC1");
        assertThat(sink.last()).as("GC is ignored before a character is selected").isEqualTo("ATK0");

        session.onMessage("AS9");
        assertThat(sink.sent()).containsSubsequence("ASK|9|Archer|1|9|0|90|-1|-1|-1|", "Ai1", "Rx0", "ZS0",
                "cC+*#%!pi$:?^e&", "SL161~1~b;169~1~c;164~1~d;", "Au0", "eL1|0", "AR6bk", "Ow0|1000", "FO+",
                "Im189", "Im0153;***.***.***.214", "cs<font color='#00ff00'>Bienvenue !</font>", "ILS2000");

        session.onMessage("GC1");
        assertThat(sink.sent()).containsSubsequence("GCK|1|Archer", "GDM|7411|0711291819|6b6579", "fC0");
        assertThat(sink.sent()).anyMatch(message -> message.startsWith("As0,0,110|0|0|0|"));

        session.onMessage("GI");
        assertThat(sink.sent()).containsSubsequence(
                "GM|+311;1;0;9;Archer;9;90^100;0;0,0,0,10;-1;-1;-1;,,,,;0;;;;;0;;;"
                        + "|+262;1;0;-1;772;-4;9048^100;0;-1;-1;-1;0,0,0,0;;0"
                        + "|+200;3;0;-2;31;-3;1563^100;2;-1,-1,-1;0,0,0,0;", "GDK", "fC0");

        session.onMessage("BM*|Salut|");
        session.onMessage("BM:|Vends bouftou|");
        session.onMessage("BMAmi|Coucou|");
        assertThat(spoken).containsExactly(new SpeakCommand(CRA.id(), ChatChannel.MAP, "Salut", ""),
                new SpeakCommand(CRA.id(), ChatChannel.TRADE, "Vends bouftou", ""),
                SpeakCommand.whisper(CRA.id(), "Ami", "Coucou", ""));

        connection.notify(new ChatNotification.ChatMessageReceived(ChatChannel.MAP, CRA, new ChatText("Salut"), ""));
        connection.notify(new MapNotification.PlayerDisappeared(new CharacterId(4)));
        assertThat(sink.sent()).endsWith("cMK|9|Archer|Salut|", "GM|-4");
        connection.notify(new MapNotification.InhabitantsAppeared(List.of(), List.of(new MonsterGroup(-5, 200,
                Orientation.SOUTH_WEST, List.of(new MonsterGroup.Member(
                        new MonsterTemplate(31, "Larve Bleue", 1563, "-1,-1,-1", List.of(2)), 2)), true))));
        connection.notify(new MapNotification.InhabitantRemoved(-5));
        assertThat(sink.sent()).endsWith("GM|+200;3;0;-5;31;-3;1563^100;2;-1,-1,-1;0,0,0,0;", "GM|--5");

        session.onMessage("Yd1|6|*");
        assertThat(sink.last()).isEqualTo("YdE|DICE_ERROR_RATE_LIMITED|2");
        connection.notify(new ChatNotification.DiceRolled(ChatChannel.GUILD, CRA, new Dice(2, 6), 9));
        assertThat(sink.last()).isEqualTo("YdK|9|Archer|2|6|9|GUILD");

        session.onMessage("cC-:");
        connection.notify(new ChatNotification.ChatMessageReceived(ChatChannel.TRADE, CRA, new ChatText("Pub"), ""));
        assertThat(sink.last()).isEqualTo("cC-:");
        session.onMessage("cC+:");
        connection.notify(new ChatNotification.ChatMessageReceived(ChatChannel.TRADE, CRA, new ChatText("Pub"), ""));
        assertThat(sink.sent()).endsWith("cC+:", "cMK:|9|Archer|Pub|");

        session.onMessage("GA001bfr");
        assertThat(sink.last()).isEqualTo("GA0;1;9;ae3bfr");
        session.onMessage("GA001baa");
        assertThat(sink.last()).isEqualTo("GA;0");
        session.onMessage("GA001bab");
        assertThat(sink.sent()).endsWith("GA;0", "Im112");
        session.onMessage("GKE0|330");
        assertThat(sink.last()).isEqualTo("BN");
        session.onMessage("GKK0");
        assertThat(sink.sent()).endsWith("GA;2;9;", "GDM|7412|0711291819|", "fC0");

        session.onMessage("DC-1");
        assertThat(sink.sent()).endsWith("DCK-1", "DQ1;Archer|11;12");
        session.onMessage("DR1|11");
        assertThat(sink.last()).isEqualTo("DV");
        session.onMessage("DR1|14");
        assertThat(sink.last()).isEqualTo("DV");
        assertThat(fightCalls).endsWith("monster 1002 grade 2");
        session.onMessage("DC-2");
        assertThat(sink.last()).isEqualTo("DCE");
        session.onMessage("DR1|12");
        assertThat(sink.sent()).endsWith("DV", "GA;2;9;", "GDM|7412|0711291819|", "fC0");

        // Clic sur un zaap pendant la marche : la liste s'ouvre à l'arrivée.
        session.onMessage("GA001bfr");
        session.onMessage("GA500268;114");
        assertThat(sink.last()).startsWith("GA0;1;9;");
        session.onMessage("GKE0|337");
        assertThat(sink.sent()).endsWith("BN", "WC7411|7411;0|7412;0");
        session.onMessage("WS");
        assertThat(sink.sent()).endsWith("WS7411", "Im06", "TT26");
        session.onMessage("WU7411");
        assertThat(sink.last()).isEqualTo("WUE");
        session.onMessage("WU7412");
        assertThat(sink.sent()).endsWith("WV", "GA;2;9;", "GDM|7412|0711291819|", "fC0");

        connection.notify(new MapNotification.MonsterGroupMoving(-3, new MovementPath(311,
                List.of(new PathStep(Orientation.SOUTH_EAST, 326)))));
        assertThat(sink.last()).startsWith("GA0;1;-3;");

        session.onMessage("BD");
        assertThat(sink.sent().get(sink.sent().size() - 2)).matches("BD6\\d\\d\\|\\d{1,2}\\|\\d{1,2}");
        assertThat(sink.last()).matches("BT\\d{13}");

        session.onMessage("BAhop");
        assertThat(sink.last()).isEqualTo("BAT1Commande inconnue : hop");
        session.onMessage("BATP 7412");
        assertThat(sink.sent()).endsWith("BAT2Téléporté.", "GA;2;9;", "GDM|7412|0711291819|", "fC0");
        session.onMessage("BaM4,-19");
        assertThat(sink.sent()).endsWith("BAT2Téléporté.", "GA;2;9;", "GDM|7412|0711291819|", "fC0");
        // Commande « ! » du tchat : la réponse va au joueur seul, rien n'est diffusé.
        session.onMessage("BM*|!admin|");
        assertThat(sink.sent()).endsWith("BAT2Console ouverte.", "cs<font color='#00a0c0'>Bonne partie.</font>");

        // Une étape du départ qui échoue ne laisse pas le personnage sur la carte.
        fightLeaveFails = true;
        session.onDisconnected();
        assertThat(left).containsExactly(CRA.id());
        assertThat(fightCalls).endsWith("disconnect");
    }

    @Test
    void ctrlDOpensTheBagOfTheEquippedMount() {
        GameSession session = session(Optional.of(CRA), true);
        session.onConnected();
        session.onMessage("ATgood");
        session.onMessage("AS9");
        session.onMessage("GC1");
        session.onMessage("GI");
        session.onMessage("ER15|");
        assertThat(sink.last()).as("no mount").isEqualTo("EREE");

        ItemTemplate stone = new ItemTemplate(255, "Pierre", 34, ItemSuperType.RESOURCE, 1, 20, 1, List.of());
        mountBags.bag = Optional.of(new MountBag(new Inventory(List.of(
                new Item(new ItemId(16), stone, 3, Optional.empty(), List.of()))), 515));
        session.onMessage("ER15|");
        assertThat(sink.sent()).endsWith("ECK15", "ELO10~ff~3~~;", "Ew60;515");

        session.onMessage("EMO+42|2");
        session.onMessage("EMO-16|3");
        assertThat(mountBags.calls).containsExactly("deposit 42 x2", "withdraw 16 x3");
    }

    @Test
    void guildEstatesAreBoughtSharedAndJoined() {
        GameSession session = session(Optional.of(CRA), true);
        session.onConnected();
        session.onMessage("ATgood");
        session.onMessage("AS9");
        session.onMessage("gf8743");
        assertThat(guildParks.calls).as("not in game yet").isEmpty();
        session.onMessage("GC1");
        session.onMessage("GI");

        for (String message : List.of("GA500605;176", "Rb785000", "Rs1000000", "Rv", "gf8743", "Ro320", "hG", "hG+",
                "hG10", "hG-", "gh68")) {
            session.onMessage(message);
        }
        connection.notify(new AllegianceNotification.GuildChanged(new GuildEvent.EstatesOpened(GuildEstate.MOUNT_PARKS)));
        assertThat(sink.last()).isEqualTo("gUF");
        session.onDisconnected();

        assertThat(guildParks.calls).containsExactly("welcome", "use 176", "buy 785000", "price 1000000", "close",
                "travel 8743", "leave");
        assertThat(guildHouses.calls).containsExactly("query", "share", "grant 10", "unshare", "travel 68");
        assertThat(mounts.calls).contains("remove 320");
    }

    @Test
    void mountsAndPublicMountPark() {
        Mount mount = new Mount(new MountId(7), CRA.id(), new MountModel(3, "Dragodinde Ebène", 7808,
                List.of(new ItemEffect(125, 1, 50), new ItemEffect(119, 1, 80))), "Fulgur", Gender.FEMALE, 50, 600,
                MountPlace.EQUIPPED, OptionalInt.empty(), false);
        mounts.equipped = Optional.of(new MountSheet(mount, 500, 700));
        mounts.park = Optional.of(new MountPark(8743, 605, 5, 567, Map.of()));
        guildParks.sign = mounts.park.map(park -> new ParkSign(park, Optional.empty(), 0));
        mounts.share = new ExperienceShare(10);
        GameSession session = session(Optional.of(CRA), true);
        session.onConnected();
        session.onMessage("ATgood");
        session.onMessage("AS9");
        assertThat(sink.sent()).contains("Re+7:3:,,,,,,,,,,,,,::Fulgur:1:600,500,700:50:1:1250:0:0,10000:1000,1000:"
                + "1500,1500:0,-10000,10000:0,10000:-1:0:7d#19#0#0,77#28#0#0:0,240:0,20:1:-1", "Rx10");
        session.onMessage("GC1");
        session.onMessage("GI");
        assertThat(sink.last()).isEqualTo("Rp-1;0;5;0;;");

        session.onMessage("Rd7|1234");
        assertThat(sink.last()).startsWith("Rd7:3:");
        session.onMessage("Rr");
        assertThat(sink.last()).isEqualTo("ReEr");
        session.onMessage("RnÉclair");
        session.onMessage("Rx45");
        session.onMessage("Rf");

        session.onMessage("GA500605;175");
        assertThat(sink.sent()).contains("ECK16|~~");
        assertThat(sink.last()).isEqualTo("Rq0,100;0,5;0,0,0,0");
        session.onMessage("Efm0|1|7");
        session.onMessage("Efm1|0|7");
        session.onMessage("Efm1|2|7");
        session.onMessage("EfF2|7|42|3");
        session.onMessage("OM42|16|2");
        session.onMessage("Efc1|7");
        session.onMessage("Rc");
        session.onMessage("Efm1|9|7");
        assertThat(sink.last()).as("the client stops waiting").isEqualTo("BN");
        session.onMessage("Efr0|7|Foudre");
        session.onMessage("Eff1|7");
        mounts.move = MountUseCase.MoveResult.ALREADY_EQUIPPED;
        session.onMessage("Efm1|3|7");
        assertThat(sink.last()).isEqualTo("ReE+");
        session.onMessage("EV");
        assertThat(mounts.calls).containsExactly("ride", "rename Éclair", "share 45", "free",
                "CERTIFICATE > STABLE 7", "STABLE > CERTIFICATE 7", "STABLE > PARK 7",
                "feed in PARK 7 42 x3", "feed 42 x2", "castrate in STABLE 7",
                "castrate", "rename in CERTIFICATE 7 Foudre",
                "free in STABLE 7", "STABLE > EQUIPPED 7", "leave");
        assertThat(sink.last()).isEqualTo("EV");

        connection.notify(new CharacterNotification.MountChanged(new MountNotice.RidingChanged(true)));
        assertThat(sink.last()).isEqualTo("Rr+");
        connection.notify(new CharacterNotification.MountChanged(new MountNotice.Left(MountPlace.STABLE,
                new MountId(7))));
        assertThat(sink.last()).isEqualTo("Ef1-7");
        connection.notify(new CharacterNotification.MountChanged(new MountNotice.StorageCounted(
                new MountStorageCounts(3, 0, 5, 2, 1, 4))));
        assertThat(sink.last()).isEqualTo("Rq3,100;0,5;2,1,4,0");
        connection.notify(new CharacterNotification.MountChanged(new MountNotice.RiderChanged(
                new MapActor(CRA, Orientation.DEFAULT, Accessories.NONE, Optional.of(new MountLook(3, false))))));
        assertThat(sink.last()).startsWith("GM|~").endsWith(";0;3;;");
        connection.notify(new CharacterNotification.MountChanged(new MountNotice.RiderChanged(
                new MapActor(CRA, Orientation.DEFAULT, Accessories.NONE, Optional.of(new MountLook(3, true))))));
        assertThat(sink.last()).as("a chameleon mount carries the rider's colours").startsWith("GM|~")
                .matches(".*;0;3,[0-9a-f]*,[0-9a-f]*,[0-9a-f]*;;");
    }

    @Test
    void mountsAndObjectsOfThePaddockAreShownWithTheMap() {
        MountModel ebony = new MountModel(3, "Dragodinde Ebène", 7808, List.of());
        Mount mount = new Mount(new MountId(7), CRA.id(), ebony, "Fulgur", Gender.FEMALE, 50, 600, MountPlace.PARK,
                OptionalInt.of(8743), false, Set.of(), OptionalInt.of(320), MountGauges.ADULT.withMaturity(400),
                Breeding.NONE);
        Ancestry ancestry = Ancestry.ofChild(new MountParent(10, Ancestry.UNKNOWN, Set.of()),
                new MountParent(20, Ancestry.UNKNOWN, Set.of()));
        Mount castrated = mount.with(new Breeding(true, 3, ancestry, Optional.empty()));
        assertThat(new MountResponse.Equipped(MountMapper.toView(new MountSheet(castrated, 500, 700, 0, 12))).encode())
                .startsWith("Re+7:3:10,20,,,,,,,,,,,,::").contains(":12:0:").endsWith(":-1,20:1:-1");
        BreedingItem slapper = new BreedingItem(7761, BreedingItemKind.SLAPPER, 1500);
        mounts.park = Optional.of(new MountPark(8743, 605, 10, 567, Map.of()));
        guildParks.sign = mounts.park.map(park -> new ParkSign(park, Optional.empty(), 0));
        mounts.parked = List.of(new MountSheet(mount, 500, 700));
        mounts.view = new MountUseCase.ParkView(
                List.of(new ParkedMount(mount, 320, Orientation.SOUTH_WEST, "Alinea")),
                List.of(LaidObject.fixture(454, slapper), new LaidObject(327, slapper, Optional.of(CRA.id()), 12)));
        GameSession session = session(Optional.of(CRA), true);
        session.onConnected();
        session.onMessage("ATgood");
        session.onMessage("AS9");
        session.onMessage("GC1");
        session.onMessage("GI");
        String parkedMount = "|+320;3;0;-1000007;Fulgur;-9;7002^50;Alinea;50;3";
        assertThat(sink.sent()).anyMatch(message -> message.startsWith("GM|") && message.contains(parkedMount));
        assertThat(sink.last()).isEqualTo("GDO+454;7761;1;1500;1500|327;7761;1;12;1500");

        session.onMessage("Rp-1000007");
        assertThat(sink.last()).startsWith("Rd7:3:").contains(":0:1250:0:0,10000:400,1000:");
        session.onMessage("eU1");
        assertThat(mounts.calls).containsExactly("call 1");

        connection.notify(new CharacterNotification.MountChanged(new MountNotice.ParkedMountMoving(new MountId(7),
                new MovementPath(320, List.of(new PathStep(Orientation.SOUTH_WEST, 338))))));
        assertThat(sink.last()).startsWith("GA0;1;-1000007;a");
        connection.notify(new CharacterNotification.MountChanged(new MountNotice.ParkedMountEmoting(new MountId(7), 4)));
        assertThat(sink.last()).isEqualTo("eUK-1000007|4");
        connection.notify(new CharacterNotification.MountChanged(
                new MountNotice.Told(MountMessage.WILD_MALE_FLED, " Fulgur", "-27,-40")));
        assertThat(sink.last()).isEqualTo("Im0111; Fulgur~-27,-40");
        connection.notify(new CharacterNotification.MountChanged(new MountNotice.LaidObjectUsed(454)));
        assertThat(sink.last()).isEqualTo("GDE|454;4");
        connection.notify(new CharacterNotification.MountChanged(new MountNotice.LaidObjectRemoved(327)));
        assertThat(sink.last()).isEqualTo("GDO-327");
        connection.notify(new CharacterNotification.MountChanged(new MountNotice.ParkedMountGone(new MountId(7))));
        assertThat(sink.last()).isEqualTo("GM|--1000007");
        connection.notify(new CharacterNotification.MountChanged(new MountNotice.Told(MountMessage.PARK_FULL)));
        assertThat(sink.last()).isEqualTo("Im1107");
    }

    @Test
    void friendsEnemiesEmotesSmileysAndDirections() {
        GameSession session = session(Optional.of(CRA), true);
        session.onConnected();
        session.onMessage("ATgood");
        session.onMessage("AS9");
        session.onMessage("GC1");

        session.onMessage("FL");
        assertThat(sink.last()).isEqualTo("FL|Bobby,mon ami;2;Archer;1;-1;;0;90;0;9|Absent");
        session.onMessage("iL");
        assertThat(sink.last()).isEqualTo("iL|");
        session.onMessage("FA%Bob");
        assertThat(sink.last()).isEqualTo("FAKBobby;?;Archer;?;-1;;0;90;0;9");
        session.onMessage("iAPersonne");
        assertThat(sink.last()).isEqualTo("iAEf");
        session.onMessage("FNBobby|voisin");
        assertThat(sink.last()).isEqualTo("BN");
        session.onMessage("iNBobby|");
        assertThat(notes).containsExactly("FRIEND Bobby voisin", "ENEMY Bobby ");
        session.onMessage("FDBobby");
        assertThat(sink.last()).isEqualTo("FDK");
        session.onMessage("iDBobby");
        assertThat(sink.last()).isEqualTo("iDK");
        session.onMessage("FDPersonne");
        assertThat(sink.last()).isEqualTo("FDEf");
        session.onMessage("FO-");
        assertThat(sink.last()).isEqualTo("FO-");

        session.onMessage("eU1");
        assertThat(sink.last()).isEqualTo("eUK9|1");
        session.onMessage("eU40");
        assertThat(sink.last()).isEqualTo("eUE");
        session.onMessage("BS4");
        assertThat(sink.last()).isEqualTo("cS9|4");
        session.onMessage("eD5");
        assertThat(sink.last()).isEqualTo("eD9|5");
    }

    @Test
    void itemsAreListedAtSelectionAndChangesReachTheClient() {
        ItemTemplate hat = new ItemTemplate(8243, "Coiffe du Bouftou", 16, ItemSuperType.HAT, 1, 5, 300, List.of());
        inventory = new Inventory(List.of(new Item(new ItemId(12), hat, 1, Optional.of(EquipmentSlot.HAT),
                List.of(ItemEffect.fixed(125, 20)))));
        GameSession session = session(Optional.of(CRA), true);
        session.onConnected();
        session.onMessage("ATgood");
        session.onMessage("AS9");
        assertThat(sink.sent()).contains("ASK|9|Archer|1|9|0|90|-1|-1|-1|c~2033~1~6~7d#14#0#0#0d0+20;", "Ow5|1000");

        session.onMessage("GC1");
        assertThat(sink.sent()).anyMatch(message -> message.startsWith("As0,0,110|0|0|0|"));
        session.onMessage("OM12|-1");
        assertThat(sink.last()).isEqualTo("OM12|");
        session.onMessage("OM99|6");
        assertThat(sink.last()).isEqualTo("OAEL");
        session.onMessage("OM98|6");
        assertThat(sink.last()).isEqualTo("Im119");
        session.onMessage("Od12|1");
        assertThat(sink.last()).isEqualTo("OAE");
        session.onMessage("Od97|1");
        assertThat(sink.last()).as("a favorite is not destroyed").isEqualTo("Im1900");
        session.onMessage("OD12|2");
        assertThat(groundItems.dropped).containsExactly("12x2");
        groundItems.dropping = new InventoryResult.Refused(InventoryResult.Reason.NO_ROOM_ON_GROUND);
        session.onMessage("OD12|2");
        assertThat(sink.last()).isEqualTo("ODEF");
        groundItems.dropping = new InventoryResult.Refused(InventoryResult.Reason.NOT_DROPPABLE);
        session.onMessage("OD12|2");
        assertThat(sink.last()).isEqualTo("ODEE");
        session.onMessage("Ol12,1");
        session.onMessage("ET2|9");
        session.onMessage("OU77|||4");
        assertThat(exchanges).containsExactly("favorite 12 true", "transfer stored [9]", "use 77x4");
        session.onMessage("Of12|6|40");
        assertThat(sink.last()).as("an obese living item refuses food").isEqualTo("Im1163");
        session.onMessage("Ox12|6");
        session.onMessage("Os12|-1|3");
        assertThat(livingItemRequests).containsExactly("feed 12 40", "dissociate 12", "skin 12 3");
        connection.notify(new ItemNotification.ItemChanged(new Item(new ItemId(12), new ItemTemplate(8243,
                "Coiffe du Bouftou", 16, ItemSuperType.HAT, 1, 5, 300, List.of()), 1, Optional.of(EquipmentSlot.HAT),
                List.of(ItemEffect.fixed(970, 9234), ItemEffect.fixed(972, 3)))));
        assertThat(sink.last()).isEqualTo("OCKc~2033~1~6~3ca#0#0#2412,3cc#0#0#3");
        session.onMessage("OU77|");
        assertThat(sink.last()).isEqualTo("Im01;10");
        session.onMessage("OU77|42");
        assertThat(itemTargets).containsExactly("77 on 42");
        session.onMessage("OU12");
        assertThat(sink.last()).isEqualTo("OAE");
        // Fée d'artifice : le client vise une cellule, sans cible
        session.onMessage("OU66||250");
        assertThat(sink.last()).matches("GA0;228;\\d+;250,2900,11,8,2");

        connection.notify(new ItemNotification.ItemAdded(new Item(new ItemId(13), hat, 2, Optional.empty(),
                List.of())));
        connection.notify(new ItemNotification.ItemQuantityChanged(new ItemId(13), 1));
        connection.notify(new ItemNotification.ItemRemoved(new ItemId(13)));
        connection.notify(new ItemNotification.ItemsReceived(8243, 2));
        connection.notify(new ItemNotification.KamasReceived(150));
        connection.notify(new ItemNotification.PodsChanged(10, 1000));
        connection.notify(new MapNotification.AccessoriesChanged(new CharacterId(4), new Accessories(
                OptionalInt.of(40), OptionalInt.of(8243), OptionalInt.empty(), OptionalInt.empty(),
                OptionalInt.empty())));
        assertThat(sink.sent()).endsWith("OAKOd~2033~2~~", "OQ13|1", "OR13", "Im021;2~8243", "Im045;150",
                "Ow10|1000", "Oa4|28,2033,,,");
        connection.notify(new CharacterNotification.SpellLevelForgotten(4, 3));
        assertThat(sink.last()).isEqualTo("Im0154;4~3");
    }

    @Test
    void objectsOfTheSceneryAnswerLikeTheOriginalServer() {
        GameSession session = session(Optional.of(CRA), true);
        session.onConnected();
        session.onMessage("ATgood");
        session.onMessage("AS9");
        session.onMessage("GC1");
        session.onMessage("GI");
        assertThat(sink.sent()).as("houses of the map, then the empty well, before GDK")
                .containsSubsequence("hP68|Admin;0", "hP69|?;1", "GDF|301;3;0", "GDK");

        session.onMessage("GA500301;102");
        assertThat(sink.sent()).endsWith("GA0;501;9;301,1500,4", "GDF|301;2;0");
        session.onMessage("GKK0");

        session.onMessage("GA500120;6");
        assertThat(sink.last()).as("jobs do not exist yet").isEqualTo("Im0209");
        int before = sink.sent().size();
        session.onMessage("GA500120;179");
        assertThat(sink.sent()).as("unsupported skills say nothing").hasSize(before);

        session.onMessage("GA500250;185");
        assertThat(sink.sent()).endsWith("GA;2;9;", "GDM|7412|0711291819|", "fC0");

        // Clic sur une porte pendant la marche : on entre à l'arrivée.
        session.onMessage("GA001bfr");
        session.onMessage("GA500250;84");
        assertThat(houses.calls).containsExactly("welcome");
        session.onMessage("GKE0|337");
        assertThat(objectCalls).containsExactly("301;102", "120;6", "120;179", "250;185");
        assertThat(houses.calls).containsExactly("welcome", "use 250;84");
    }

    @Test
    void housesAnswerToTheirOwnMessages() {
        GameSession session = session(Optional.of(CRA), true);
        session.onConnected();
        session.onMessage("ATgood");
        session.onMessage("AS9");
        assertThat(sink.sent()).as("the client forgets its house when a character is chosen").contains("hL+68;1;0;0");
        session.onMessage("hB1000");
        assertThat(houses.calls).as("not in game yet").isEmpty();
        session.onMessage("GC1");
        session.onMessage("GI");

        for (String message : List.of("GA50798", "hB1000", "hS2000", "hV", "hQ12", "KK0|12______", "KK1|-", "KV")) {
            session.onMessage(message);
        }
        session.onDisconnected();

        assertThat(houses.calls).containsExactly("welcome", "indoors 98", "buy 1000", "price 2000", "close sale",
                "kick 12", "code 12______", "code ", "close code", "leave");
    }

    @Test
    void playersHideAndLookForEachOther() {
        GameSession session = session(Optional.of(CRA), true);
        session.onConnected();
        session.onMessage("ATgood");
        session.onMessage("AS9");
        session.onMessage("GC1");
        int start = sink.sent().size();

        for (String message : List.of("BYA", "BYA", "BYI", "BYI", "BWBob", "BWPersonne")) {
            session.onMessage(message);
        }

        assertThat(sink.sent().subList(start, sink.sent().size())).containsExactly("Im037", "Im038", "Im050", "Im051",
                "BWKBobby|2|Bob|0", "BWEPersonne");
    }

    @Test
    void marriedPlayersSeeTheirSpouseAmongTheirFriends() {
        GameSession session = session(Optional.of(CRA), true);
        session.onConnected();
        session.onMessage("ATgood");
        session.onMessage("AS9");
        session.onMessage("GC1");
        marriages.spouse = Optional.of(new MarriageUseCase.Spouse(CRA,
                Optional.of(new MarriageUseCase.Presence(7411, false)), true));
        int start = sink.sent().size();

        for (String message : List.of("FL", "GA6189", "GA6199", "FJC+", "FJS")) {
            session.onMessage(message);
        }
        session.onDisconnected();

        assertThat(marriages.calls).contains("answer true", "answer false", "follow true", "join", "leave");
        assertThat(sink.sent().subList(start, sink.sent().size())).filteredOn(sent -> sent.startsWith("FS"))
                .hasSize(2).first().asString().startsWith("FSArcher|90|").endsWith("|7411|1|0|1|9");
        assertThat(sink.sent()).as("the spouse is out of reach").anyMatch(sent -> sent.startsWith("Im179"));

        connection.notify(new PartyNotification.MarriageAsked(9, 4, -3));
        connection.notify(new PartyNotification.MarriageConcluded(9, 4, -3, true));
        connection.notify(new PartyNotification.MarriageConcluded(9, 4, -3, false));
        connection.notify(new PartyNotification.Divorced("Ami"));
        assertThat(sink.sent().subList(sink.sent().size() - 4, sink.sent().size())).containsExactly(
                "GA;617;9;9,4,-3", "GA;618;9;9,4,-3", "GA;619;9;9,4,-3", "Im047;Ami");
    }

    @Test
    void missingMapIsReportedAndNothingIsLeftBehind() {
        GameSession session = session(Optional.of(CRA), false);
        session.onConnected();
        session.onMessage("ATgood");
        session.onMessage("AS9");
        session.onMessage("GC1");
        session.onMessage("GI");
        session.onDisconnected();

        assertThat(sink.last()).contains("Carte 7411 introuvable");
        assertThat(left).isEmpty();
    }

    @Test
    void signsAndPostersAreReadOnArrivalOrFromWhereOneStands() {
        GameSession session = session(Optional.of(CRA), true);
        session.onConnected();
        session.onMessage("ATgood");
        session.onMessage("AS9");
        session.onMessage("GC1");
        session.onMessage("GA001bfr");
        assertThat(documents.calls).isEmpty();
        staysOnMap = true;
        session.onMessage("GKK0");
        session.onMessage("GA001baa");
        assertThat(documents.calls).containsExactly("read 337", "read 0");

        session.onMessage("GA001bfr");
        session.onMessage("GKE0|330");
        session.onMessage("GA03429");
        session.onMessage("dV");
        assertThat(sink.last()).isEqualTo("dV");
        assertThat(documents.calls).as("an interrupted walk reads nothing").hasSize(3).endsWith("quest 29");

        session.onMessage("GA001bfr");
        session.onMessage("GI");
        session.onMessage("GA001baa");
        assertThat(documents.calls).as("a teleportation ends the walk").hasSize(4).endsWith("read 0");

        connection.notify(new MapNotification.DocumentOpened(
                new ReadableDocument(61, "0802081743", OptionalInt.of(29))));
        assertThat(sink.last()).isEqualTo("dCK61_0802081743");
    }

    @Test
    void aRefusedCreationSaysWhy() {
        GameSession session = session(Optional.of(CRA), true);
        session.onConnected();
        session.onMessage("ATgood");

        Map<CreateCharacterResult, String> answers = new LinkedHashMap<>();
        answers.put(new CreateCharacterResult.InvalidName(), "AAEa");
        answers.put(new CreateCharacterResult.NameAlreadyTaken(), "AAEa");
        answers.put(new CreateCharacterResult.AccountFull(), "AAEf");
        answers.put(new CreateCharacterResult.InvalidAppearance(), "AAEF");
        answers.put(new CreateCharacterResult.Vetoed("plugin"), "AAEF");
        answers.forEach((result, answer) -> {
            creation = result;
            int before = sink.sent().size();
            session.onMessage("AAname|1|0|-1|-1|-1");
            assertThat(sink.sent().subList(before, sink.sent().size())).as(result.toString()).containsExactly(answer);
        });
    }

    @Test
    void aCreatedOrDeletedCharacterRefreshesTheList() {
        GameSession session = session(Optional.of(CRA), true);
        session.onConnected();
        session.onMessage("ATgood");
        session.onMessage("AL");
        String list = sink.last();
        assertThat(list).startsWith("ALK");

        creation = new CreateCharacterResult.Created(CRA);
        session.onMessage("AAname|1|0|-1|-1|-1");
        assertThat(sink.sent()).endsWith("AAK", list);

        deletion = new DeleteCharacterResult.Deleted();
        int before = sink.sent().size();
        session.onMessage("AD9|");
        assertThat(sink.sent().subList(before, sink.sent().size())).containsExactly(list);

        deletion = new DeleteCharacterResult.WrongSecretAnswer();
        session.onMessage("AD9|wrong");
        assertThat(sink.last()).isEqualTo("ADE");
        assertThat(deletedIds).containsExactly(9L, 9L);
    }

    @Test
    void anExchangeThatCannotOpenIsRefusedWithItsReason() {
        GameSession session = session(Optional.of(CRA), true);
        session.onConnected();
        session.onMessage("ATgood");
        session.onMessage("AS9");
        session.onMessage("GC1");

        Map<String, String> refusals = new LinkedHashMap<>();
        refusals.put("ER0|-7", "EREE");
        refusals.put("ER0|99999999999", "EREE");
        refusals.put("ER1|0", "EREE");
        refusals.put("ER1|-4", "EREE");
        refusals.put("ER1|6", "EREE");
        refusals.put("ER1|5", "EREO");
        refusals.put("ER2|-7", "EREE");
        refusals.put("ER18|-7", "EREE");
        refusals.put("ER8|-7", "EREE");
        refusals.put("ER9|-7", "EREE");
        refusals.put("ER17|-7", "EREE");
        refusals.put("ER15|", "EREE");
        refusals.put("ER12|12|44", "ERET");
        refusals.forEach((request, refusal) -> {
            int before = sink.sent().size();
            session.onMessage(request);
            assertThat(sink.sent().subList(before, sink.sent().size())).as(request).containsExactly(refusal);
        });
        assertThat(exchanges).as("an id out of range never reaches the shops").contains("barter with -7")
                .noneMatch(call -> call.contains("99999999999"));
    }

    @Test
    void aRefusedFightActionIsToldAndAnAcceptedOneStaysSilent() {
        GameSession session = session(Optional.of(CRA), true);
        session.onConnected();
        session.onMessage("ATgood");
        session.onMessage("AS9");
        session.onMessage("GC1");
        fightCalls.clear();

        int before = sink.sent().size();
        session.onMessage("GA90012");
        session.onMessage("GA90612");
        session.onMessage("GA303241");
        assertThat(sink.sent()).as("nothing to add when the fight takes the action").hasSize(before);

        for (String refused : List.of("GA3030", "GA9035;12")) {
            before = sink.sent().size();
            session.onMessage(refused);
            assertThat(sink.sent().subList(before, sink.sent().size())).as(refused).containsExactly("GA;0");
        }
        assertThat(fightCalls).containsExactly("challenge 12", "aggress 12", "weapon on 241", "weapon on 0",
                "join 5 12");
    }

    @Test
    void theButtonsOfAFightReachItAndItsOptionsShowOnTheMap() {
        GameSession session = session(Optional.of(CRA), true);
        session.onConnected();
        session.onMessage("ATgood");
        session.onMessage("AS9");
        session.onMessage("GC1");
        fightCalls.clear();

        session.onMessage("fN");
        session.onMessage("fP");
        session.onMessage("fH");
        session.onMessage("Gf250");
        session.onMessage("Gdi3");
        assertThat(fightCalls).containsExactly("option CLOSED", "option PARTY_ONLY", "option HELP_WANTED",
                "cell 250", "target of 3");
        session.onMessage("GA9035;0");
        assertThat(sink.last()).isEqualTo("GA;903;;f");
        session.onMessage("GA9035;1");
        assertThat(sink.last()).isEqualTo("GA;903;;t");

        connection.notify(new FightNotification.TeamOptionChanged(TeamOption.CLOSED, true));
        connection.notify(new FightNotification.TeamOptionChanged(TeamOption.PARTY_ONLY, false));
        connection.notify(new FightNotification.TeamOptionChanged(TeamOption.HELP_WANTED, true));
        connection.notify(new FightFlagNotification.FlagOptionChanged(12, TeamOption.CLOSED, true));
        connection.notify(new FightFlagNotification.FlagOptionChanged(12, TeamOption.PARTY_ONLY, true));
        connection.notify(new FightFlagNotification.FlagOptionChanged(12, TeamOption.HELP_WANTED, false));
        connection.notify(new FightNotification.CellPointed(12, 250));
        assertThat(sink.sent()).endsWith("Im095", "Im094", "Im0103", "Go+A12", "Go+P12", "Go-H12", "Gf12|250");
    }

    @Test
    void fightsOfTheMapAreListedAndWatched() {
        GameSession session = session(Optional.of(CRA), true);
        session.onConnected();
        session.onMessage("ATgood");
        session.onMessage("AS9");
        session.onMessage("GC1");
        int before = sink.sent().size();

        session.onMessage("fL");
        assertThat(sink.last()).startsWith("fL5;-1;0,0,1;1,0,2|6;").endsWith(";0,0,1;0,0,1");
        session.onMessage("fD5");
        assertThat(sink.last()).isEqualTo("fD5|Cra~12|31~2;31~4");
        session.onMessage("fD7");
        session.onMessage("GA9035");
        session.onMessage("GA9765;12");
        session.onMessage("fS");
        assertThat(sink.sent()).as("nothing to say when it works").hasSize(before + 2);
        assertThat(fightsToWatch.calls).containsExactly("watch 5", "watch player 12", "toggle");

        fightsToWatch.result = WatchFightUseCase.WatchResult.REFUSED;
        session.onMessage("GA9035");
        assertThat(sink.sent()).endsWith("GA;0", "Im157");
        fightsToWatch.result = WatchFightUseCase.WatchResult.ELSEWHERE;
        session.onMessage("GA9035");
        assertThat(sink.last()).contains("autre carte");

        connection.notify(new FightNotification.FightWatched(FightType.PVM));
        connection.notify(new FightNotification.SpectatorArrived("Ami"));
        connection.notify(new FightNotification.SpectatorsAllowed(false));
        connection.notify(new FightNotification.SpectatorsAllowed(true));
        connection.notify(new FightFlagNotification.FlagClosedToSpectators(12, true));
        connection.notify(new FightFlagNotification.FightCountChanged(3));
        assertThat(sink.sent()).endsWith("GJK2|0|0|1|0|4", "ILF0", "Im036;Ami", "Im040", "Im039", "Go+S12", "fC3");
    }

    @Test
    void partyRequestsGoToThePartyAndItsNewsReachTheClient() {
        GameSession session = session(Optional.of(CRA), true);
        session.onConnected();
        session.onMessage("ATgood");
        session.onMessage("AS9");
        session.onMessage("GC1");
        int before = sink.sent().size();

        session.onMessage("PIAmi");
        session.onMessage("PIAbsent");
        session.onMessage("PA");
        session.onMessage("PR");
        session.onMessage("PV12");
        session.onMessage("PV");
        session.onMessage("PL12");
        session.onMessage("PF+12");
        session.onMessage("PG-12");
        session.onMessage("PW");
        assertThat(partyCalls).containsExactly("invite Ami", "invite Absent", "accept", "refuse", "kick 12", "leave",
                "promote 12", "follow 12", "all stop following 12", "locate");
        assertThat(sink.sent().subList(before, sink.sent().size()))
                .containsExactly("PIEnAbsent", "GA;0", "GA;0", "BN", "BN");

        int start = sink.sent().size();
        connection.notify(new PartyNotification.PartyInvited("Ami", "Cra"));
        connection.notify(new PartyNotification.PartyJoined("Ami", 4, List.of(
                new PartyNotification.PartyMember(CRA, Accessories.NONE, 50, 55, 120, 100))));
        connection.notify(new PartyNotification.PartyMemberLeft(4));
        connection.notify(new PartyNotification.PartyLeaderChanged(9));
        connection.notify(new PartyNotification.PartyLeft(OptionalLong.of(4)));
        List<String> sent = sink.sent().subList(start, sink.sent().size());
        assertThat(sent).hasSize(7);
        assertThat(sent.subList(0, 3)).containsExactly("PIKAmi|Cra", "PCKAmi", "PL4");
        assertThat(sent.get(3)).startsWith("PM+9;").contains(";50,55;").endsWith(";120;100;0");
        assertThat(sent.subList(4, 7)).containsExactly("PM-4", "PL9", "PV4");

        int next = sink.sent().size();
        connection.notify(new PartyNotification.PartyMemberChanged(
                new PartyNotification.PartyMember(CRA, Accessories.NONE, 20, 55, 120, 100)));
        connection.notify(new PartyNotification.PartyMemberFollowed(OptionalLong.of(4),
                Optional.of(new MapCoordinates(-3, 5, 1))));
        connection.notify(new PartyNotification.FollowedMemberMoved(new MapCoordinates(-2, 5, 1)));
        connection.notify(new PartyNotification.PartyMemberFollowed(OptionalLong.empty(), Optional.empty()));
        connection.notify(new PartyNotification.PartyLocated(List.of(
                new PartyNotification.MemberLocation(4, "Ami", 7411, new MapCoordinates(-3, 5, 1)),
                new PartyNotification.MemberLocation(9, "Cra", 7412, new MapCoordinates(-2, 5, 1)))));
        assertThat(sink.sent().get(next)).startsWith("PM~9;").contains(";20,55;");
        assertThat(sink.sent().subList(next + 1, sink.sent().size())).containsExactly("PFK4", "IC-3|5", "IC-2|5",
                "PFK", "IC|", "IH-3;5;7411;2;4;Ami|-2;5;7412;2;9;Cra");
    }

    @Test
    void achievementsAreShownWithTheCharacterAndTheirRewardsClaimed() {
        GameSession session = session(Optional.of(CRA), true);
        session.onConnected();
        session.onMessage("ATgood");
        session.onMessage("AS9");
        assertThat(sink.sent()).contains("jS10", "jI543;5;0|8;-1;0;20:1");
        session.onMessage("GC1");
        int before = sink.sent().size();
        session.onMessage("jR543");
        assertThat(sink.sent()).hasSize(before);
        session.onMessage("jR-1");
        assertThat(sink.sent().getLast()).contains(AchievementHandler.EXPERIENCE_LOCKED_NOTICE);
    }

    /** Un succès obtenu, un autre commencé ; tout réclamer échoue, l'expérience étant verrouillée. */
    private static final class FakeAchievements implements AchievementsUseCase {
        @Override
        public AchievementOverview overview(CharacterId characterId) {
            return new AchievementOverview(10,
                    List.of(new AchievementOverview.Earned(543, Instant.ofEpochMilli(5), true)),
                    Map.of(8, Map.of(20, 1)));
        }

        @Override
        public ClaimResult claim(CharacterId characterId, OptionalInt achievementId) {
            return achievementId.isPresent() ? ClaimResult.CLAIMED : ClaimResult.EXPERIENCE_LOCKED;
        }
    }

    @Test
    void theRequestsOfAPluginReachItOnlyOnceInGameAndItsMessagesReachTheClient() {
        GameSession session = session(Optional.of(CRA), true);
        session.onConnected();
        session.onMessage("ATgood");
        session.onMessage("YT2|early");
        session.onMessage("AS9");
        session.onMessage("YT2|early");
        session.onMessage("GC1");
        session.onMessage("YT2|sql1");
        session.onMessage("?!unknown");
        session.onMessage("GI");
        assertThat(extensionPackets).as("the server keeps the requests it knows")
                .containsExactly("9 YT2|sql1", "9 ?!unknown");

        connection.notify(new ExtensionNotification("tC"));
        assertThat(sink.last()).isEqualTo("tC");
    }
}
