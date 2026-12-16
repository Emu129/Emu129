package org.icore.game.parse;

import java.util.Map.Entry;

import org.icore.client.Player;
import org.icore.common.ConditionParser;
import org.icore.common.Constant;
import org.icore.common.SQLManager;
import org.icore.common.SocketManager;
import org.icore.common.World;
import org.icore.game.GameSendThread;
import org.icore.kernel.Config;
import org.icore.object.Mount;
import org.icore.object.Objects;
import org.icore.object.Objects.ObjTemplate;
import org.icore.object.job.Job.StatsMetier;

public class ParseObject {

	public static void parseObjectPacket(String packet, Player _perso)
	{
		switch(packet.charAt(1))
		{
			case 'd'://Supression d'un objet
				Object_delete(packet, _perso);
				break;
			case 'D'://Depose l'objet au sol
				Object_drop(packet, _perso);
				break;
			case 'M'://Bouger un objet (Equiper/déséquiper) // Associer obvijevan
				String[] infos = packet.substring(2).split(""+(char)0x0A)[0].split("\\|");
				int qua;
				int guid = Integer.parseInt(infos[0]);
				int pos = Integer.parseInt(infos[1]);
				try
				{
					qua = Integer.parseInt(infos[2]);
				}catch(Exception e)
				{
					qua = 1;
				}
				Object_move(_perso, _perso.get_compte().getGameThread().get_out(), qua, guid, pos, false);
				break;
			case 'U'://Utiliser un objet (potions)
				Object_use(packet, _perso);
				break;
			case 'x': //Désassocier un objet vivant
			    ParseLivingObject.unEquipLivingObject(packet, _perso);
			    break;
			case 'f': //Nourrir un objet vivant
				ParseLivingObject.giveFoodToLivingObject(packet, _perso);
				break;
			case 's': //Changer l'apparence d'un objet vivant
				ParseLivingObject.changeSkinOfLivingObject(packet, _perso);
		}
	}

	public static void Object_drop(String packet, Player _perso)
	{
		int guid = -1;
		int qua = -1;
		try
		{
			guid = Integer.parseInt(packet.substring(2).split("\\|")[0]);
			qua = Integer.parseInt(packet.split("\\|")[1]);
		}catch(Exception e){};
		if(guid == -1 || qua <= 0 || !_perso.hasItemGuid(guid) || _perso.get_fight() != null || _perso.is_away())return;
		Objects obj = World.getObjet(guid);
		
		_perso.set_curCell(_perso.get_curCell());
		int cellPosition = Constant.getNearCellidUnused(_perso);
		if(cellPosition < 0)
		{
			SocketManager.GAME_SEND_Im_PACKET(_perso, "1145");
			return;
		}
		if(obj.getPosition() != Constant.ITEM_POS_NO_EQUIPED)
		{
			obj.setPosition(Constant.ITEM_POS_NO_EQUIPED);
			SocketManager.GAME_SEND_OBJET_MOVE_PACKET(_perso,obj);
			if(obj.getPosition() == Constant.ITEM_POS_ARME 		||
				obj.getPosition() == Constant.ITEM_POS_COIFFE 		||
				obj.getPosition() == Constant.ITEM_POS_FAMILIER 	||
				obj.getPosition() == Constant.ITEM_POS_CAPE		||
				obj.getPosition() == Constant.ITEM_POS_BOUCLIER	||
				obj.getPosition() == Constant.ITEM_POS_NO_EQUIPED)
					SocketManager.GAME_SEND_ON_EQUIP_ITEM(_perso.get_curCarte(), _perso);
		}
		if(qua >= obj.getQuantity())
		{
			_perso.removeItem(guid);
			_perso.get_curCarte().getCase(_perso.get_curCell().getID()+cellPosition).addDroppedItem(obj);
			obj.setPosition(Constant.ITEM_POS_NO_EQUIPED);
			SocketManager.GAME_SEND_REMOVE_ITEM_PACKET(_perso, guid);
		}else
		{
			obj.setQuantity(obj.getQuantity() - qua);
			Objects obj2 = Objects.getCloneObjet(obj, qua);
			obj2.setPosition(Constant.ITEM_POS_NO_EQUIPED);
			_perso.get_curCarte().getCase(_perso.get_curCell().getID()+cellPosition).addDroppedItem(obj2);
			SocketManager.GAME_SEND_OBJECT_QUANTITY_PACKET(_perso, obj);
		}
		SocketManager.GAME_SEND_Ow_PACKET(_perso);
		SocketManager.GAME_SEND_GDO_PACKET_TO_MAP(_perso.get_curCarte(),'+',_perso.get_curCarte().getCase(_perso.get_curCell().getID()+cellPosition).getID(),obj.getTemplate().getID(),0);
		SocketManager.GAME_SEND_STATS_PACKET(_perso);
	}

