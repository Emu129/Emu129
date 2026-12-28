package fr.emu129.bootstrap.config;

import java.security.SecureRandom;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import fr.emu129.application.port.in.account.AuthenticateAccountUseCase;
import fr.emu129.application.port.in.account.IssueGameTicketUseCase;
import fr.emu129.application.port.in.account.LoginTokenUseCase;
import fr.emu129.application.port.in.account.RedeemGameTicketUseCase;
import fr.emu129.application.port.in.achievement.AchievementsUseCase;
import fr.emu129.application.port.in.admin.AdminConsoleUseCase;
import fr.emu129.application.port.in.character.AfterlifeUseCase;
import fr.emu129.application.port.in.character.ChooseTitleUseCase;
import fr.emu129.application.port.in.character.CountCharactersUseCase;
import fr.emu129.application.port.in.character.CreateCharacterUseCase;
import fr.emu129.application.port.in.character.DeleteCharacterUseCase;
import fr.emu129.application.port.in.character.ListCharactersUseCase;
import fr.emu129.application.port.in.character.ProgressCharacterUseCase;
import fr.emu129.application.port.in.character.SelectCharacterUseCase;
import fr.emu129.application.port.in.character.ShowWingsUseCase;
import fr.emu129.application.port.in.character.SuggestCharacterNameUseCase;
import fr.emu129.application.port.in.chat.ChatCommandUseCase;
import fr.emu129.application.port.in.exchange.AuctionUseCase;
import fr.emu129.application.port.in.exchange.ExchangeUseCase;
import fr.emu129.application.port.in.exchange.JointCraftUseCase;
import fr.emu129.application.port.in.exchange.JointForgeUseCase;
import fr.emu129.application.port.in.exchange.MerchantUseCase;
import fr.emu129.application.port.in.exchange.MountBagUseCase;
import fr.emu129.application.port.in.fight.FightUseCase;
import fr.emu129.application.port.in.fight.WatchFightUseCase;
import fr.emu129.application.port.in.conquest.ConquestUseCase;
import fr.emu129.application.port.in.game.DescribeMapUseCase;
import fr.emu129.application.port.in.game.EnterGameUseCase;
import fr.emu129.application.port.in.game.LeaveGameUseCase;
import fr.emu129.application.port.in.game.MoveUseCase;
import fr.emu129.application.port.in.game.RollDiceUseCase;
import fr.emu129.application.port.in.game.SpeakUseCase;
import fr.emu129.application.port.in.guild.GuildUseCase;
import fr.emu129.application.port.in.guild.TaxCollectorUseCase;
import fr.emu129.application.port.in.house.GuildHouseUseCase;
import fr.emu129.application.port.in.house.HouseUseCase;
import fr.emu129.application.port.in.hunt.HuntUseCase;
import fr.emu129.application.port.in.item.DropItemsUseCase;
import fr.emu129.application.port.in.item.ManageEquipmentSetsUseCase;
import fr.emu129.application.port.in.item.ManageInventoryUseCase;
import fr.emu129.application.port.in.item.ManageItemShortcutsUseCase;
import fr.emu129.application.port.in.item.ManageLivingItemsUseCase;
import fr.emu129.application.port.in.mount.GuildParkUseCase;
import fr.emu129.application.port.in.mount.MountUseCase;
import fr.emu129.application.port.in.npc.TalkToNpcUseCase;
import fr.emu129.application.port.in.quest.QuestJournalUseCase;
import fr.emu129.application.port.in.social.ExpressUseCase;
import fr.emu129.application.port.in.social.ManageContactsUseCase;
import fr.emu129.application.port.in.social.AvailabilityUseCase;
import fr.emu129.application.port.in.social.MarriageUseCase;
import fr.emu129.application.port.in.social.PartyUseCase;
import fr.emu129.application.port.in.world.ReadDocumentUseCase;
import fr.emu129.application.port.in.world.UseInteractiveObjectUseCase;
import fr.emu129.application.port.in.world.UseZaapUseCase;
import fr.emu129.application.port.in.world.UseZaapiUseCase;
import fr.emu129.application.port.out.GameServerLink;
import fr.emu129.network.account.ConnectionRegistry;
import fr.emu129.network.game.GameSession;
import fr.emu129.network.game.GameSettings;
import fr.emu129.network.game.GameUseCases;
import fr.emu129.network.game.LocalGameServerLink;
import fr.emu129.network.login.LoginConnections;
import fr.emu129.network.login.LoginSession;
import fr.emu129.network.login.LoginSettings;
import fr.emu129.network.login.LoginUseCases;
import fr.emu129.network.transport.TcpServer;
import fr.emu129.network.transport.TcpServerSettings;

/** Câblage des deux serveurs TCP. Leur démarrage est piloté par {@link ServersLifecycle}. */
@Configuration(proxyBeanMethods = false)
class NetworkConfiguration {

    /** Les connexions au serveur de jeu ; celles au serveur de connexion restent chez {@link LoginConnections}. */
    @Bean
    ConnectionRegistry gameConnections() {
        return new ConnectionRegistry("game");
    }

