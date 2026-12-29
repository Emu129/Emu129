package fr.emu129.bootstrap.startup.game;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.ServiceLoader;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.stereotype.Component;

import fr.emu129.application.port.in.admin.ConsoleReply;
import fr.emu129.application.port.in.admin.ConsoleReply.ConsoleLine;
import fr.emu129.application.port.out.CharacterQuestRepository;
import fr.emu129.application.port.out.ChatNotification;
import fr.emu129.application.port.out.ModuleDataRepository;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.admin.ConsoleCommand;
import fr.emu129.application.service.admin.ConsoleCommandRegistry;
import fr.emu129.application.service.character.SpellBars;
import fr.emu129.application.service.game.ExtensionMonsters;
import fr.emu129.application.service.game.ExtensionPackets;
import fr.emu129.application.service.game.ExtensionRules;
import fr.emu129.application.service.game.ExtensionSpells;
import fr.emu129.application.service.game.ExtensionWorld;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.bootstrap.config.EmuProperties;
import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.Spellbook;
import fr.emu129.domain.fight.AddedMap;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.item.UseAction;
import fr.emu129.domain.item.UseRule;
import fr.emu129.domain.monster.MonsterGradeStats;
import fr.emu129.domain.monster.MonsterLoot;
import fr.emu129.domain.monster.MonsterTemplate;
import fr.emu129.domain.npc.NpcAnswer;
import fr.emu129.domain.npc.NpcBarter;
import fr.emu129.domain.npc.NpcQuestion;
import fr.emu129.domain.npc.NpcSpawn;
import fr.emu129.domain.npc.NpcTemplate;
import fr.emu129.domain.npc.NpcTokenSale;
import fr.emu129.domain.quest.Quest;
import fr.emu129.domain.quest.QuestProgress;
import fr.emu129.domain.scene.ExitGuard;
import fr.emu129.domain.scene.Teleporter;
import fr.emu129.domain.spell.Spell;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.plugin.api.EventSubscriptions;
import fr.emu129.plugin.api.GamePlugin;
import fr.emu129.plugin.api.PluginCommand;
import fr.emu129.plugin.api.PluginContext;
import fr.emu129.plugin.api.PluginMonsters;
import fr.emu129.plugin.api.PluginPackets;
import fr.emu129.plugin.api.PluginPlayers;
import fr.emu129.plugin.api.PluginRules;
import fr.emu129.plugin.api.PluginSettings;
import fr.emu129.plugin.api.PluginSpells;
import fr.emu129.plugin.api.PluginStorage;
import fr.emu129.plugin.api.PluginWorld;

/** Découvre les plugins présents et installe ceux listés dans {@code emu.plugins.enabled}. */
@Component
class PluginInstaller implements SmartInitializingSingleton {

    private static final Logger LOGGER = LoggerFactory.getLogger(PluginInstaller.class);

    private final EmuProperties properties;
    private final EventSubscriptions subscriptions;
    private final ConsoleCommandRegistry console;
    private final PluginPackets packets;
    private final PluginSpells spells;
    private final PluginMonsters monsters;
    private final PluginWorld world;
    private final PluginPlayers players;
    private final PluginRules rules;
    private final ModuleDataRepository moduleData;

    PluginInstaller(EmuProperties properties, EventSubscriptions subscriptions, ConsoleCommandRegistry console,
                    ExtensionPackets extensionPackets, ExtensionSpells extensionSpells,
                    ExtensionMonsters extensionMonsters, ExtensionWorld extensionWorld, ExtensionRules extensionRules,
                    SpellBars spellBars,
                    CharacterQuestRepository quests, Inventories inventories, PresenceRegistry presence,
                    ModuleDataRepository moduleData) {
        this.properties = properties;
        this.subscriptions = subscriptions;
        this.console = console;
        this.packets = packetsOf(extensionPackets);
        this.spells = spellsOf(extensionSpells, spellBars);
        this.monsters = monstersOf(extensionMonsters);
        this.world = worldOf(extensionWorld);
        this.players = playersOf(quests, inventories, presence);
        this.rules = rulesOf(extensionRules);
        this.moduleData = moduleData;
    }