	public static void Object_use(String packet, Player _perso)
	{
		int guid = -1;
		int targetGuid = -1;
		short cellID = -1;
		Player Target = null;
		try
		{
			String[] infos = packet.substring(2).split("\\|");
			guid = Integer.parseInt(infos[0]);
			try
			{
				targetGuid = Integer.parseInt(infos[1]);
			}catch(Exception e){targetGuid = -1;};
			try
			{
				cellID = Short.parseShort(infos[2]);
			}catch(Exception e){cellID = -1;};
		}catch(Exception e){return;};
		//Si le joueur n'a pas l'objet
		if(World.getPersonnage(targetGuid) != null)
		{
			Target = World.getPersonnage(targetGuid);
		}
		if(!_perso.hasItemGuid(guid) || _perso.get_fight() != null || _perso.is_away())return;
		if(Target != null && (Target.get_fight() != null || Target.is_away()))return;
		Objects obj = World.getObjet(guid);
		if(obj == null) return;
		ObjTemplate T = obj.getTemplate();
		if(!obj.getTemplate().getConditions().equalsIgnoreCase("") && !ConditionParser.validConditions(_perso,obj.getTemplate().getConditions()))
		{
			SocketManager.GAME_SEND_Im_PACKET(_perso, "119|43");
			return;
		}
		T.applyAction(_perso, Target, guid, cellID);
	}
	
