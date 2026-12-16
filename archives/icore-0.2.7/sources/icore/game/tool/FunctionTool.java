package org.icore.game.tool;

import java.util.ArrayList;
import java.util.Map;

import org.icore.client.Account;
import org.icore.client.Player;
import org.icore.common.SocketManager;
import org.icore.common.World;
import org.icore.game.GameServer;
import org.icore.kernel.Config;

public class FunctionTool {

	public static void checkVote(Player perso) {

		Map<String, Long> lastIpTiming = GameServer.lastIpTiming;
		long timeLastVote = 0;
		String thanks = "Merci d'avoir voté ! Passez d'agréables moments sur notre serveur";
		
		if (GameServer.lastIpTiming.containsKey(perso.get_compte().get_curIP())){
			if(System.currentTimeMillis() - (lastIpTiming.get(perso.get_compte().get_curIP()))  < 7200000) {
				SocketManager.GAME_SEND_MESSAGE(perso, thanks, Config.CONFIG_MOTD_COLOR);
				return;
			} else
	        	lastIpTiming.put(perso.get_compte().get_curIP(), (long)-1);
		}
			
		timeLastVote = Util.loadLastVoteByAccount(timeLastVote, perso.get_compte());
		
		if (System.currentTimeMillis() - (timeLastVote*1000) > 7200000 || timeLastVote == 0){
			SendTool.sendVoteInfos(perso, true, "Attention\n\n Notre système ne détecte aucun vote\n N'oubliez pas de vous connecter avant de voter");
		} else {
			lastIpTiming.put(perso.get_compte().get_curIP(), System.currentTimeMillis());
			Util.updateAllIps(lastIpTiming);
			SocketManager.GAME_SEND_MESSAGE(perso, thanks, Config.CONFIG_MOTD_COLOR);
		}
	}

	public static void shopItemExecute(int templateID, int quantity, Player _perso) {
		
		int points = Util.loadPointsByAccount(_perso.get_compte());
		int price = Util.loadPriceByTemplateID(templateID) * quantity;
		
		if (price == 0) return;
		int diff = 0;
		
		if (points < price) {
			SocketManager.GAME_SEND_MESSAGE(_perso, "Vous n'avez pas assez de points, il vous manque "+ (price-points) + " points !", Config.CONFIG_MOTD_COLOR);
			return;
			
		} else {
			
			diff = (points - price);
			Util.updatePointsByAccount(_perso.get_compte(), diff);
			if (templateID > 0) {
				Util.addObjectToCharacter(_perso, templateID, quantity, true, price);
				SocketManager.GAME_SEND_MESSAGE(_perso, "Vous avez reçu l'objet <b>"+World.getObjTemplate(templateID).getName()+"</b> (x"+quantity+") au prix de <b>"+price+"</b> points et il vous reste actuellement <b>"+diff+"</b> points.", Config.CONFIG_MOTD_COLOR);
			return;
			} else {
				Util.addPackToCharacter(_perso, templateID);
				SocketManager.GAME_SEND_MESSAGE(_perso, "Vous avez reçu le pack '<b>"+getPackDescriptionByType(templateID)+"</b>' (x"+quantity+") au prix de <b>"+price+"</b> points et il vous reste actuellement <b>"+diff+"</b> points.", Config.CONFIG_MOTD_COLOR);
			}
		}
		
	}
	
	public static String loadTop10ByType(String type) {
		
		boolean isFirst = true;
		String packet = "";
		
		if (!type.equals("vote")) 
		{
			ArrayList<Player> player = Util.loadRankingByType(type);
			
			for (Player perso: player)
			{
				if (!isFirst) packet += "|";
				if (!type.equals("xp")) packet += perso.get_name() + ";" + perso.get_honor() + ";" + perso.get_lvl();
				else packet += perso.get_name() + ";" + perso.get_curExp() + ";" + perso.get_lvl();
				isFirst = false;
			}
		} 
		else 
		{
			ArrayList<Account> account = Util.loadRankingVote();
			for (Account a: account){
				int votes = Util.loadVotesByAccount(a);
				if (!isFirst) packet += "|";
				packet += a.get_pseudo() + ";" + votes;
				isFirst = false;
			}
		}
		
		return packet;
	}

	public static String getPackDescriptionByType(int type) {
		String description = "Error";
		type *= -1;
		
		switch (type){
			case 1:
				description = "Skunk pack: Monter de 1 levelUp";
				break;
			case 2:
				description = "Skunk pack: Obtenir 500 000 kamas";
				break;
			case 3:
				description = "Skunk pack: Obtenir le Grade 10";
				break;
			case 4:
				description = "Skunk pack: Devenir VIP (Voir .vip)";
				break;
			case 5:
				description = "Skunk pack: Devenir Mercenaire grade 10";
				break;
			case 6:
				description = "Skunk pack: Pack de sorts spéciaux";
				break;
			case 7:
				description = "Skunk pack: Réduction 100 Runes pa/pm";
		default:
			break;
		}
		
		return description;
	}

	public static String loadKolizeumInfos(Player _perso) {
		// TODO Auto-generated method stub
		return null;
	}
	
}
