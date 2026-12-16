package org.icore.client.check;

import org.icore.client.Player;
import org.icore.common.SocketManager;
import org.icore.common.World;
import org.icore.kernel.Config;

public class CheatCheck {

	public static boolean verif(String packet, Player p)
	{
		if(packet.contains("-")) {
			for (Player pp: World.getOnlinePersos())
			{
				if (pp.get_compte().get_gmLvl() > 0)
					SocketManager.GAME_SEND_MESSAGE(pp, "ATTENTION ! Le système anti triche du serveur a détecté ce joueur: "+p.get_name()+" comme étant potentiellement dangereux (Tentative de décuplication d'item). Prenez les mesures nécessaires !", Config.CONFIG_MOTD_COLOR);
			}
			return true;
		}
		return false;
	}
	
}