	public static synchronized void Object_move(Player _perso, GameSendThread _out, int qua, int guid, int pos, boolean isRapidStuff)
	{
		try
		{
			Objects obj = World.getObjet(guid);
			// LES VERIFS
			if(!_perso.hasItemGuid(guid) || obj == null) // item n'existe pas ou perso n'a pas l'item
				return;
			if(_perso.get_fight() != null) // si en combat démarré
			{
				if(_perso.get_fight().get_state() != Constant.FIGHT_STATE_PLACE) return;
			}
			if(!Constant.isValidPlaceForItem(obj.getTemplate(),pos) && pos != Constant.ITEM_POS_NO_EQUIPED) // si mauvaise place
				return;
			if(!obj.getTemplate().getConditions().equalsIgnoreCase("") && !ConditionParser.validConditions(_perso,obj.getTemplate().getConditions())) {
				SocketManager.GAME_SEND_Im_PACKET(_perso, "119|43"); // si le perso ne vérifie pas les conditions diverses
				return;
			}
			if(obj.getTemplate().getLevel() > _perso.get_lvl())  {// si le perso n'a pas le level
				SocketManager.GAME_SEND_OAEL_PACKET(_out);
				return;
			}
			if(obj.getTemplate().getType() == Constant.ITEM_TYPE_BOUCLIER)
			{
				Objects cur_arme = _perso.getObjetByPos(Constant.ITEM_POS_ARME);
				if(cur_arme != null && cur_arme.getTemplate() != null && cur_arme.getTemplate().isTwoHanded())
				{
					if (isRapidStuff) _perso.setEquip(true);
					//Cool on doit enlever le bouclier !
					_perso.DesequiperItem(cur_arme);
					SocketManager.GAME_SEND_Im_PACKET(_perso, "078");
					if(_perso.getObjetByPos(Constant.ITEM_POS_ARME) == null)
						SocketManager.GAME_SEND_OT_PACKET(_out, -1);
				}
			}
			if(pos == Constant.ITEM_POS_ARME)
			{
				Objects cur_boubou = _perso.getObjetByPos(Constant.ITEM_POS_BOUCLIER);
				if(cur_boubou != null && obj.getTemplate() != null && obj.getTemplate().isTwoHanded())
				{
					if (isRapidStuff) _perso.setEquip(true);
					_perso.DesequiperItem(cur_boubou);
					SocketManager.GAME_SEND_Im_PACKET(_perso, "079");
					if(_perso.getObjetByPos(Constant.ITEM_POS_ARME) == null)
						SocketManager.GAME_SEND_OT_PACKET(_out, -1);
				}
			}
			//On ne peut équiper 2 items de panoplies identiques, ou 2 Dofus identiques
			if(pos != Constant.ITEM_POS_NO_EQUIPED && (obj.getTemplate().getPanopID() != -1 || obj.getTemplate().getType() == Constant.ITEM_TYPE_DOFUS )&& _perso.hasEquiped(obj.getTemplate().getID()))
				return;
			// FIN DES VERIFS
			
			
			Objects exObj = _perso.getObjetByPos(pos);//Objet a l'ancienne position
		    int objGUID = obj.getTemplate().getID();
		    // CODE OBVI
			if (obj.getTemplate().getType() == 113)
			{
				// LES VERFIS
				if (exObj == null) 	{// si on place l'obvi sur un emplacement vide
					SocketManager.send(_perso, "Im1161");
					return;	
				}
				if (exObj.getObvijevanPos() != 0) {// si il y a déjà un obvi
					SocketManager.GAME_SEND_BN(_perso);
					return;
				}
				// FIN DES VERIFS
		        		
				exObj.setObvijevanPos(obj.getObvijevanPos()); // L'objet qui était en place a maintenant un obvi
					
				_perso.removeItem(obj.getGuid(), 1, false, false); // on enlève l'existance de l'obvi en lui-même
				SocketManager.send(_perso, "OR" + obj.getGuid()); // on le précise au org.icore.client
					
				StringBuilder cibleNewStats = new StringBuilder();
				int t = exObj.getTemplate().getID();
				if (t != 8714 && t != 8718 && t!= 8638 && t != 8717 && t != 8719 && t != 8716 && t != 8725 && t != 8724 && t != 8723 && t != 8722 && t != 8721 && t != 8715 && t != 8720 && t != 8668 && t != 8667 && t != 8669 && t != 8665 && t != 8663 && t != 8664 && t != 8670 && t != 8713 && t != 8726 && t != 8727 && t != 8728 && t != 8666 && t != 8647 && t != 8642 && t != 8641 && t != 8640 && t != 8639 && t != 8643 && t != 8650 && t != 8644 && t != 8645 && t != 8648 && t != 8649 && t != 8646 && t != 8636 && t != 8630 && t != 8629 && t != 8631 && t != 8628 && t != 8619 && t != 8632 && t != 8635 && t != 8633 && t != 8634 && t != 8634 && t != 8637 && t != 8660 && t != 8657 && t != 8658 && t != 8651 && t != 8652 && t != 8656 && t != 8659 && t != 8662 && t != 8654 && t != 8653 && t != 8661 && t != 8655){
					cibleNewStats.append(obj.parseStatsStringSansUserObvi(true)).append(",").append(exObj.parseStatsStringSansUserObvi());
					cibleNewStats.append(",3ca#").append(Integer.toHexString(objGUID)).append("#0#0#0d0+").append(objGUID);
				}else {
					cibleNewStats.append(obj.parseStatsStringSansUserObvi(true)).append(",").append(exObj.parseStatsStringSansUserObvi(true));
					cibleNewStats.append(",3ca#").append(Integer.toHexString(objGUID)).append("#0#0#0d0+").append(objGUID);
				}
				exObj.clearStats();
				exObj.parseStringToStats(cibleNewStats.toString());
					
				SocketManager.send(_perso, exObj.obvijevanOCO_Packet(pos));
				SocketManager.GAME_SEND_ON_EQUIP_ITEM(_perso.get_curCarte(), _perso); // Si l'obvi était cape ou coiffe : packet au org.icore.client
				// S'il y avait plusieurs objets
				if(obj.getQuantity() > 1)
				{
					if(qua > obj.getQuantity())
						qua = obj.getQuantity();
					
					if(obj.getQuantity() - qua > 0)//Si il en reste
					{
						int newItemQua = obj.getQuantity()-qua;
						Objects newItem = Objects.getCloneObjet(obj,newItemQua);
						_perso.addObjet(newItem,false);
						World.addObjet(newItem,true);
						obj.setQuantity(qua);
						SocketManager.GAME_SEND_OBJECT_QUANTITY_PACKET(_perso, obj);
					}
				}
				
				return; // on s'arrête là pour l'obvi
			} // FIN DU CODE OBVI
			
			if(exObj != null)//S'il y avait déja un objet sur cette place on déséquipe
			{
				if (isRapidStuff) _perso.setEquip(true);
				_perso.DesequiperItem(exObj);
				if(_perso.getObjetByPos(Constant.ITEM_POS_ARME) == null)
					SocketManager.GAME_SEND_OT_PACKET(_out, -1);
			}else//getNumbEquipedItemOfPanoplie(exObj.getTemplate().getPanopID()
			{
				Objects obj2;
				//On a un objet similaire
				if((obj2 = _perso.getSimilarItem(obj)) != null)
				{
					if(qua > obj.getQuantity()) qua = 
							obj.getQuantity();
					
					obj2.setQuantity(obj2.getQuantity()+qua);
					SocketManager.GAME_SEND_OBJECT_QUANTITY_PACKET(_perso, obj2);
					
					if(obj.getQuantity() - qua > 0)//Si il en reste
					{
						obj.setQuantity(obj.getQuantity()-qua);
						SocketManager.GAME_SEND_OBJECT_QUANTITY_PACKET(_perso, obj);
					}else//Sinon on supprime
					{
						World.removeItem(obj.getGuid());
						_perso.removeItem(obj.getGuid());
						SocketManager.GAME_SEND_REMOVE_ITEM_PACKET(_perso, obj.getGuid());
					}
				}
				else//Pas d'objets similaires
				{
					obj.setPosition(pos);
					SocketManager.GAME_SEND_OBJET_MOVE_PACKET(_perso,obj);
					if(obj.getQuantity() > 1)
					{
						if(qua > obj.getQuantity()) qua = obj.getQuantity();
						
						if(obj.getQuantity() - qua > 0)//Si il en reste
						{
							int newItemQua = obj.getQuantity()-qua;
							Objects newItem = Objects.getCloneObjet(obj,newItemQua);
							_perso.addObjet(newItem,false);
							World.addObjet(newItem,true);
							obj.setQuantity(qua);
							SocketManager.GAME_SEND_OBJECT_QUANTITY_PACKET(_perso, obj);
						}
					}
				}
			}
			if(_perso.CheckItemConditions() != 0)
			{
				pos = obj.getPosition();
			}
			SocketManager.GAME_SEND_Ow_PACKET(_perso);
			_perso.refreshStats();
			if(_perso.getGroup() != null)
			{
				SocketManager.GAME_SEND_PM_MOD_PACKET_TO_GROUP(_perso.getGroup(),_perso);
			}
			SocketManager.GAME_SEND_STATS_PACKET(_perso);
	        if(obj.hasSpellBoostStats())
	        {
        		SocketManager.GAME_SEND_SB_PACKET(_perso, obj.getBoostSpellStats(), (pos!=Constant.ITEM_POS_NO_EQUIPED)?true:false);
	        }
			if( pos == Constant.ITEM_POS_ARME 		||
				pos == Constant.ITEM_POS_COIFFE 	||
				pos == Constant.ITEM_POS_FAMILIER 	||
				pos == Constant.ITEM_POS_CAPE		||
				pos == Constant.ITEM_POS_BOUCLIER	||
				pos == Constant.ITEM_POS_NO_EQUIPED)
				SocketManager.GAME_SEND_ON_EQUIP_ITEM(_perso.get_curCarte(), _perso);
		
			//Si familier
			if(pos == Constant.ITEM_POS_FAMILIER && _perso.isOnMount())_perso.toogleOnMount();
			//Nourir dragodinde
			Mount DD = _perso.getMount();
			if(pos == Constant.ITEM_POS_DRAGODINDE) {
				if(_perso.getMount() == null) {
					SocketManager.GAME_SEND_MESSAGE(_perso, "Votre personnage ne possède pas de dragodinde sur lui, il ne peut donc en nourir ...", Config.CONFIG_MOTD_COLOR);
				} else {
					if (obj.getTemplate().getType() == 41 || obj.getTemplate().getType() == 63) {
						int totalwin = qua * 10;
						if(DD.isInfatiguable() == true) totalwin = qua * 10 * 2;
						int winEnergie = DD.get_energie()+totalwin;
						DD.setEnergie(winEnergie);
						SocketManager.GAME_SEND_Re_PACKET(_perso, "+", DD);
						_perso.deleteItem(guid);
						World.removeItem(guid);
						SocketManager.GAME_SEND_DELETE_STATS_ITEM_FM(_perso, guid);
						SocketManager.GAME_SEND_MESSAGE(_perso, "Votre dragodinde a gagné "+totalwin+" en énergie.", Config.CONFIG_MOTD_COLOR);
					} else {
						SocketManager.GAME_SEND_MESSAGE(_perso, "Nourriture pour dragodinde incomestible !", Config.CONFIG_MOTD_COLOR);
					}
				}
			}
			//Verif pour les outils de métier
			if(pos == Constant.ITEM_POS_NO_EQUIPED && _perso.getObjetByPos(Constant.ITEM_POS_ARME) == null)
				SocketManager.GAME_SEND_OT_PACKET(_out, -1);
			
			if(pos == Constant.ITEM_POS_ARME && _perso.getObjetByPos(Constant.ITEM_POS_ARME) != null)
			{
				int ID = _perso.getObjetByPos(Constant.ITEM_POS_ARME).getTemplate().getID();
				for(Entry<Integer,StatsMetier> e : _perso.getMetiers().entrySet())
				{
					if(e.getValue().getTemplate().isValidTool(ID))
						SocketManager.GAME_SEND_OT_PACKET(_out,e.getValue().getTemplate().getId());
				}
			}
			//Si objet de panoplie
			if(obj.getTemplate().getPanopID() > 0)SocketManager.GAME_SEND_OS_PACKET(_perso,obj.getTemplate().getPanopID());
			//Si en combat
			SQLManager.SAVE_PERSONNAGE(_perso, true);
			if(_perso.get_fight() != null)
			{
				SocketManager.GAME_SEND_ON_EQUIP_ITEM_FIGHT(_perso, _perso.get_fight().getFighterByPerso(_perso), _perso.get_fight());
			}
		}catch(Exception e)
		{
			e.printStackTrace();
			SocketManager.GAME_SEND_DELETE_OBJECT_FAILED_PACKET(_out);
		}
	}

