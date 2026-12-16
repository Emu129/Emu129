package org.icore.game.parse;

import org.icore.client.Player;
import org.icore.common.SocketManager;

public class ParseWaypoint {

	public static void parseWaypointPacket(String packet, Player _perso)
	{
		switch(packet.charAt(1))
		{
			case 'U'://Use
				Waypoint_use(packet, _perso);
			break;
			case 'u'://use zaapi
				Zaapi_use(packet, _perso);
			break;
			case 'v'://quitter zaapi
				Zaapi_close(_perso);
			break;
			case 'V'://Quitter
				Waypoint_quit(_perso);
			break;
			case 'w': //Quitter le panel prisme
				Prisme_close(_perso);
				break;
			case 'p': //Utiliser un prisme
				Prisme_use(packet, _perso);
				break;
		}
	}

	public static void Zaapi_close(Player _perso)
	{
		_perso.Zaapi_close();
	}
	
	public static void Prisme_close(Player _perso) {
		_perso.Prisme_close();
	}
	
	public static void Prisme_use(String packet, Player _perso) {
		if (_perso.getDeshonor() >= 2) {
			SocketManager.GAME_SEND_Im_PACKET(_perso, "183");
			return;
		}
		_perso.usePrisme(packet);
	}
	
	public static void Zaapi_use(String packet, Player _perso)
	{
		if(_perso.getDeshonor() >= 2) 
		{
			SocketManager.GAME_SEND_Im_PACKET(_perso, "183");
			return;
		}
		_perso.Zaapi_use(packet);
	}
	
	public static void Waypoint_quit(Player _perso)
	{
		_perso.stopZaaping();
	}

	public static void Waypoint_use(String packet, Player _perso)
	{
		short id = -1;
		try
		{
			id = Short.parseShort(packet.substring(2));
		}catch(Exception e){};
		if( id == -1)return;
		_perso.useZaap(id);
	}
	
}
