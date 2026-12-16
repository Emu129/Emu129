package org.icore.game.exchange;

import org.icore.client.Player;
import org.icore.client.check.CheatCheck;
import org.icore.common.SQLManager;
import org.icore.common.SocketManager;
import org.icore.common.World;
import org.icore.fight.extending.Collector;
import org.icore.kernel.Config;
import org.icore.kernel.Log;
import org.icore.object.AuctionHouse;
import org.icore.object.Mount;
import org.icore.object.Objects;
import org.icore.object.Trunk;
import org.icore.object.AuctionHouse.HdvEntry;

public class ExchangeObjectMove {

	public static void Exchange_onMoveItem(String packet, Player _perso) {
		//Store
		if(_perso.get_isTradingWith() == _perso.get_GUID()) {
			switch(packet.charAt(2)) {
			case 'O'://Objets
				if(packet.charAt(3) == '+') {
					String[] infos = packet.substring(4).split("\\|");
					try {
						int guid = Integer.parseInt(infos[0]);
						int qua  = Integer.parseInt(infos[1]);
						int price  = Integer.parseInt(infos[2]);
						
						Objects obj = World.getObjet(guid);
						if(obj == null)return;
						
						if(qua > obj.getQuantity())
							qua = obj.getQuantity();
						
						_perso.addinStore(obj.getGuid(), price, qua);
						
					} catch(NumberFormatException e) { };
				} else {
					String[] infos = packet.substring(4).split("\\|");
					try {
						int guid = Integer.parseInt(infos[0]);
						int qua  = Integer.parseInt(infos[1]);
						
						if(qua <= 0)return;
						
						Objects obj = World.getObjet(guid);
						if(obj == null)return;
						if(qua > obj.getQuantity())return;
						if(qua < obj.getQuantity()) qua = obj.getQuantity();
						
						_perso.removeFromStore(obj.getGuid(), qua);
					} catch(NumberFormatException e) { };
				}
				break;
			}
			return;
		}
		
		//Percepteur
		if(_perso.get_isOnPercepteurID() != 0) {
			Collector perco = World.getPerco(_perso.get_isOnPercepteurID());
			
			if(perco == null || perco.get_inFight() > 0)return;
			
			switch(packet.charAt(2)) {
			case 'G'://Kamas
				if(packet.charAt(3) == '-') { //On retire
					if (CheatCheck.verif(packet.substring(4), _perso))
						return;
					long P_Kamas = Integer.parseInt(packet.substring(4));
					long P_Retrait = perco.getKamas()-P_Kamas;
					if(P_Retrait < 0) {
						P_Retrait = 0;
						P_Kamas = perco.getKamas();
					}
					perco.setKamas(P_Retrait);
					_perso.addKamas(P_Kamas);
					SocketManager.GAME_SEND_STATS_PACKET(_perso);
					SocketManager.GAME_SEND_EsK_PACKET(_perso,"G"+perco.getKamas());
				}
				break;
				
			case 'O'://Objets
				if(packet.charAt(3) == '-') { //On retire
					String[] infos = packet.substring(4).split("\\|");
					if (CheatCheck.verif(packet.substring(4), _perso))
						return;
					int guid = 0;
					int qua = 0;
					try {
						guid = Integer.parseInt(infos[0]);
						qua  = Integer.parseInt(infos[1]);
					} catch(NumberFormatException e) { };
					
					if(guid <= 0 || qua <= 0) return;
					
					Objects obj = World.getObjet(guid);
					if(obj == null)return;

					if(perco.HaveObjet(guid))
						perco.removeFromPercepteur(_perso, guid, qua);
					
					perco.LogObjetDrop(guid, obj);
				}
				break;
			}
			_perso.get_guild().addXp(perco.getXp());
			perco.LogXpDrop(perco.getXp());
			perco.setXp(0);
			SQLManager.UPDATE_GUILD(_perso.get_guild());
			return;
		}
		
		//HDV
		if(_perso.get_isTradingWith() < 0) {
			switch(packet.charAt(3)) {
			case '-'://Retirer un objet de l'HDV
				if (CheatCheck.verif(packet.substring(4), _perso))
					return;
				int cheapestID = Integer.parseInt(packet.substring(4).split("\\|")[0]);
				int count = Integer.parseInt(packet.substring(4).split("\\|")[1]);
				if(count <= 0)return;
				
				_perso.get_compte().recoverItem(cheapestID,count);//Retire l'objet de la liste de vente du compte
				SocketManager.GAME_SEND_EXCHANGE_OTHER_MOVE_OK(_perso.get_compte().getGameThread().get_out(),'-',"",cheapestID+"");
				break;
				
			case '+'://Mettre un objet en vente
				if (CheatCheck.verif(packet.substring(4), _perso))
					return;
				int itmID = Integer.parseInt(packet.substring(4).split("\\|")[0]);
				byte amount = Byte.parseByte(packet.substring(4).split("\\|")[1]);
				int price = Integer.parseInt(packet.substring(4).split("\\|")[2]);
				if(amount <= 0 || price <= 0)return;
					
				AuctionHouse curHdv = World.getHdv(Math.abs(_perso.get_isTradingWith()));
				int taxe = (int)(price * (curHdv.getTaxe()/100));
					
					
				if(!_perso.hasItemGuid(itmID))//Vérifie si le personnage a bien l'item spécifié et l'argent pour payer la taxe
					return;
				
				if(_perso.get_compte().countHdvItems(curHdv.getHdvID()) >= curHdv.getMaxItemCompte()) {
					SocketManager.GAME_SEND_Im_PACKET(_perso, "058");
					return;
				}
				
				if(_perso.get_kamas() < taxe) {
					SocketManager.GAME_SEND_Im_PACKET(_perso, "176");
					return;
				}
				
				_perso.addKamas(taxe *-1);//Retire le montant de la taxe au personnage
					
				SocketManager.GAME_SEND_STATS_PACKET(_perso);//Met a jour les kamas du org.icore.client
					
				Objects obj = World.getObjet(itmID);//Récupère l'item
				if(amount > obj.getQuantity())//S'il veut mettre plus de cette objet en vente que ce qu'il possède
					return;
					
				int rAmount = (int)(Math.pow(10,amount)/10);
				int newQua = (obj.getQuantity()-rAmount);
					
				if(newQua <= 0) { //Si c'est plusieurs objets ensemble enleve seulement la quantité de mise en vente
					_perso.removeItem(itmID);//Enlève l'item de l'inventaire du personnage
					SocketManager.GAME_SEND_REMOVE_ITEM_PACKET(_perso,itmID);//Envoie un packet au org.icore.client pour retirer l'item de son inventaire
				} else {
					obj.setQuantity(obj.getQuantity() - rAmount);
					SocketManager.GAME_SEND_OBJECT_QUANTITY_PACKET(_perso,obj);
						
					Objects newObj = Objects.getCloneObjet(obj, rAmount);
					World.addObjet(newObj, true);
					obj = newObj;
				}
					
				HdvEntry toAdd = new HdvEntry(price,amount,_perso.get_compte().get_GUID(),obj);
				curHdv.addEntry(toAdd);	//Ajoute l'entry dans l'HDV
					
				SocketManager.GAME_SEND_EXCHANGE_OTHER_MOVE_OK(_perso.get_compte().getGameThread().get_out(),'+',"",toAdd.parseToEmK());	//Envoie un packet pour ajouter l'item dans la fenetre de l'HDV du org.icore.client
				break;
			}
			return;
		}
		
		//Metier
		//Metier
		if (_perso.getCurJobAction() != null) {
			//Si pas action de craft, on s'arrete la
			if (!_perso.getCurJobAction().isCraft()) {
				SocketManager.GAME_SEND_MESSAGE(_perso, "Vous êtes déjà entrain de craft !", Config.CONFIG_MOTD_COLOR);
				return;
			}
			if (packet.charAt(2) == 'O')//Ajout d'objet
			{
				if (packet.charAt(3) == '+') {
					//FIXME gerer les packets du genre  EMO+173|5+171|5+172|5 (split sur '+' ?:/)
					String[] infos = packet.substring(4).split("\\|");
					try {
						if (CheatCheck.verif(packet.substring(4), _perso))
							return;
						int guid = Integer.parseInt(infos[0]);
						int qua = Integer.parseInt(infos[1]);
						if (qua <= 0) {
							return;
						}
						if (!_perso.hasItemGuid(guid)) {
							return;
						}
						Objects obj = World.getObjet(guid);
						if (obj == null) {
							return;
						}
						if (obj.getQuantity() < qua) {
							qua = obj.getQuantity();
						}
						_perso.getCurJobAction().modifIngredient(_perso, guid, qua);
					} catch (NumberFormatException e) {
					}
					;
				} else {
					String[] infos = packet.substring(4).split("\\|");
					if (CheatCheck.verif(packet.substring(4), _perso))
						return;
					try {
						int guid = Integer.parseInt(infos[0]);
						int qua = Integer.parseInt(infos[1]);
						if (qua <= 0) {
							return;
						}
						Objects obj = World.getObjet(guid);
						if (obj == null) {
							return;
						}
						_perso.getCurJobAction().modifIngredient(_perso, guid, -qua);
					} catch (NumberFormatException e) {
					}
					;
				}

			} else if (packet.charAt(2) == 'R') {
				try {
					int c = Integer.parseInt(packet.substring(3));
					_perso.getCurJobAction().startRepeat(c, _perso);
					Log.addToFmLog("Personnage "+_perso.get_name()+" has started FmRepeat.");
				} catch (Exception e) {
				}
				;
			} else if (packet.charAt(2) == 'r') { //Return | Skryn :D
				try {
					_perso.getCurJobAction().breakFM();
					Log.addToFmLog("Personnage "+_perso.get_name()+" has broke Fm in Repeat.");
				} catch (Exception e) {
				}
				;
			}
			return;
		}
		//Banque
		if(_perso.isInBank()) {
			if(_perso.get_curExchange() != null)return;
			switch(packet.charAt(2)) {
			case 'G'://Kamas
				long kamas = 0;
				try {
					kamas = Integer.parseInt(packet.substring(3));
				} catch(Exception e) { };
				if(kamas == 0)return;
					
				if(kamas > 0) { //Si On ajoute des kamas a la banque
					if(_perso.get_kamas() < kamas)kamas = _perso.get_kamas();
					_perso.setBankKamas(_perso.getBankKamas()+kamas);//On ajoute les kamas a la banque
					_perso.set_kamas(_perso.get_kamas()-kamas);//On retire les kamas du personnage
					SocketManager.GAME_SEND_STATS_PACKET(_perso);
					SocketManager.GAME_SEND_EsK_PACKET(_perso,"G"+_perso.getBankKamas());
				} else {
					kamas = -kamas;//On repasse en positif
					if(_perso.getBankKamas() < kamas)kamas = _perso.getBankKamas();
					_perso.setBankKamas(_perso.getBankKamas()-kamas);//On retire les kamas de la banque
					_perso.set_kamas(_perso.get_kamas()+kamas);//On ajoute les kamas du personnage
					SocketManager.GAME_SEND_STATS_PACKET(_perso);
					SocketManager.GAME_SEND_EsK_PACKET(_perso,"G"+_perso.getBankKamas());
				}
				break;
				
			case 'O'://Objet
				int guid = 0;
				int qua = 0;
				try {
					guid = Integer.parseInt(packet.substring(4).split("\\|")[0]);
					qua = Integer.parseInt(packet.substring(4).split("\\|")[1]);
				}catch(Exception e){};
				if(guid == 0 || qua <= 0 || qua > 100000)return;
					
				switch(packet.charAt(3)) {
				case '+'://Ajouter a la banque
					if (CheatCheck.verif(packet.substring(4), _perso))
						return;
					_perso.addInBank(guid,qua);
					break;
						
				case '-'://Retirer de la banque
					if (CheatCheck.verif(packet.substring(4), _perso))
						return;
					_perso.removeFromBank(guid,qua);
					break;
				}
				break;
			}
			return;
		}
		
		//Dragodinde (inventaire)
		if (_perso.isInDinde()) {
			Mount drago = _perso.getMount();
			if (drago == null)
				return;
			
			switch (packet.charAt(2)) {
			case 'O':// Objet
				int id = 0;
				int qua = 0;
				try {
					id = Integer.parseInt(packet.substring(4).split("\\|")[0]);
					qua = Integer.parseInt(packet.substring(4).split("\\|")[1]);
				} catch (Exception e) {}
				if (id == 0 || qua <= 0)
					return;
				if (World.getObjet(id) == null) {
					SocketManager.GAME_SEND_MESSAGE(_perso,
							"Cet objet n'existe pas ou bug, changes de perso pour en être sûr.", Config.CONFIG_MOTD_COLOR);
					return;
				}
				switch (packet.charAt(3)) {
				case '+':
					drago.addObjToSac(id, qua, _perso);
					break;
				case '-':
					drago.deleteFromSac(id, qua, _perso);
					break;
				}
				break;
			}
			return;
		}
		
		//Coffre
		if(_perso.getInTrunk() != null) {
			if(_perso.get_curExchange() != null)return;
			Trunk t = _perso.getInTrunk();
			if(t == null) return;
               
			switch(packet.charAt(2)) {
			case 'G'://Kamas
				long kamas = 0;
				try {
					kamas = Integer.parseInt(packet.substring(3));
				} catch(Exception e) { };
				if(kamas == 0)return;
                               
				if(kamas > 0) { //Si On ajoute des kamas au coffre
					if(_perso.get_kamas() < kamas)kamas = _perso.get_kamas();
					t.set_kamas(t.get_kamas() + kamas);//On ajoute les kamas au coffre
					_perso.set_kamas(_perso.get_kamas()-kamas);//On retire les kamas du personnage
					SocketManager.GAME_SEND_STATS_PACKET(_perso);
				} else { // On retire des kamas au coffre
					kamas = -kamas;//On repasse en positif
					if(t.get_kamas() < kamas)kamas = t.get_kamas();
					t.set_kamas(t.get_kamas()-kamas);//On retire les kamas de la banque
					_perso.set_kamas(_perso.get_kamas()+kamas);//On ajoute les kamas du personnage
					SocketManager.GAME_SEND_STATS_PACKET(_perso);
				}
				
				for(Player P : World.getOnlinePersos())
					if(P.getInTrunk() != null && _perso.getInTrunk().get_id() == P.getInTrunk().get_id())
						SocketManager.GAME_SEND_EsK_PACKET(P,"G"+t.get_kamas());
				SQLManager.UPDATE_TRUNK(t);
				break;
              	
			case 'O'://Objet
				int guid = 0;
				int qua = 0;
				try {
					guid = Integer.parseInt(packet.substring(4).split("\\|")[0]);
					qua = Integer.parseInt(packet.substring(4).split("\\|")[1]);
				} catch(Exception e) { };
				if(guid == 0 || qua <= 0)return;
				
				switch(packet.charAt(3)) {
				case '+'://Ajouter a la banque
					t.addInTrunk(guid, qua, _perso);
					break;
                                       
				case '-'://Retirer de la banque
					t.removeFromTrunk(guid,qua, _perso);
					break;
				}
				break;
			}
			return;
		}
		
		if(_perso.get_curExchange() == null)return;
		switch(packet.charAt(2)) {
			case 'O'://Objet ?
				if(packet.charAt(3) == '+') {
					String[] infos = packet.substring(4).split("\\|");
					try {
						if (CheatCheck.verif(packet.substring(4), _perso))
							return;
						int guid = Integer.parseInt(infos[0]);
						int qua  = Integer.parseInt(infos[1]);
						int quaInExch = _perso.get_curExchange().getQuaItem(guid, _perso.get_GUID());
						
						if(!_perso.hasItemGuid(guid))return;
						if(_perso.getItems().get(guid).getQuantity() < qua)return;
						Objects obj = World.getObjet(guid);
						if(obj == null)return;
						if (obj.getQuantity() < qua)
							return;
						if(qua > obj.getQuantity()-quaInExch)
							qua = obj.getQuantity()-quaInExch;
						if(qua <= 0)return;
						
						_perso.get_curExchange().addItem(guid,qua,_perso.get_GUID());
					} catch(NumberFormatException e) { };
				} else {
					String[] infos = packet.substring(4).split("\\|");
					try {
						if (CheatCheck.verif(packet.substring(4), _perso))
							return;
						int guid = Integer.parseInt(infos[0]);
						int qua  = Integer.parseInt(infos[1]);
						
						if(qua <= 0)return;
						if(!_perso.hasItemGuid(guid))return;
						if(_perso.getItems().get(guid).getQuantity() < qua)return;
						Objects obj = World.getObjet(guid);
						if(obj == null)return;
						if (obj.getQuantity() < qua)
							return;
						if(qua > _perso.get_curExchange().getQuaItem(guid, _perso.get_GUID()))return;
						
						_perso.get_curExchange().removeItem(guid,qua,_perso.get_GUID());
					} catch(NumberFormatException e) { };
				}
				break;
				
			case 'G'://Kamas
				try {
					long numb = Integer.parseInt(packet.substring(3));
					if(_perso.get_kamas() < numb)
						numb = _perso.get_kamas();
					_perso.get_curExchange().setKamas(_perso.get_GUID(), numb);
				} catch(NumberFormatException e) { };
				break;
		}
	}
	
}
