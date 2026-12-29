package fr.emu129.network.game;

import java.util.Objects;

import fr.emu129.application.port.in.account.RecordConnectionUseCase;
import fr.emu129.application.port.in.account.RedeemGameTicketUseCase;
import fr.emu129.application.port.in.account.VipMembershipUseCase;
import fr.emu129.application.port.in.account.VipPerksUseCase;
import fr.emu129.application.port.in.achievement.AchievementsUseCase;
import fr.emu129.application.port.in.admin.AdminConsoleUseCase;
import fr.emu129.application.port.in.character.AfterlifeUseCase;
import fr.emu129.application.port.in.character.ChooseTitleUseCase;
import fr.emu129.application.port.in.character.CreateCharacterUseCase;
import fr.emu129.application.port.in.character.DeleteCharacterUseCase;
import fr.emu129.application.port.in.character.ListCharactersUseCase;
import fr.emu129.application.port.in.character.ProgressCharacterUseCase;
import fr.emu129.application.port.in.character.SelectCharacterUseCase;
import fr.emu129.application.port.in.character.ShowWingsUseCase;
import fr.emu129.application.port.in.character.SuggestCharacterNameUseCase;
import fr.emu129.application.port.in.chat.ChatCommandUseCase;
import fr.emu129.application.port.in.conquest.ConquestUseCase;
import fr.emu129.application.port.in.exchange.AuctionUseCase;
import fr.emu129.application.port.in.exchange.ExchangeUseCase;
import fr.emu129.application.port.in.exchange.JointCraftUseCase;
import fr.emu129.application.port.in.exchange.JointForgeUseCase;
import fr.emu129.application.port.in.exchange.MerchantUseCase;
import fr.emu129.application.port.in.exchange.MountBagUseCase;
import fr.emu129.application.port.in.fight.FightUseCase;
import fr.emu129.application.port.in.fight.WatchFightUseCase;
import fr.emu129.application.port.in.game.DescribeMapUseCase;
import fr.emu129.application.port.in.game.EnterGameUseCase;
import fr.emu129.application.port.in.game.ExtensionPacketUseCase;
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
import fr.emu129.application.port.in.social.AvailabilityUseCase;
import fr.emu129.application.port.in.social.ExpressUseCase;
import fr.emu129.application.port.in.social.ManageContactsUseCase;
import fr.emu129.application.port.in.social.MarriageUseCase;
import fr.emu129.application.port.in.social.PartyUseCase;
import fr.emu129.application.port.in.world.ReadDocumentUseCase;
import fr.emu129.application.port.in.world.UseInteractiveObjectUseCase;
import fr.emu129.application.port.in.world.UseZaapUseCase;
import fr.emu129.application.port.in.world.UseZaapiUseCase;

