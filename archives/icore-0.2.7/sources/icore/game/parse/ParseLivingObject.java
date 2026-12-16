package org.icore.game.parse;

import org.icore.client.Player;
import org.icore.common.SocketManager;
import org.icore.common.World;
import org.icore.object.Objects;

public class ParseLivingObject {

	public static void changeSkinOfLivingObject(String packet, Player _perso)
	{
		int guid = -1;
		int pos = -1;
		int val = -1;
		try
		{
			guid = Integer.parseInt(packet.substring(2).split("\\|")[0]);
			pos = Integer.parseInt(packet.split("\\|")[1]);
			val = Integer.parseInt(packet.split("\\|")[2]); } catch (Exception e) {
				return;
			}if ((guid == -1) || (!_perso.hasItemGuid(guid))) return;
			Objects obj = World.getObjet(guid);
			if ((val >= 21) || (val <= 0)) return;
			
			obj.obvijevanChangeStat(972, val);
			SocketManager.send(_perso, obj.obvijevanOCO_Packet(pos));
			if (pos != -1) SocketManager.GAME_SEND_ON_EQUIP_ITEM(_perso.get_curCarte(), _perso);
	}
	
	public static void giveFoodToLivingObject(String packet, Player _perso)
	{
		int guid = -1;
		int pos = -1;
		int victime = -1;
		try
		{
			guid = Integer.parseInt(packet.substring(2).split("\\|")[0]);
			pos = Integer.parseInt(packet.split("\\|")[1]);
			victime = Integer.parseInt(packet.split("\\|")[2]);
		} catch (Exception e) {return;}
		
		if ((guid == -1) || (!_perso.hasItemGuid(guid)))
			return;
		Objects obj = World.getObjet(guid);
		Objects objVictime = World.getObjet(victime);
		obj.obvijevanNourir(objVictime);
		
		int qua = objVictime.getQuantity();
		if (qua <= 1)
		{
			_perso.removeItem(objVictime.getGuid());
			SocketManager.GAME_SEND_REMOVE_ITEM_PACKET(_perso, objVictime.getGuid());
		} else {
			objVictime.setQuantity(qua - 1);
			SocketManager.GAME_SEND_OBJECT_QUANTITY_PACKET(_perso, objVictime);
		}
		SocketManager.send(_perso, obj.obvijevanOCO_Packet(pos));
	}
	
	public static void unEquipLivingObject(String packet, Player _perso)
	{
		int guid = -1;
		int pos = -1;
		try
		{
			guid = Integer.parseInt(packet.substring(2).split("\\|")[0]);
			pos = Integer.parseInt(packet.split("\\|")[1]); } catch (Exception e) {
				return;
			}if ((guid == -1) || (!_perso.hasItemGuid(guid))) return;
			Objects obj = World.getObjet(guid);
			int idOBVI = 0;
			
			if (obj.getObvijevanPos() != 0) { //On vérifie si il y a bien un obvi
				idOBVI = obj.getObviID();
			} else {
				SocketManager.GAME_SEND_MESSAGE(_perso, "Erreur lors de la dissociation ! Contactez l'administrateur..", "000000");
			}
			
			Objects.ObjTemplate t = World.getObjTemplate(idOBVI);
			Objects obV = t.createNewItem(1, true, -1);
			String obviStats = obj.getObvijevanStatsOnly();
			if (obviStats == "") {
				SocketManager.GAME_SEND_MESSAGE(_perso, "Erreur lors de la dissociation ! Contactez l'administrateur...", "000000");
				return;
			}
			obV.clearStats();
			obV.parseStringToStats(obviStats);
			if (_perso.addObjet(obV, true)) {
				World.addObjet(obV, true);
			}
			obj.removeAllObvijevanStats();
			SocketManager.send(_perso, obj.obvijevanOCO_Packet(pos));
			SocketManager.GAME_SEND_ON_EQUIP_ITEM(_perso.get_curCarte(), _perso);
	}
	
}