    @Override
    public void afterSingletonsInstantiated() {
        Set<String> enabled = Set.copyOf(properties.plugins().enabled());
        List<GamePlugin> available = ServiceLoader.load(GamePlugin.class).stream().map(ServiceLoader.Provider::get).toList();
        Set<String> availableIds = available.stream().map(GamePlugin::id).collect(Collectors.toSet());
        enabled.stream().filter(id -> !availableIds.contains(id))
                .forEach(id -> LOGGER.warn("Plugin '{}' is enabled but not found", id));

        available.stream().filter(plugin -> enabled.contains(plugin.id())).forEach(this::install);
        if (enabled.isEmpty()) {
            LOGGER.info("No plugin enabled: vanilla 1.29.1 rules");
        }
    }

    private static PluginPackets packetsOf(ExtensionPackets extensionPackets) {
        return new PluginPackets() {
            @Override
            public void receive(String prefix, Listener listener) {
                extensionPackets.reserve(prefix, listener::received);
            }

            @Override
            public void send(CharacterId player, String packet) {
                extensionPackets.send(player, packet);
            }
        };
    }

    private static PluginSpells spellsOf(ExtensionSpells extensionSpells, SpellBars spellBars) {
        return new PluginSpells() {
            @Override
            public void add(Spell spell) {
                extensionSpells.add(spell);
            }

            @Override
            public void replaceSpellsOf(Breed breed, List<Spell> replaced) {
                extensionSpells.replaceSpellsOf(breed, replaced);
            }

            @Override
            public void limitFightsToBar(int cells) {
                extensionSpells.limitFightsToBar(cells);
            }

            @Override
            public Spellbook spellbookOf(CharacterId character) {
                return spellBars.of(character);
            }

            @Override
            public boolean arrangeBar(CharacterId character, Map<Integer, Integer> spellsByCell) {
                return spellBars.arrange(character, spellsByCell);
            }
        };
    }

    private static PluginMonsters monstersOf(ExtensionMonsters extensionMonsters) {
        return new PluginMonsters() {
            @Override
            public void add(MonsterTemplate monster, List<MonsterGradeStats> grades) {
                extensionMonsters.add(monster, grades);
            }

            @Override
            public void addDrop(int monsterId, MonsterLoot.Drop drop) {
                extensionMonsters.addDrop(monsterId, drop);
            }

            @Override
            public void addDropToAll(MonsterLoot.Drop drop) {
                extensionMonsters.addDropToAll(drop);
            }

            @Override
            public void removeDrops(Collection<Integer> itemTemplateIds) {
                extensionMonsters.removeDrops(itemTemplateIds);
            }
        };
    }

    private static PluginWorld worldOf(ExtensionWorld extensionWorld) {
        return new PluginWorld() {
            @Override
            public void addItem(ItemTemplate item, List<UseAction> useActions) {
                extensionWorld.addItem(item, useActions);
            }

            @Override
            public void addUseRule(int itemId, UseRule rule) {
                extensionWorld.addUseRule(itemId, rule);
            }

            @Override
            public void addNpc(NpcTemplate npc) {
                extensionWorld.addNpc(npc);
            }

            @Override
            public void placeNpc(NpcSpawn spawn) {
                extensionWorld.placeNpc(spawn);
            }

            @Override
            public void addBarters(int npcTemplateId, List<NpcBarter> barters) {
                extensionWorld.addBarters(npcTemplateId, barters);
            }

            @Override
            public void addTokenSales(int npcTemplateId, List<NpcTokenSale> sales) {
                extensionWorld.addTokenSales(npcTemplateId, sales);
            }

            @Override
            public void addQuestion(NpcQuestion question) {
                extensionWorld.addQuestion(question);
            }

            @Override
            public void addQuestion(int id, Supplier<NpcQuestion> question) {
                extensionWorld.addQuestion(id, question);
            }

            @Override
            public void addAnswer(NpcAnswer answer) {
                extensionWorld.addAnswer(answer);
            }

            @Override
            public void addQuest(Quest quest) {
                extensionWorld.addQuest(quest);
            }

            @Override
            public void addExit(Teleporter exit) {
                extensionWorld.addExit(exit);
            }

            @Override
            public void guardExit(MapPosition location, ExitGuard guard) {
                extensionWorld.guardExit(location, guard);
            }

            @Override
            public void addMap(AddedMap map) {
                extensionWorld.addMap(map);
            }
        };
    }

