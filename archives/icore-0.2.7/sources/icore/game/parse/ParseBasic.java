package org.icore.game.parse;

import org.icore.client.Account;
import org.icore.client.Player;
import org.icore.client.check.FloodCheck;
import org.icore.command.GmCommand;
import org.icore.command.PlayerCommand;
import org.icore.common.SocketManager;
import org.icore.common.World;
import org.icore.game.GameSendThread;
import org.icore.game.GameServer;
import org.icore.kernel.Config;
import org.icore.kernel.Log;
import org.icore.object.Gmap;

public class ParseBasic {

	public static void parseBasicsPacket(String packet, Player _perso)
	{
		switch(packet.charAt(1))
		{
			case 'A'://Console
				Basic_console(packet, _perso);
			break;
			case 'a' : //Téléportation via géoposition... //Return / Skryn
				switch(packet.charAt(2)) {
				case 'M' :
					try {
						if (_perso.get_compte().get_vip() >= 1 || _perso.get_compte().get_gmLvl() > 0){
							
							String posComplete = packet.substring(3).trim() + "," + _perso.get_curCarte().getSubArea().getArea().getSuperArea().getID();
							if(World.cartesByPos.containsKey(posComplete)){
							Gmap c = World.cartesByPos.get(posComplete);
							_perso.teleport((short)c.get_id(), c.getRandomFreeCellID());
							}
						}else 
							return;
						
					} catch(Exception e) { }
					break;
					
					default : //fuck
						break;
				}
				break;
			case 'D':
				Basic_send_Date_Hour(_perso);
			break;
			case 'M':
				Basic_chatMessage(packet, _perso);
			break;
			case 'W':
				Basic_infosmessage(packet, _perso);
			break;
			case 'S':
				_perso.emoticone(packet.substring(2));
			break;
			case 'Y':
				Basic_state(packet, _perso);
			break;
		}
	}
	
	public static void Basic_console(String packet, Player _perso)
	{
		if(_perso.get_compte().getGameThread().getCommand() == null) 
			_perso.get_compte().getGameThread().setCommand(new GmCommand(_perso));
		_perso.get_compte().getGameThread().getCommand().consoleCommand(packet);
	}
	
	public static void Basic_state(String packet, Player _perso)
	{
		switch(packet.charAt(2))
		{
			case 'A': //Absent
				if(_perso._isAbsent)
				{

					SocketManager.GAME_SEND_Im_PACKET(_perso, "038");

					_perso._isAbsent = false;
				}
				else

				{
					SocketManager.GAME_SEND_Im_PACKET(_perso, "037");
					_perso._isAbsent = true;
				}
			break;
			case 'I': //Invisible
				if(_perso._isInvisible)
				{
					SocketManager.GAME_SEND_Im_PACKET(_perso, "051");
					_perso._isInvisible = false;
				}
				else
				{
					SocketManager.GAME_SEND_Im_PACKET(_perso, "050");
					_perso._isInvisible = true;
				}
			break;
		}
	}
	
