package org.icore.game;

import org.icore.client.Player;
import org.icore.common.SocketManager;
import org.icore.game.parse.ParseAccount;
import org.icore.game.parse.ParseBasic;
import org.icore.game.parse.ParseChanel;
import org.icore.game.parse.ParseConquest;
import org.icore.game.parse.ParseDialog;
import org.icore.game.parse.ParseEnemy;
import org.icore.game.parse.ParseEnvironment;
import org.icore.game.parse.ParseExchange;
import org.icore.game.parse.ParseFight;
import org.icore.game.parse.ParseFriend;
import org.icore.game.parse.ParseGame;
import org.icore.game.parse.ParseGroup;
import org.icore.game.parse.ParseGuild;
import org.icore.game.parse.ParseHouse;
import org.icore.game.parse.ParseHouseCode;
import org.icore.game.parse.ParseMount;
import org.icore.game.parse.ParseObject;
import org.icore.game.parse.ParseSpell;
import org.icore.game.parse.ParseWaypoint;

public class ParsePacket {

	public static void parsePacket(String packet, GameThread gt) {
		
		Player c = null;
		try {
			c = gt.get_compte().get_curPerso();
			c.refreshLastPacketTime();
		} catch (Exception e){}
		if (packet.length() > 250)
			return;
		
		
		switch(packet.charAt(0)) {
		case 'p': // 'p'
			if(packet.equals("ping"))
				SocketManager.GAME_SEND_PONG(gt.get_out());
			break;
			
		case 'q': // 'q'
			if(!packet.equals("qping")) return;
			if(c.get_fight() == null) return;
			SocketManager.GAME_SEND_QPONG(gt.get_out());
			break;
			
		case 'A':
			ParseAccount.parseAccountPacket(packet, gt);
			break;
			
		case 'C':
			ParseConquest.ParseConquestPacket(packet, c);
			break;
			
		case 'B':
			ParseBasic.parseBasicsPacket(packet, c);
			break;
			
		case 'c':
			ParseChanel.parseChanelPacket(packet, c);
			break;
			
		case 'D':
			ParseDialog.parseDialogPacket(packet, c);
			break;
			
		case 'E':
			ParseExchange.parseExchangePacket(packet, c);
			break;
			
		case 'e':
			ParseEnvironment.parseEnvironmentPacket(packet, c);
			break;
			
		case 'F':
			ParseFriend.parseFriendPacket(packet, c);
			break;
			
		case 'f':
			ParseFight.parseFightPacket(packet, c);
			break;
			
		case 'G':
			ParseGame.parseGamePacket(packet, c);
			break;
			
		case 'g':
			ParseGuild.parseGuildPacket(packet, c);
			break;
			
		case 'h':
			ParseHouse.parseHousePacket(packet, c);
			break;
			
		case 'i':
			ParseEnemy.parseEnemyPacket(packet, c);
			break;
			
		case 'K':
			ParseHouseCode.parseHouseCodePacket(packet, c);
			break;
			
		case 'O':
			ParseObject.parseObjectPacket(packet, c);
			break;
			
		case 'P':
			ParseGroup.parseGroupPacket(packet, c);
			break;
			
		case 'R':
			ParseMount.parseMountPacket(packet, c);
			break;
			
		case 'S':
			ParseSpell.parseSpellPacket(packet, c);
			break;
			
		case 'W':
			ParseWaypoint.parseWaypointPacket(packet, c);
			break;
			
		default:
			break;
		}
	}
	
}
