package org.icore.game.parse;

import org.icore.client.Player;
import org.icore.object.House;

public class ParseHouse {

	public static void parseHousePacket(String packet, Player _character) {
		switch(packet.charAt(1))
		{
		case 'B'://Acheter la maison
			packet = packet.substring(2);
			House.HouseAchat(_character);
		break;
		case 'G'://Maison de guilde
			packet = packet.substring(2);
			if(packet.isEmpty()) packet = null;
			House.parseHG(_character, packet);
		break;
		case 'Q'://Quitter/Expulser de la maison
			packet = packet.substring(2);
			House.Leave(_character, packet);
		break;
		case 'S'://Modification du prix de vente
			packet = packet.substring(2);
			House.SellPrice(_character, packet);
		break;
		case 'V'://Fermer fenetre d'achat
			House.closeBuy(_character);
		break;
		}
	}
	
}
