package org.icore.game.tool;

import java.util.HashMap;
import java.util.Map;

import org.icore.client.Player;
import org.icore.common.SocketManager;
import org.icore.kernel.Config;

public class ParseTool {

	//Variables
	public static Map<Integer, Integer> shopStore = new HashMap<Integer, Integer>();
	public static boolean isFirstLoad = false;
	//Available reloaded packets
	public static String storePacket = "102";

	public static void parsePacket(String packet, Player _perso) {

		if (_perso == null) return;

		switch(packet.charAt(0)) {
		case '1':
			switch(packet.charAt(1)) {
			case '0':
				switch (packet.charAt(2)) 
				{
				case '1': /** Vote System **/

					if (packet.substring(3).equals("VOTE")) {
						FunctionTool.checkVote(_perso);
					}
					break;
				case '2': /** Shop System **/

					if (packet.substring(3).equals("SHOP")) {
						SendTool.sendShopStore(_perso);

					} 
					else if (packet.substring(3).equals("NBPTS")) { 
						SendTool.sendPointsByUser(_perso);

					} 
					else if (packet.substring(3).contains("BUY")) {
						try {
							String [] mySplit = packet.replace("102BUY", "").split("\\|");
							int itemTemplate = Integer.parseInt(mySplit[0].toString());
							int quantity = Integer.parseInt(mySplit[1].toString());
							
							if (quantity <= 0)
								SocketManager.GAME_SEND_MESSAGE(_perso, "La quantité désirée est incorrecte !", Config.CONFIG_MOTD_COLOR);
							FunctionTool.shopItemExecute(itemTemplate, quantity,  _perso);
								
						}
						catch(Exception e){e.printStackTrace();}
					}
					break;
				case '3': /** Ladder System: Retiré pour le moment **/

					if (packet.substring(3).equals("HONOR")) {
						SendTool.sendHonorLadder(_perso);

					} 
					else if (packet.substring(3).equals("EXP")) {
						SendTool.sendExpLadder(_perso);

					} 
					else if (packet.substring(3).equals("VOTE")) {
						SendTool.sendVoteLadder(_perso);
					}
					break;
				}
				break;
			case '1': /** Kolizeum Interface **/
				switch (packet.charAt(2)) 
				{
				case 0:
					SendTool.sendKolizeumInfos(_perso);
					break;
				case 1:
					int id = Integer.parseInt(packet.replace("111|", ""));
					SendTool.joinTeam(_perso, id);
					break;
				case 2:
					SendTool.exitKolizeum(_perso);
					break;
				case 3:
					SendTool.joinGroupTeam(_perso);
					break;
				case 4:
					SendTool.createKoliTeam(_perso);
					break;
				}
				break;
			}
			break;
		}
	}
}
