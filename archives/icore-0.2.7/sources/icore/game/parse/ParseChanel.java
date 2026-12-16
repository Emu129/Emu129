package org.icore.game.parse;

import org.icore.client.Player;
import org.icore.common.SQLManager;

public class ParseChanel {

	public static void parseChanelPacket(String packet, Player _perso)
	{
		switch(packet.charAt(1))
		{
			case 'C'://Changement des Canaux
				Chanels_change(packet, _perso);
			break;
		}
	}

	public static void Chanels_change(String packet, Player _perso)
	{
		String chan = packet.charAt(3)+"";
		switch(packet.charAt(2))
		{
			case '+'://Ajout du Canal
				_perso.addChanel(chan);
			break;
			case '-'://Desactivation du canal
				_perso.removeChanel(chan);
			break;
		}
		SQLManager.SAVE_PERSONNAGE(_perso, false);
	}
	
}
