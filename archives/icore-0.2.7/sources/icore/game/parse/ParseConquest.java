package org.icore.game.parse;

import org.icore.client.Player;
import org.icore.common.SocketManager;
import org.icore.common.World;
import org.icore.fight.extending.Prism;

public class ParseConquest {

	public static void ParseConquestPacket(String packet, Player _perso) {
		switch (packet.charAt(1)) {

			case 'b':
				SocketManager.SEND_Cb_CONQUETE(_perso, World.getRate(_perso.get_align()) + ";"
						+ World.getBalanceArea(_perso.get_curCarte().getSubArea().getArea(), _perso.get_align()));
				break;
			case 'B':
				double rate = World.getRate(_perso.get_align());
				double xrate = Math.rint( (_perso.getGrade() / 2.5) + 1);
				SocketManager.SEND_CB_BONUS_CONQUETE(_perso, rate + "," + rate + "," + rate + ";" + xrate + "," + xrate + ","
						+ xrate + ";" + rate + "," + rate + "," + rate);
				break;
			case 'W':
				geoConquest(packet, _perso);
				break;
			case 'I':
				protectConquest(packet, _perso);
				break;
			case 'F':
				joinProtectorsOfPrism(packet, _perso);
				break;
		}
	}
	
	public static void protectConquest(String packet, Player _perso) {
		switch (packet.charAt(2)) {
			case 'J':
				String str = _perso.parsePrisme();
				
				Prism Prismes = World.getPrisme(_perso.get_curCarte().getSubArea().getPrismeID());
				if (Prismes != null) {
					Prism.parseAttack(_perso);
					Prism.parseDefense(_perso);
				}
				SocketManager.SEND_CIJ_INFO_JOIN_PRISME(_perso, str);
				break;
			case 'V':
				SocketManager.SEND_CIV_INFOS_CONQUETE(_perso);
				break;
		}
	}
	
	public static void geoConquest(String packet, Player _perso) {
		switch (packet.charAt(2)) {
			case 'J':
				SocketManager.SEND_CW_INFO_CONQUETE(_perso, World.PrismesGeoposition(_perso.get_align()));
				break;
			case 'V':
				SocketManager.SEND_CIV_INFOS_CONQUETE(_perso);
				break;
		}
	}
	
	public static void joinProtectorsOfPrism(String packet, Player _perso) {
		switch (packet.charAt(2)) {
			case 'J':
				int PrismeID = _perso.get_curCarte().getSubArea().getPrismeID();
				Prism Prismes = World.getPrisme(PrismeID);
				if (Prismes == null)
					return;
				int FightID = -1;
				try {
					FightID = Prismes.getFightID();
				} catch (Exception e) {}
				short CarteID = -1;
				try {
					CarteID = Prismes.getCarte();
				} catch (Exception e) {}
				int cellID = -1;
				try {
					cellID = Prismes.getCell();
				} catch (Exception e) {}
				if (PrismeID == -1 || FightID == -1 || CarteID == -1 || cellID == -1)
					return;
				if (Prismes.getalignement() != _perso.get_align())
					return;
				if (_perso.get_fight() != null)
					return;
				if (_perso.get_curCarte().get_id() != CarteID) {
					_perso.setMapProt(_perso.get_curCarte());
					_perso.setCellProt(_perso.get_curCell());
					try {
						Thread.sleep(200);
						_perso.teleport(CarteID, cellID);
						Thread.sleep(400);
					} catch (Exception e) {}
				}
				
				World.getCarte(CarteID).getFight(FightID).joinPrismeFight(_perso, _perso.get_GUID(), PrismeID);
				for (Player z : World.getOnlinePersos()) {
					if (z == null)
						continue;
					if (z.get_align() != _perso.get_align())
						continue;
					Prism.parseDefense(z);
				}
				break;
		}
	}
	
}
