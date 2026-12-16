package org.icore.game.exchange;

import org.icore.client.Player;
import org.icore.common.SocketManager;
import org.icore.common.World;

public class ExchangePlayer {

	public static void Exchange_accept(Player _perso)
	{
		if(_perso.get_isTradingWith() == 0)return;
		Player target = World.getPersonnage(_perso.get_isTradingWith());
		if(target == null)return;
		SocketManager.GAME_SEND_EXCHANGE_CONFIRM_OK(_perso.get_compte().getGameThread().get_out(),1);
		SocketManager.GAME_SEND_EXCHANGE_CONFIRM_OK(target.get_compte().getGameThread().get_out(),1);
		World.Exchange echg = new World.Exchange(target,_perso);
		_perso.setCurExchange(echg);
		_perso.set_isTradingWith(target.get_GUID());
		target.setCurExchange(echg);
		target.set_isTradingWith(_perso.get_GUID());
	}
}
