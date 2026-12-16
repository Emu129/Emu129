package org.icore.game.exchange;

import org.icore.client.Player;
import org.icore.client.check.CheatCheck;
import org.icore.common.SQLManager;
import org.icore.common.SocketManager;
import org.icore.common.World;
import org.icore.game.GameServer;
import org.icore.object.Objects;
import org.icore.object.Objects.ObjTemplate;

public class ExchangeNpc {

	public static void Exchange_onBuyItem(String packet, Player _perso)
	{
		String[] infos = packet.substring(2).split("\\|");
		if (CheatCheck.verif(packet.substring(2), _perso))
			return;
        if (_perso.get_isTradingWith() > 0) 
        {
            Player seller = World.getPersonnage(_perso.get_isTradingWith());
            if (seller != null) 
            {
            	int itemID = 0;
            	int qua = 0;
            	int price = 0;
            	try
        		{
            		itemID = Integer.valueOf(infos[0]);
            		qua = Integer.valueOf(infos[1]);
        		}catch(Exception e){return;}
        		
                if (!seller.getStoreItems().containsKey(itemID) || qua <= 0) 
                {
                    SocketManager.GAME_SEND_BUY_ERROR_PACKET(_perso.get_compte().getGameThread().get_out());
                    return;
                }
                price = seller.getStoreItems().get(itemID);
                Objects itemStore = World.getObjet(itemID);
                if(itemStore == null) return;
                
                if(qua > itemStore.getQuantity()) qua = itemStore.getQuantity();
                if(qua == itemStore.getQuantity())
                {
                	seller.getStoreItems().remove(itemStore.getGuid());
                	_perso.addObjet(itemStore, true);
                }else // si l'échange peut se faire
                {
                	seller.getStoreItems().remove(itemStore.getGuid()); // on enlève entièrement l'objet en vente
                	itemStore.setQuantity(itemStore.getQuantity()-qua); // on modifie la quantité dans le magasin
                	SQLManager.SAVE_ITEM(itemStore);					// on sauvegarde le magasin
                	seller.addStoreItem(itemStore.getGuid(), price);	// on remet dans le magasin
                	
                	Objects clone = Objects.getCloneObjet(itemStore, qua);	// on clone l'objet acheté
                    SQLManager.SAVE_NEW_ITEM(clone);					// on sauvegarde celui-ci
                    _perso.addObjet(clone, true);						// et on le donne au joueur
                }
	            //remove kamas
	            _perso.addKamas(-price * qua);
	            //add seller kamas
	            seller.addKamas(price * qua);
	            SQLManager.SAVE_PERSONNAGE(seller, true);
	            SQLManager.SAVE_PERSONNAGE(_perso, true);
	            //send packets
	            SocketManager.GAME_SEND_STATS_PACKET(_perso);
	            SocketManager.GAME_SEND_ITEM_LIST_PACKET_SELLER(seller, _perso);
	            SocketManager.GAME_SEND_BUY_OK_PACKET(_perso.get_compte().getGameThread().get_out());
	            if(seller.getStoreItems().isEmpty())
	            {
	            	if(World.getSeller(seller.get_curCarte().get_id()) != null && World.getSeller(seller.get_curCarte().get_id()).contains(seller.get_GUID()))
	        		{
	        			World.removeSeller(seller.get_GUID(), seller.get_curCarte().get_id());
	        			SocketManager.GAME_SEND_ERASE_ON_MAP_TO_MAP(seller.get_curCarte(), seller.get_GUID());
	        			ExchangeAction.Exchange_finish_buy(_perso);
	        		}
	            }
            }
            return;
        }
        
		try
		{
			int tempID = Integer.parseInt(infos[0]);
			int qua = Integer.parseInt(infos[1]);
			
			if(qua <= 0) return;
			
			ObjTemplate template = World.getObjTemplate(tempID);
			if(template == null)//Si l'objet demandé n'existe pas(ne devrait pas arrivé)
			{
				GameServer.addToLog(_perso.get_name()+" tente d'acheter l'itemTemplate "+tempID+" qui est inexistant");
				SocketManager.GAME_SEND_BUY_ERROR_PACKET(_perso.get_compte().getGameThread().get_out());
				return;
			}
			if(!_perso.get_curCarte().getNPC(_perso.get_isTradingWith()).get_template().haveItem(tempID))//Si le PNJ ne vend pas l'objet voulue
			{
				GameServer.addToLog(_perso.get_name()+" tente d'acheter l'itemTemplate "+tempID+" que le present PNJ ne vend pas");
				SocketManager.GAME_SEND_BUY_ERROR_PACKET(_perso.get_compte().getGameThread().get_out());
				return;
			}
			int prix = template.getPrix() * qua;
			if(_perso.get_kamas()<prix)//Si le joueur n'a pas assez de kamas
			{
				GameServer.addToLog(_perso.get_name()+" tente d'acheter l'itemTemplate "+tempID+" mais n'a pas l'argent necessaire");
				SocketManager.GAME_SEND_BUY_ERROR_PACKET(_perso.get_compte().getGameThread().get_out());
				return;
			}
			Objects newObj = template.createNewItem(qua,false,-1);
			long newKamas = _perso.get_kamas() - prix;
			_perso.set_kamas(newKamas);
			if(_perso.addObjet(newObj,true))//Return TRUE si c'est un nouvel item
				World.addObjet(newObj,true);
			SocketManager.GAME_SEND_BUY_OK_PACKET(_perso.get_compte().getGameThread().get_out());
			SocketManager.GAME_SEND_STATS_PACKET(_perso);
			SocketManager.GAME_SEND_Ow_PACKET(_perso);
		}catch(Exception e)
		{
			e.printStackTrace();
			SocketManager.GAME_SEND_BUY_ERROR_PACKET(_perso.get_compte().getGameThread().get_out());
			return;
		};
	}
	
}