    @Bean
    GameServer gameServer(EmuProperties properties, ConnectionRegistry gameConnections,
                          RedeemGameTicketUseCase redeemGameTicket,
                          ListCharactersUseCase listCharacters, CreateCharacterUseCase createCharacter,
                          DeleteCharacterUseCase deleteCharacter, SelectCharacterUseCase selectCharacter,
                          SuggestCharacterNameUseCase suggestCharacterName, EnterGameUseCase enterGame,
                          DescribeMapUseCase describeMap, LeaveGameUseCase leaveGame, SpeakUseCase speak,
                          RollDiceUseCase rollDice, MoveUseCase move, AdminConsoleUseCase adminConsole,
                          TalkToNpcUseCase talkToNpc,
                          UseZaapUseCase useZaap, UseInteractiveObjectUseCase useInteractiveObject,
                          ManageContactsUseCase manageContacts,
                          ExpressUseCase express, ManageInventoryUseCase manageInventory,
                          DropItemsUseCase dropItems,
                          ManageLivingItemsUseCase livingItems,
                          ExchangeUseCase exchange, ProgressCharacterUseCase progressCharacter,
                          FightUseCase fight, PartyUseCase party, MountUseCase mounts,
                          ChatCommandUseCase chatCommands, QuestJournalUseCase quests,
                          ChooseTitleUseCase titles, ManageEquipmentSetsUseCase equipmentSets,
                          ManageItemShortcutsUseCase itemShortcuts, AuctionUseCase auctions,
                          MerchantUseCase merchants, UseZaapiUseCase useZaapi,
                          AfterlifeUseCase afterlife, JointCraftUseCase jointCrafts,
                          JointForgeUseCase jointForges,
                          AchievementsUseCase achievements, MountBagUseCase mountBags,
                          WatchFightUseCase watchFights, ReadDocumentUseCase documents,
                          GuildUseCase guilds, TaxCollectorUseCase taxCollectors, ShowWingsUseCase showWings,
                          HouseUseCase houses, MarriageUseCase marriages, GuildParkUseCase guildParks,
                          GuildHouseUseCase guildHouses, ConquestUseCase conquest, HuntUseCase hunts,
                          AvailabilityUseCase availability) {
        GameSettings settings = new GameSettings(properties.login().serverId(), properties.login().subscriptionMillis(),
                properties.game().welcomeMessage(), properties.game().welcomeColor());
        GameUseCases useCases = new GameUseCases(redeemGameTicket, listCharacters, createCharacter, deleteCharacter,
                selectCharacter, suggestCharacterName, enterGame, describeMap, leaveGame, speak, rollDice, move,
                adminConsole, talkToNpc, useZaap, useInteractiveObject, manageContacts, express, manageInventory,
                dropItems, livingItems, exchange, progressCharacter, fight, party, mounts, chatCommands, quests, titles,
                equipmentSets, itemShortcuts, auctions, merchants, useZaapi, afterlife,
                jointCrafts, jointForges, achievements, mountBags, watchFights, documents, guilds,
                taxCollectors, showWings, houses, marriages, guildParks, guildHouses, conquest, hunts,
                availability);
        return new GameServer(new TcpServer(tcpSettings("game", properties, properties.game().port()),
                sink -> new GameSession(sink, settings, useCases, gameConnections)));
    }

    /** Seul lien entre les deux serveurs, avec les tickets : à remplacer quand ils auront chacun leur processus. */
    @Bean
    GameServerLink gameServerLink(GameServer gameServer, CountCharactersUseCase countCharacters,
                                  ConnectionRegistry gameConnections) {
        return new LocalGameServerLink(gameServer.server()::boundPort, countCharacters, gameConnections);
    }

    @Bean
    LoginConnections loginConnections(GameServerLink gameServer) {
        return new LoginConnections(gameServer);
    }

    @Bean
    LoginServer loginServer(EmuProperties properties, GameServerLink gameServer, LoginConnections loginConnections,
                            AuthenticateAccountUseCase authenticateAccount,
                            IssueGameTicketUseCase issueGameTicket, LoginTokenUseCase loginTokens) {
        EmuProperties.Login login = properties.login();
        LoginSettings settings = new LoginSettings(login.clientVersion(), login.serverId(), login.subscriptionMillis(),
                properties.network().publicAddress(), login.encryptedAddress());
        LoginUseCases useCases = new LoginUseCases(authenticateAccount, issueGameTicket, loginTokens);
        SecureRandom random = new SecureRandom();
        return new LoginServer(new TcpServer(tcpSettings("login", properties, login.port()),
                sink -> new LoginSession(sink, settings, useCases, gameServer, random, loginConnections)));
    }

    @Bean
    ServersLifecycle serversLifecycle(LoginServer loginServer, GameServer gameServer) {
        return new ServersLifecycle(loginServer, gameServer);
    }

    private static TcpServerSettings tcpSettings(String name, EmuProperties properties, int port) {
        EmuProperties.Network network = properties.network();
        return new TcpServerSettings(name, network.bindAddress(), port, network.maxFrameLength(),
                network.idleTimeout());
    }

    /** Distingue les deux serveurs pour l'injection. */
    record LoginServer(TcpServer server) {
    }

    /** Distingue les deux serveurs pour l'injection. */
    record GameServer(TcpServer server) {
    }
}
