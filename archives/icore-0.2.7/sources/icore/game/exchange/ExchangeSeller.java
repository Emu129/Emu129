package org.icore.game.exchange;

import org.icore.client.Player;
import org.icore.client.check.CheatCheck;
import org.icore.common.SocketManager;

public class ExchangeSeller {

	public static void Exchange_onSellItem(String packet, Player _perso)
	{
		try
		{
			if (CheatCheck.verif(packet.substring(2), _perso))
				return;
			String[] infos = packet.substring(2).split("\\|");
			int guid = Integer.parseInt(infos[0]);
			int qua = Integer.parseInt(infos[1]);
			if(!_perso.hasItemGuid(guid))
			{
				SocketManager.GAME_SEND_SELL_ERROR_PACKET(_perso.get_compte().getGameThread().get_out());
				return;
			}
			_perso.sellItem(guid, qua);
		}catch(Exception e)
		{
			SocketManager.GAME_SEND_SELL_ERROR_PACKET(_perso.get_compte().getGameThread().get_out());
		}
	}
	
}