	public static void Object_delete(String packet, Player _perso)
	{
		String[] infos = packet.substring(2).split("\\|");
		try
		{
			int guid = Integer.parseInt(infos[0]);
			int qua = 1;
			try
			{
				qua = Integer.parseInt(infos[1]);
			}catch(Exception e){};
			Objects obj = World.getObjet(guid);
			if(obj == null || !_perso.hasItemGuid(guid) || qua <= 0 || _perso.get_fight() != null || _perso.is_away())
			{
				SocketManager.GAME_SEND_DELETE_OBJECT_FAILED_PACKET(_perso.get_compte().getGameThread().get_out());
				return;
			}
			int newQua = obj.getQuantity()-qua;
			if(newQua <=0)
			{
				_perso.removeItem(guid);
				World.removeItem(guid);
				SQLManager.DELETE_ITEM(guid);
				SocketManager.GAME_SEND_REMOVE_ITEM_PACKET(_perso, guid);
			}else
			{
				obj.setQuantity(newQua);
				SocketManager.GAME_SEND_OBJECT_QUANTITY_PACKET(_perso, obj);
			}
			SocketManager.GAME_SEND_STATS_PACKET(_perso);
			SocketManager.GAME_SEND_Ow_PACKET(_perso);
		}catch(Exception e)
		{
			SocketManager.GAME_SEND_DELETE_OBJECT_FAILED_PACKET(_perso.get_compte().getGameThread().get_out());
		}
	}

	
}