/** Cas d'usage dont le serveur de jeu a besoin. */
public record GameUseCases(RedeemGameTicketUseCase redeemGameTicket,
                           ListCharactersUseCase listCharacters,
                           CreateCharacterUseCase createCharacter,
                           DeleteCharacterUseCase deleteCharacter,
                           SelectCharacterUseCase selectCharacter,
                           SuggestCharacterNameUseCase suggestCharacterName,
                           EnterGameUseCase enterGame,
                           DescribeMapUseCase describeMap,
                           LeaveGameUseCase leaveGame,
                           SpeakUseCase speak,
                           RollDiceUseCase rollDice,
                           MoveUseCase move,
                           AdminConsoleUseCase adminConsole,
                           TalkToNpcUseCase talkToNpc,
                           UseZaapUseCase useZaap,
                           UseInteractiveObjectUseCase useInteractiveObject,
                           ManageContactsUseCase manageContacts,
                           ExpressUseCase express,
                           ManageInventoryUseCase manageInventory, DropItemsUseCase dropItems,
                           ManageLivingItemsUseCase livingItems,
                           ExchangeUseCase exchange,
                           ProgressCharacterUseCase progressCharacter,
                           FightUseCase fight,
                           PartyUseCase party,
                           MountUseCase mounts,
                           ChatCommandUseCase chatCommands,
                           QuestJournalUseCase quests,
                           ChooseTitleUseCase titles,
                           ManageEquipmentSetsUseCase equipmentSets,
                           ManageItemShortcutsUseCase itemShortcuts,
                           AuctionUseCase auctions,
                           MerchantUseCase merchants,
                           UseZaapiUseCase useZaapi, AfterlifeUseCase afterlife,
                           JointCraftUseCase jointCrafts, JointForgeUseCase jointForges,
                           AchievementsUseCase achievements, MountBagUseCase mountBags,
                           WatchFightUseCase watchFights, ReadDocumentUseCase documents, GuildUseCase guilds,
                           TaxCollectorUseCase taxCollectors, ShowWingsUseCase showWings, HouseUseCase houses,
                           MarriageUseCase marriages, GuildParkUseCase guildParks,
                           GuildHouseUseCase guildHouses, ConquestUseCase conquest, HuntUseCase hunts,
                           AvailabilityUseCase availability, RecordConnectionUseCase recordConnection,
                           VipMembershipUseCase vipMemberships, VipPerksUseCase vipPerks,
                           ExtensionPacketUseCase extensionPackets) {

    public GameUseCases {
        Objects.requireNonNull(redeemGameTicket, "redeemGameTicket");
        Objects.requireNonNull(listCharacters, "listCharacters");
        Objects.requireNonNull(createCharacter, "createCharacter");
        Objects.requireNonNull(deleteCharacter, "deleteCharacter");
        Objects.requireNonNull(selectCharacter, "selectCharacter");
        Objects.requireNonNull(suggestCharacterName, "suggestCharacterName");
        Objects.requireNonNull(enterGame, "enterGame");
        Objects.requireNonNull(describeMap, "describeMap");
        Objects.requireNonNull(leaveGame, "leaveGame");
        Objects.requireNonNull(speak, "speak");
        Objects.requireNonNull(rollDice, "rollDice");
        Objects.requireNonNull(move, "move");
        Objects.requireNonNull(adminConsole, "adminConsole");
        Objects.requireNonNull(talkToNpc, "talkToNpc");
        Objects.requireNonNull(useZaap, "useZaap");
        Objects.requireNonNull(useInteractiveObject, "useInteractiveObject");
        Objects.requireNonNull(manageContacts, "manageContacts");
        Objects.requireNonNull(express, "express");
        Objects.requireNonNull(manageInventory, "manageInventory");
        Objects.requireNonNull(dropItems, "dropItems");
        Objects.requireNonNull(livingItems, "livingItems");
        Objects.requireNonNull(exchange, "exchange");
        Objects.requireNonNull(progressCharacter, "progressCharacter");
        Objects.requireNonNull(fight, "fight");
        Objects.requireNonNull(watchFights, "watchFights");
        Objects.requireNonNull(documents, "documents");
        Objects.requireNonNull(showWings, "showWings");
        Objects.requireNonNull(party, "party");
        Objects.requireNonNull(mounts, "mounts");
        Objects.requireNonNull(mountBags, "mountBags");
        Objects.requireNonNull(chatCommands, "chatCommands");
        Objects.requireNonNull(quests, "quests");
        Objects.requireNonNull(titles, "titles");
        Objects.requireNonNull(equipmentSets, "equipmentSets");
        Objects.requireNonNull(itemShortcuts, "itemShortcuts");
        Objects.requireNonNull(auctions, "auctions");
        Objects.requireNonNull(merchants, "merchants");
        Objects.requireNonNull(useZaapi, "useZaapi");
        Objects.requireNonNull(afterlife, "afterlife");
        Objects.requireNonNull(jointCrafts, "jointCrafts");
        Objects.requireNonNull(jointForges, "jointForges");
        Objects.requireNonNull(achievements, "achievements");
        Objects.requireNonNull(guilds, "guilds");
        Objects.requireNonNull(taxCollectors, "taxCollectors");
        Objects.requireNonNull(houses, "houses");
        Objects.requireNonNull(marriages, "marriages");
        Objects.requireNonNull(guildParks, "guildParks");
        Objects.requireNonNull(guildHouses, "guildHouses");
        Objects.requireNonNull(conquest, "conquest");
        Objects.requireNonNull(hunts, "hunts");
        Objects.requireNonNull(availability, "availability");
        Objects.requireNonNull(recordConnection, "recordConnection");
        Objects.requireNonNull(vipMemberships, "vipMemberships");
        Objects.requireNonNull(vipPerks, "vipPerks");
        Objects.requireNonNull(extensionPackets, "extensionPackets");
    }
}