	public static void Basic_chatMessage(String packet, Player _perso)
	{
		String msg = "";
		String log_msg = "";
		if(_perso.isMuted())
		{
			if(_perso.get_compte() != null)
			{
				_perso.get_compte().sendMutedIM();
			}
			return;
		}
		packet = packet.replace("<", "");
		packet = packet.replace(">", "");
		if(packet.length() == 3)return;
		
		GameSendThread _out = _perso.get_compte().getGameThread().get_out();
		Account _compte = _perso.get_compte();
		long _timeLastsave = _perso.get_compte().getGameThread().get_timeLastsave();
		long _timeLastTradeMsg = _perso.get_compte().getGameThread().get_timeLastTradeMsg();
		long _timeLastRecrutmentMsg = _perso.get_compte().getGameThread().get_timeLastRecrutmentMsg();
		long _timeLastAlignMsg = _perso.get_compte().getGameThread().get_timeLastAlignMsg();
		long _timeLastIncarnamMsg = _perso.get_compte().getGameThread().get_timeLastIncarnamMsg();
		
		switch(packet.charAt(2))
		{
			case '*'://Canal noir
				if(!_perso.get_canaux().contains(packet.charAt(2)+""))return;
				msg = packet.split("\\|",2)[1];
				if(msg.isEmpty()) return;
				if (PlayerCommand.launchNewCommand(msg, _perso, _perso.get_compte(), _timeLastsave, _out))
					return;
				if (FloodCheck.isFlooding(_perso, msg))
					return;
				
				if(_perso.get_fight() == null)
				{
					if(_perso.get_curCarte().isMuted() && _perso.get_compte().get_gmLvl() == 0)
					{
						SocketManager.GAME_SEND_MESSAGE(_perso, "La map actuelle a été mutée.", Config.CONFIG_MOTD_COLOR);
						return;
					}
					log_msg = "[Map "+_perso.get_curCarte().get_id()+"] : "+msg;
					SocketManager.GAME_SEND_cMK_PACKET_TO_MAP(_perso.get_curCarte(), "", _perso.get_GUID(), _perso.get_name(), msg);
				}
				else
				{
					SocketManager.GAME_SEND_cMK_PACKET_TO_FIGHT(_perso.get_fight(), 7, "", _perso.get_GUID(), _perso.get_name(), msg);
					log_msg = "[Map "+_perso.get_curCarte().get_id()+" Combat "+_perso.get_fight().get_id()+"] : "+msg;
				}
				FloodCheck.updateFloodInfos(_perso, msg);
			break;
			case '#'://Canal Equipe
				if(!_perso.get_canaux().contains(packet.charAt(2)+""))return;
				if(_perso.get_fight() != null)
				{
					msg = packet.split("\\|",2)[1];
					if (PlayerCommand.launchNewCommand(msg, _perso, _compte, _timeLastsave, _out))
						return;
					if (FloodCheck.isFlooding(_perso, msg))
						return;
					int team = _perso.get_fight().getTeamID(_perso.get_GUID());
					if(team == -1)return;
					SocketManager.GAME_SEND_cMK_PACKET_TO_FIGHT(_perso.get_fight(), team, "#", _perso.get_GUID(), _perso.get_name(), msg);
					log_msg = "[Map "+_perso.get_curCarte().get_id()+" Combat "+_perso.get_fight().get_id()+" Equipe "+team+"] : "+msg;
					FloodCheck.updateFloodInfos(_perso, msg);
				}
			break;
			case '$'://Canal groupe
				if(!_perso.get_canaux().contains(packet.charAt(2)+""))return;
				if(_perso.getGroup() == null)break;
				msg = packet.split("\\|",2)[1];
				if (PlayerCommand.launchNewCommand(msg, _perso, _perso.get_compte(), _timeLastsave, _out))
					return;
				if (FloodCheck.isFlooding(_perso, msg))
					return;
				SocketManager.GAME_SEND_cMK_PACKET_TO_GROUP(_perso.getGroup(), "$", _perso.get_GUID(), _perso.get_name(), msg);
				log_msg = "[Groupe "+_perso.getGroup().getChief().get_GUID()+"] : "+msg;
				FloodCheck.updateFloodInfos(_perso, msg);
			break;
			
			case ':'://Canal commerce
				if(!_perso.get_canaux().contains(packet.charAt(2)+""))return;
				long l;
				if((l = System.currentTimeMillis() - _timeLastTradeMsg) < Config.FLOOD_TIME && _perso.get_compte().get_gmLvl() < 3)
				{
					l = (Config.FLOOD_TIME  - l)/1000;//On calcul la différence en secondes
					SocketManager.GAME_SEND_Im_PACKET(_perso, "0115;"+((int)Math.ceil(l)+1));
					FloodCheck.updateFloodInfos(_perso, msg);
					return;
				}
				_timeLastTradeMsg = System.currentTimeMillis();
				msg = packet.split("\\|",2)[1];
				if (PlayerCommand.launchNewCommand(msg, _perso, _perso.get_compte(), _timeLastsave, _out))
					return;
				if (FloodCheck.isFlooding(_perso, msg))
					return;
				log_msg = "[Commerce] : "+msg;
				FloodCheck.updateFloodInfos(_perso, msg);
				SocketManager.GAME_SEND_cMK_PACKET_TO_ALL(":", _perso.get_GUID(), _perso.get_name(), msg);
			break;
			case '@'://Canal Admin
				if(_perso.get_compte().get_gmLvl() ==0)return;
				msg = packet.split("\\|",2)[1];
				if (PlayerCommand.launchNewCommand(msg, _perso, _perso.get_compte(), _timeLastsave, _out))
					return;
				if (FloodCheck.isFlooding(_perso, msg))
					return;
				SocketManager.GAME_SEND_cMK_PACKET_TO_ADMIN("@", _perso.get_GUID(), _perso.get_name(), msg);
				log_msg = "[Admin] : "+msg;
				FloodCheck.updateFloodInfos(_perso, msg);
			break;
			case '?'://Canal recrutement
				if(!_perso.get_canaux().contains(packet.charAt(2)+""))return;
				long j;
				if((j = System.currentTimeMillis() - _timeLastRecrutmentMsg) < Config.FLOOD_TIME && _perso.get_compte().get_gmLvl() < 3)
				{
					j = (Config.FLOOD_TIME  - j)/1000;//On calcul la différence en secondes
					SocketManager.GAME_SEND_Im_PACKET(_perso, "0115;"+((int)Math.ceil(j)+1));
					FloodCheck.updateFloodInfos(_perso, msg);
					return;
				}
				_timeLastRecrutmentMsg = System.currentTimeMillis();
				msg = packet.split("\\|",2)[1];
				if (PlayerCommand.launchNewCommand(msg, _perso, _perso.get_compte(), _timeLastsave, _out))
					return;
				if (FloodCheck.isFlooding(_perso, msg))
					return;
				SocketManager.GAME_SEND_cMK_PACKET_TO_ALL("?", _perso.get_GUID(), _perso.get_name(), msg);
				log_msg = "[Recrutement] : "+msg;
				FloodCheck.updateFloodInfos(_perso, msg);
			break;
			case '%'://Canal guilde
				if(!_perso.get_canaux().contains(packet.charAt(2)+""))return;
				if(_perso.get_guild() == null)return;
				msg = packet.split("\\|",2)[1];
				if (PlayerCommand.launchNewCommand(msg, _perso, _perso.get_compte(), _timeLastsave, _out))
					return;
				if (FloodCheck.isFlooding(_perso, msg))
					return;
				SocketManager.GAME_SEND_cMK_PACKET_TO_GUILD(_perso.get_guild(), "%", _perso.get_GUID(), _perso.get_name(), msg);
				log_msg = "[Guide "+_perso.get_guild().get_name()+"] : "+msg;
				FloodCheck.updateFloodInfos(_perso, msg);
			break;
			case 0xC2://Canal 
			break;
			case '!'://Alignement
				if(!_perso.get_canaux().contains(packet.charAt(2)+""))return;
				if(_perso.get_align() == 0) return;
				if(_perso.getDeshonor() >= 1) 
				{
					SocketManager.GAME_SEND_Im_PACKET(_perso, "183");
					return;
				}
				long k;
				if((k = System.currentTimeMillis() - _timeLastAlignMsg) < Config.FLOOD_TIME && _perso.get_compte().get_gmLvl() < 3)
				{
					k = (Config.FLOOD_TIME  - k)/1000;//On calcul la différence en secondes
					SocketManager.GAME_SEND_Im_PACKET(_perso, "0115;"+((int)Math.ceil(k)+1));
					return;
				}
				_timeLastAlignMsg = System.currentTimeMillis();
				msg = packet.split("\\|",2)[1];
				if (PlayerCommand.launchNewCommand(msg, _perso, _compte, _timeLastsave, _out))
					return;
				if (FloodCheck.isFlooding(_perso, msg))
					return;
				SocketManager.GAME_SEND_cMK_PACKET_TO_ALIGN("!", _perso.get_GUID(), _perso.get_name(), msg, _perso);
				log_msg = "[Alignement "+_perso.get_align()+"] : "+msg;
				FloodCheck.updateFloodInfos(_perso, msg);
			break;
			case '^':// Canal Incarnam 
				msg = packet.split("\\|", 2)[1]; 
				long x; 
				if((x = System.currentTimeMillis() - _timeLastIncarnamMsg) < Config.FLOOD_TIME) 
				{
					x = (Config.FLOOD_TIME - x)/1000;//Calculamos a diferença em segundos 
					SocketManager.GAME_SEND_Im_PACKET(_perso, "0115;"+((int)Math.ceil(x)+1)); 
					return; 
				} 
				_timeLastIncarnamMsg = System.currentTimeMillis();
				msg = packet.split("\\|",2)[1];
				if (PlayerCommand.launchNewCommand(msg, _perso, _perso.get_compte(), _timeLastsave, _out))
					return;
				if (FloodCheck.isFlooding(_perso, msg))
					return;
				SocketManager.GAME_SEND_cMK_PACKET_INCARNAM_CHAT(_perso, "^", _perso.get_GUID(), _perso.get_name(), msg); 
				log_msg = "[Incarnam] : "+msg;
				FloodCheck.updateFloodInfos(_perso, msg);
			break;
			default:
				String nom = packet.substring(2).split("\\|")[0];
				msg = packet.split("\\|",2)[1];
				if(nom.length() <= 1)
					GameServer.addToLog("ChatHandler: Chanel non gere : "+nom);
				else
				{
					Player target = World.getPersoByName(nom);
					if(target == null)//si le personnage n'existe pas
					{
						SocketManager.GAME_SEND_CHAT_ERROR_PACKET(_out, nom);
						return;
					}
					if(target.get_compte() == null)
					{
						SocketManager.GAME_SEND_CHAT_ERROR_PACKET(_out, nom);
						return;
					}
					if(target.get_compte().getGameThread() == null)//si le perso n'est pas co
					{
						SocketManager.GAME_SEND_CHAT_ERROR_PACKET(_out, nom);
						return;
					}
					if(target.get_compte().isEnemyWith(_perso.get_compte().get_GUID()) == true || !target.isDispo(_perso))
					{
						SocketManager.GAME_SEND_Im_PACKET(_perso, "114;"+target.get_name());
						return;
					}
					SocketManager.GAME_SEND_cMK_PACKET(target, "F", _perso.get_GUID(), _perso.get_name(), msg);
					SocketManager.GAME_SEND_cMK_PACKET(_perso, "T", target.get_GUID(), target.get_name(), msg);
					log_msg = "[MP à "+target.get_name()+"] : "+msg;
				}
			break;
		}
		Log.addToChatLog("["+_perso.get_compte().get_curIP()+"] ("+_perso.get_compte().get_name()+", "+_perso.get_name()+") "+log_msg);
	}

	public static void Basic_send_Date_Hour(Player _perso)
	{
		GameSendThread _out = _perso.get_compte().getGameThread().get_out();
		SocketManager.GAME_SEND_SERVER_DATE(_out);
		SocketManager.GAME_SEND_SERVER_HOUR(_out);
	}
	
	public static void Basic_infosmessage(String packet, Player _perso)
	{
			packet = packet.substring(2);
			Player T = World.getPersoByName(packet);
			if(T == null) return;
			SocketManager.GAME_SEND_BWK(_perso, T.get_compte().get_pseudo()+"|1|"+T.get_name()+"|-1");
	}
	
}
