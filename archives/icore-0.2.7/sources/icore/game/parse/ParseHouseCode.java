package org.icore.game.parse;

import org.icore.client.Player;
import org.icore.common.SocketManager;
import org.icore.object.House;
import org.icore.object.Trunk;

public class ParseHouseCode {

	public static void parseHouseCodePacket(String packet, Player _perso)
	{
		switch(packet.charAt(1))
		{
		case 'V'://Fermer fenetre du code
			House.closeCode(_perso);
		break;
		case 'K'://Envoi du code
			House_code(packet, _perso);
		break;
		}
	}
	
	public static void House_code(String packet, Player _perso)
	{
	  switch(packet.charAt(2))
	  {
	  case '0'://Envoi du code || Boost
	   packet = packet.substring(4);
	   if(_perso.get_savestat() >0)
	   {
	        try{
	         int code = 0;
	         code = Integer.parseInt(packet);
	         if(code<0)return;
	         if(_perso.get_capital() < code)code=_perso.get_capital();
	                   _perso.boostStatFixedCount(_perso.get_savestat(), code);
	        }catch(Exception e){
	        }
	        finally{
	          _perso.set_savestat(0);
	          SocketManager.GAME_SEND_KODE(_perso, "V");
	        }
	   }
	   else if(_perso.getInTrunk() != null) Trunk.OpenTrunk(_perso, packet, false);
	   else House.OpenHouse(_perso, packet, false);
	  break;
		}
	}
}
