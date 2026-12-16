package org.icore.game.parse;

import org.icore.client.Player;
import org.icore.common.Formulas;
import org.icore.common.SocketManager;
import org.icore.common.World;
import org.icore.game.exchange.ExchangeAction;
import org.icore.game.exchange.ExchangeAuction;
import org.icore.game.exchange.ExchangeJob;
import org.icore.game.exchange.ExchangeMount;
import org.icore.game.exchange.ExchangeNpc;
import org.icore.game.exchange.ExchangeObjectMove;
import org.icore.game.exchange.ExchangePlayer;
import org.icore.game.exchange.ExchangeSeller;
import org.icore.object.Gmap;

public class ParseExchange {

	public static void parseExchangePacket(String packet, Player _perso)
	{	
		switch(packet.charAt(1))
		{
			case 'A'://Accepter demande d'échange
				ExchangePlayer.Exchange_accept(_perso);
			break;
			case 'B'://Achat
				ExchangeNpc.Exchange_onBuyItem(packet, _perso);
			break;
			
			case 'H'://Demande prix moyen + catégorie
				ExchangeAuction.Exchange_HDV(packet, _perso);
			break;
			
			case 'K'://Ok
				Exchange_isOK(_perso);
			break;
			case 'L'://jobAction : Refaire le craft précedent
				ExchangeJob.Exchange_doAgain(_perso);
			break;
			
			case 'M'://Move (Ajouter//retirer un objet a l'échange)
				ExchangeObjectMove.Exchange_onMoveItem(packet, _perso);
			break;
			
			case 'q'://Mode marchand
				if(_perso.get_isTradingWith() > 0 || _perso.get_fight() != null || _perso.is_away())return;
		        if (_perso.get_curCarte().getStoreCount() == 5)
		        {
		        	SocketManager.GAME_SEND_Im_PACKET(_perso, "125;5");
		        	return;
		        }
		        if (_perso.parseStoreItemsList().isEmpty())
		        {
		        	SocketManager.GAME_SEND_Im_PACKET(_perso, "123");
		        	return;
		        }
		        int orientation = Formulas.getRandomValue(1, 3);
		        _perso.set_orientation(orientation);
		        Gmap map = _perso.get_curCarte();
		        _perso.set_showSeller(true);
		        World.addSeller(_perso);
		        _perso.get_compte().getGameThread().kick();
		        for(Player z : map.getPersos())
		        {
		        	if(z != null && z.isOnline())
		        		SocketManager.GAME_SEND_MERCHANT_LIST(z, z.get_curCarte().get_id());
		        }
			break;
			case 'r'://Rides => Monture
				ExchangeMount.Exchange_mountPark(packet, _perso);
			break;
			
			case 'R'://liste d'achat NPC
				ExchangeAction.Exchange_start(packet, _perso);
			break;
			case 'S'://Vente
				ExchangeSeller.Exchange_onSellItem(packet, _perso);
			break;
			
			case 'V'://Fin de l'échange
				ExchangeAction.Exchange_finish_buy(_perso);
			break;
			case 'J'://Livre de métiers
				ExchangeJob.Book_open(packet.substring(3), _perso);
			break;
		}
	}

	public static void Exchange_isOK(Player _perso) {
		if (_perso.getCurJobAction() != null) {
			//Si pas action de craft, on s'arrete la
			if (!_perso.getCurJobAction().isCraft()) {
				return;
			}
			_perso.getCurJobAction().startCraft(_perso);
		}
		if (_perso.get_curExchange() == null) {
			return;
		}
		_perso.get_curExchange().toogleOK(_perso.get_GUID());
	}
	
}