    private static PluginPlayers playersOf(CharacterQuestRepository quests, Inventories inventories,
                                           PresenceRegistry presence) {
        return new PluginPlayers() {
            @Override
            public Set<Integer> startedQuests(CharacterId character) {
                return quests.load(character).stream().map(QuestProgress::questId).collect(Collectors.toUnmodifiableSet());
            }

            @Override
            public Set<Integer> finishedQuests(CharacterId character) {
                return quests.load(character).stream().filter(QuestProgress::finished).map(QuestProgress::questId)
                        .collect(Collectors.toUnmodifiableSet());
            }

            @Override
            public int carried(CharacterId character, int itemTemplateId) {
                return inventories.of(character).carried(itemTemplateId);
            }

            @Override
            public String nameOf(CharacterId character) {
                return presence.find(character).orElseThrow().character().name().value();
            }

            @Override
            public void announce(String text) {
                presence.all().forEach(player -> player.connection().notify(new ChatNotification.Announcement(text)));
            }
        };
    }

    private static PluginRules rulesOf(ExtensionRules extensionRules) {
        return new PluginRules() {
            @Override
            public void addPodsPerLevel(int pods) {
                extensionRules.addPodsPerLevel(pods);
            }

            @Override
            public void limitMonsterFightTeams(int players) {
                extensionRules.limitMonsterFightTeams(players);
            }

            @Override
            public void removeCharacteristicTiers() {
                extensionRules.removeCharacteristicTiers();
            }
        };
    }

    private PluginStorage storageOf(String module) {
        return new PluginStorage() {
            @Override
            public Map<String, String> of(CharacterId character) {
                return moduleData.find(character, module);
            }

            @Override
            public void put(CharacterId character, String name, String value) {
                moduleData.save(character, module, name, value);
            }

            @Override
            public void remove(CharacterId character, String name) {
                moduleData.delete(character, module, name);
            }

            @Override
            public Map<String, String> shared() {
                return moduleData.findShared(module);
            }

            @Override
            public void share(String name, String value) {
                moduleData.saveShared(module, name, value);
            }
        };
    }

    private void install(GamePlugin plugin) {
        PluginStorage storage = storageOf(plugin.id());
        Map<String, String> settings = properties.plugins().settings().getOrDefault(plugin.id(), Map.of());
        PluginSettings pluginSettings = new PluginSettings(settings);
        plugin.install(new PluginContext() {
            @Override
            public EventSubscriptions events() {
                return subscriptions;
            }

            @Override
            public PluginSettings settings() {
                return pluginSettings;
            }

            @Override
            public PluginPackets packets() {
                return packets;
            }

            @Override
            public PluginSpells spells() {
                return spells;
            }

            @Override
            public PluginMonsters monsters() {
                return monsters;
            }

            @Override
            public PluginWorld world() {
                return world;
            }

            @Override
            public PluginPlayers players() {
                return players;
            }

            @Override
            public PluginRules rules() {
                return rules;
            }

            @Override
            public PluginStorage storage() {
                return storage;
            }

            @Override
            public void addConsoleCommand(PluginCommand command) {
                console.add(ConsoleCommand.of(command.name(), command.usage(), command.description(),
                        (gameMaster, arguments) -> new ConsoleReply(command.action()
                                .run(gameMaster.character(), arguments).stream().map(ConsoleLine::info).toList(),
                                Optional.empty())));
            }
        });
        LOGGER.info("Plugin installed: {} ({})", plugin.id(), plugin.description());
    }
}
