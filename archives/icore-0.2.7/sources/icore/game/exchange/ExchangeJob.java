package org.icore.game.exchange;

import java.util.Map.Entry;

import org.icore.client.Player;
import org.icore.common.SocketManager;
import org.icore.common.World;
import org.icore.object.job.Job.StatsMetier;

public class ExchangeJob {

	public static void Exchange_doAgain(Player _perso) {
		if (_perso.getCurJobAction() != null) {
			_perso.getCurJobAction().putLastCraftIngredients();
		}
	}
	
	public static void Book_open(String packet, Player _perso) {
		int v = Integer.parseInt(packet);
		if(!_perso.get_curCarte().hasatelierfor(v))return;
		switch(v){
		case 2:
			for(Entry<Integer,StatsMetier> al : World.upB.entrySet()){
				int i = al.getKey();
				SocketManager.GAME_SEND_EJ_PACKET(_perso, 2,i , al.getValue());
			}
			break;
		case 11:
			for(Entry<Integer,StatsMetier> al : World.upFE.entrySet()){
				int i = al.getKey();
				SocketManager.GAME_SEND_EJ_PACKET(_perso, 11,i , al.getValue());
			}
			break;
		case 13:
			for(Entry<Integer,StatsMetier> al : World.upSA.entrySet()){
				int i = al.getKey();
				SocketManager.GAME_SEND_EJ_PACKET(_perso, 13,i , al.getValue());
			}
			break;
		case 14:
			for(Entry<Integer,StatsMetier> al : World.upFM.entrySet()){
				int i = al.getKey();
				SocketManager.GAME_SEND_EJ_PACKET(_perso, 14,i , al.getValue());
			}
			break;
		case 15:
			for(Entry<Integer,StatsMetier> al : World.upCo.entrySet()){
				int i = al.getKey();
				SocketManager.GAME_SEND_EJ_PACKET(_perso, 15,i , al.getValue());
			}
			break;
		case 16:
			for(Entry<Integer,StatsMetier> al : World.upBi.entrySet()){
				int i = al.getKey();
				SocketManager.GAME_SEND_EJ_PACKET(_perso, 16,i , al.getValue());
			}
			break;
		case 17:
			for(Entry<Integer,StatsMetier> al : World.upFD.entrySet()){
				int i = al.getKey();
				SocketManager.GAME_SEND_EJ_PACKET(_perso, 17,i , al.getValue());
			}
			break;
		case 18:
			for(Entry<Integer,StatsMetier> al : World.upSB.entrySet()){
				int i = al.getKey();
				SocketManager.GAME_SEND_EJ_PACKET(_perso, 18,i , al.getValue());
			}
			break;
		case 19:
			for(Entry<Integer,StatsMetier> al : World.upSBg.entrySet()){
				int i = al.getKey();
				SocketManager.GAME_SEND_EJ_PACKET(_perso, 19,i , al.getValue());
			}
			break;
		case 20:
			for(Entry<Integer,StatsMetier> al : World.upFP.entrySet()){
				int i = al.getKey();
				SocketManager.GAME_SEND_EJ_PACKET(_perso, 20,i , al.getValue());
			}
			break;
		case 24:
			for(Entry<Integer,StatsMetier> al : World.upM.entrySet()){
				int i = al.getKey();
				SocketManager.GAME_SEND_EJ_PACKET(_perso, 24,i , al.getValue());
			}
			break;
		case 25:
			for(Entry<Integer,StatsMetier> al : World.upBou.entrySet()){
				int i = al.getKey();
				SocketManager.GAME_SEND_EJ_PACKET(_perso, 25,i , al.getValue());
			}
			break;
		case 26:
			for(Entry<Integer,StatsMetier> al : World.upAlchi.entrySet()){
				int i = al.getKey();
				SocketManager.GAME_SEND_EJ_PACKET(_perso, 26,i , al.getValue());
			}
			break;
		case 27:
			for(Entry<Integer,StatsMetier> al : World.upT.entrySet()){
				int i = al.getKey();
				SocketManager.GAME_SEND_EJ_PACKET(_perso, 27,i , al.getValue());
			}
			break;
		case 28:
			for(Entry<Integer,StatsMetier> al : World.upP.entrySet()){
				int i = al.getKey();
				SocketManager.GAME_SEND_EJ_PACKET(_perso, 28,i , al.getValue());
			}
			break;
		case 31:
			for(Entry<Integer,StatsMetier> al : World.upFH.entrySet()){
				int i = al.getKey();
				SocketManager.GAME_SEND_EJ_PACKET(_perso, 31,i , al.getValue());
			}
			break;
		case 36:
			for(Entry<Integer,StatsMetier> al : World.upFPc.entrySet()){
				int i = al.getKey();
				SocketManager.GAME_SEND_EJ_PACKET(_perso, 36,i , al.getValue());
			}
			break;
		case 41:
			for(Entry<Integer,StatsMetier> al : World.upC.entrySet()){
				int i = al.getKey();
				SocketManager.GAME_SEND_EJ_PACKET(_perso, 41,i , al.getValue());
			}
			break;
		case 43:
			for(Entry<Integer,StatsMetier> al : World.upFMD.entrySet()){
				int i = al.getKey();
				SocketManager.GAME_SEND_EJ_PACKET(_perso, 43,i , al.getValue());
			}
			break;
		case 44:
			for(Entry<Integer,StatsMetier> al : World.upFME.entrySet()){
				int i = al.getKey();
				SocketManager.GAME_SEND_EJ_PACKET(_perso, 44,i , al.getValue());
			}
			break;
		case 45:
			for(Entry<Integer,StatsMetier> al : World.upFMM.entrySet()){
				int i = al.getKey();
				SocketManager.GAME_SEND_EJ_PACKET(_perso, 45,i , al.getValue());
			}
			break;
		case 46:
			for(Entry<Integer,StatsMetier> al : World.upFMP.entrySet()){
				int i = al.getKey();
				SocketManager.GAME_SEND_EJ_PACKET(_perso, 46,i , al.getValue());
			}
			break;
		case 47:
				for(Entry<Integer,StatsMetier> al : World.upFMH.entrySet()){
					int i = al.getKey();
					SocketManager.GAME_SEND_EJ_PACKET(_perso, 47,i , al.getValue());
				}
				break;
			case 48:
				for(Entry<Integer,StatsMetier> al : World.upSMA.entrySet()){
					int i = al.getKey();
					SocketManager.GAME_SEND_EJ_PACKET(_perso, 48,i , al.getValue());
				}
				break;
			case 49:
				for(Entry<Integer,StatsMetier> al : World.upSMB.entrySet()){
					int i = al.getKey();
					SocketManager.GAME_SEND_EJ_PACKET(_perso, 49,i , al.getValue());
				}
				break;
			case 50:
				for(Entry<Integer,StatsMetier> al : World.upSMBg.entrySet()){
					int i = al.getKey();
					SocketManager.GAME_SEND_EJ_PACKET(_perso, 50,i , al.getValue());
				}
				break;
			case 56:
				for(Entry<Integer,StatsMetier> al : World.upBouc.entrySet()){
					int i = al.getKey();
					SocketManager.GAME_SEND_EJ_PACKET(_perso, 56,i , al.getValue());
				}
				break;
			case 58:
				for(Entry<Integer,StatsMetier> al : World.upPO.entrySet()){
					int i = al.getKey();
					SocketManager.GAME_SEND_EJ_PACKET(_perso, 58,i , al.getValue());
				}
				break;
			case 60:
				for(Entry<Integer,StatsMetier> al : World.upFBou.entrySet()){
					int i = al.getKey();
					SocketManager.GAME_SEND_EJ_PACKET(_perso, 60,i , al.getValue());
				}
				break;
			case 63:
				for(Entry<Integer,StatsMetier> al : World.upJM.entrySet()){
					int i = al.getKey();
					SocketManager.GAME_SEND_EJ_PACKET(_perso, 62,i , al.getValue());
				}
				break;
			case 64:
				for(Entry<Integer,StatsMetier> al : World.upCRM.entrySet()){
					int i = al.getKey();
					SocketManager.GAME_SEND_EJ_PACKET(_perso, 64,i , al.getValue());
				}
				break;
			case 65:
				for(Entry<Integer,StatsMetier> al : World.upBrico.entrySet()){
					int i = al.getKey();
					SocketManager.GAME_SEND_EJ_PACKET(_perso, 65,i , al.getValue());
				}
				break;
		default:
			return;
		}
	}	
}
