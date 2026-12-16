package org.icore.command;

//import org.icore.game.GameServer;

import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.sql.ResultSet;
import java.util.Map;
import java.util.Map.Entry;
import java.util.TreeMap;

import javax.swing.Timer;

import org.icore.client.Account;
import org.icore.client.Player;
import org.icore.common.Constant;
import org.icore.common.CryptManager;
import org.icore.common.Formulas;
import org.icore.common.Pathfinding;
import org.icore.common.SQLManager;
import org.icore.common.SocketManager;
import org.icore.common.World;
import org.icore.common.World.ItemSet;
import org.icore.fight.Fight;
import org.icore.fight.arena.Team;
import org.icore.fight.extending.Monster.MobGroup;
import org.icore.game.GameSendThread;
import org.icore.game.GameServer.SaveThread;
import org.icore.game.GameThread;
import org.icore.game.tool.AllColor;
import org.icore.game.tool.Util;
import org.icore.kernel.Config;
import org.icore.kernel.Log;
import org.icore.kernel.Main;
import org.icore.object.Action;
import org.icore.object.AuctionHouse.HdvEntry;
import org.icore.object.Gmap;
import org.icore.object.Gmap.MountPark;
import org.icore.object.NpcTemplates;
import org.icore.object.NpcTemplates.NPC;
import org.icore.object.NpcTemplates.NPC_question;
import org.icore.object.NpcTemplates.NPC_reponse;
import org.icore.object.Objects;
import org.icore.object.Objects.ObjTemplate;
import org.icore.object.job.Job.StatsMetier;

public class GmCommand {
	Account _compte;
	Player _perso;
	GameSendThread _out;
	// Sauvegarde
	private boolean _TimerStart = false;
	Timer _timer;
	//GmLevels
	public static Map<String, Integer> gmCommands = new TreeMap<String, Integer>();

	private Timer createTimer(final int time) {
		ActionListener action = new ActionListener() {
			int Time = time;

			public void actionPerformed(ActionEvent event) {
				Time = Time - 1;
				if (Time == 1) {
					SocketManager.GAME_SEND_Im_PACKET_TO_ALL("115;" + Time
							+ " minute");
				} else {
					SocketManager.GAME_SEND_Im_PACKET_TO_ALL("115;" + Time
							+ " minutes");
				}
				if (Time <= 0) {
					for (Player perso : World.getOnlinePersos()) {
						perso.get_compte().getGameThread().kick();
					}
					System.exit(0);
				}
			}
		};
		// Génération du repeat toutes les minutes.
		return new Timer(60000, action);// 60000
	}

	public GmCommand(Player perso) {
		this._compte = perso.get_compte();
		this._perso = perso;
		
		this._out = _compte.getGameThread().get_out();
	}

	public void consoleCommand(String packet) {

		if (_compte.get_gmLvl() < 1) {
			_compte.getGameThread().closeSocket();
			return;
		}

		String msg = packet.substring(2);
		String[] infos = msg.split(" ");
		if (infos.length == 0)
			return;
		String command = infos[0];

		if (Config.canLog) {
			Log.addToMjLog(msg + " <=" + _compte.get_curIP() + " : "
					+ _compte.get_name() + " / " + _perso.get_name());
		}

		if (_compte.get_gmLvl() > 0) {
			launchNewGmCommand(command, infos, msg);
		}
	}

	public void launchNewGmCommand(String gmCommand, String[] infos, String msg)
	{
		String c = "";
		if (gmCommand.contains(" "))
			c = gmCommand.split(" ")[0];
		else
			c = gmCommand;
		
		if (gmCommands.containsKey(c.toLowerCase()))
		{
			int gmLvl = gmCommands.get(c.toLowerCase());
			if (_compte.get_gmLvl() < gmLvl) {
				SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, "Le rang "+gmLvl+" est nécessaire pour éxécuter cette commande ! INFOS pour la liste");
				return;
			}
			
			else if (gmCommand.equalsIgnoreCase("INFOS")) {
				String content = "\nCommandes disponibles pour Gm "+_compte.get_gmLvl()+"\n";
				for (Entry<String, Integer> gm: gmCommands.entrySet())
				{
					if (gm.getValue() <= _compte.get_gmLvl())
					{
						content += "\n"+gm.getKey();
					}
				}
				SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, content);
				return;
			}
			else if (gmCommand.equalsIgnoreCase("REFRESHMOBS")) {
				_perso.get_curCarte().refreshSpawns();
				String mess = "Mob Spawn refreshed!";
				SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, mess);
				return;
			} 
			else if (gmCommand.equalsIgnoreCase("ANTIFLOOD"))
			{
				if (infos[1] == null)
				{
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, "Syntax ERROR: ANTIFLOOD + PLAYER");
					return;
				}
				Player P = World.getPersoByName(infos[1]);
				if (P == null) {
					String str = "Le personnage n'existe pas";
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
					return;
				}
				if (!P.get_compte().isAFlooder())
				{
					P.get_compte().setAFlooder(true);
					SocketManager.GAME_SEND_MESSAGE_TO_ALL("Le joueur <b>"+P.get_name()+"</b> est désormais soumis à l'antiflood du serveur par le modérateur "+_perso.get_name()+" !", Config.CONFIG_MOTD_COLOR);
				}
				else
				{
					P.get_compte().setAFlooder(false);
					P.get_compte().setFloodGrade(0);
					SocketManager.GAME_SEND_MESSAGE_TO_ALL("Le modérateur <b>"+_perso.get_name()+"</b> a désactivé l'antiflood actif sur le joueur "+P.get_name()+" !", Config.CONFIG_MOTD_COLOR);
				}
				return;
			}
			
			else if (gmCommand.equalsIgnoreCase("MAPINFO")) {
				String mess = "==========\n" + "Liste des Npcs de la carte:";
				SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, mess);
				Gmap map = _perso.get_curCarte();
				for (Entry<Integer, NPC> entry : map.get_npcs().entrySet()) {
					mess = entry.getKey() + " "
							+ entry.getValue().get_template().get_id() + " "
							+ entry.getValue().get_cellID() + " "
							+ entry.getValue().get_template().get_initQuestionID();
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, mess);
				}
				mess = "Liste des groupes de monstres:";
				SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, mess);
				for (Entry<Integer, MobGroup> entry : map.getMobGroups().entrySet()) {
					mess = entry.getKey() + " " + entry.getValue().getCellID()
							+ " " + entry.getValue().getAlignement() + " "
							+ entry.getValue().getSize();
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, mess);
				}
				mess = "==========";
				SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, mess);
				return;
			} else if (gmCommand.equalsIgnoreCase("WHO")) {
				String mess = "==========\n" + "Liste des joueurs en ligne:";
				SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, mess);
				int diff = Config.gameServer.getClients().size() - 30;
				for (byte b = 0; b < 30; b++) {
					if (b == Config.gameServer.getClients().size())
						break;
					GameThread GT = Config.gameServer.getClients().get(b);
					Player P = GT.getPerso();
					if (P == null)
						continue;
					mess = P.get_name() + "(" + P.get_GUID() + ") ";

					switch (P.get_classe()) {
					case Constant.CLASS_FECA:
						mess += "Fec";
						break;
					case Constant.CLASS_OSAMODAS:
						mess += "Osa";
						break;
					case Constant.CLASS_ENUTROF:
						mess += "Enu";
						break;
					case Constant.CLASS_SRAM:
						mess += "Sra";
						break;
					case Constant.CLASS_XELOR:
						mess += "Xel";
						break;
					case Constant.CLASS_ECAFLIP:
						mess += "Eca";
						break;
					case Constant.CLASS_ENIRIPSA:
						mess += "Eni";
						break;
					case Constant.CLASS_IOP:
						mess += "Iop";
						break;
					case Constant.CLASS_CRA:
						mess += "Cra";
						break;
					case Constant.CLASS_SADIDA:
						mess += "Sad";
						break;
					case Constant.CLASS_SACRIEUR:
						mess += "Sac";
						break;
					case Constant.CLASS_PANDAWA:
						mess += "Pan";
						break;
					default:
						mess += "Unk";
					}
					mess += " ";
					mess += (P.get_sexe() == 0 ? "M" : "F") + " ";
					mess += P.get_lvl() + " ";
					mess += P.get_curCarte().get_id() + "("
							+ P.get_curCarte().getX() + "/"
							+ P.get_curCarte().getY() + ") ";
					mess += P.get_fight() == null ? "" : "Combat ";
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, mess);
				}
				if (diff > 0) {
					mess = "Et " + diff + " autres personnages";
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, mess);
				}
				mess = "==========\n";
				SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, mess);
				return;
			} else if (gmCommand.equalsIgnoreCase("SHOWFIGHTPOS")) {
				String mess = "Liste des StartCell [teamID][cellID]:";
				SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, mess);
				String places = _perso.get_curCarte().get_placesStr();
				if (places.indexOf('|') == -1 || places.length() < 2) {
					mess = "Les places n'ont pas ete definies";
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, mess);
					return;
				}
				String team0 = "", team1 = "";
				String[] p = places.split("\\|");
				try {
					team0 = p[0];
				} catch (Exception e) {
				}
				;
				try {
					team1 = p[1];
				} catch (Exception e) {
				}
				;
				mess = "Team 0:\n";
				for (int a = 0; a <= team0.length() - 2; a += 2) {
					String code = team0.substring(a, a + 2);
					mess += CryptManager.cellCode_To_ID(code);
				}
				SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, mess);
				mess = "Team 1:\n";
				for (int a = 0; a <= team1.length() - 2; a += 2) {
					String code = team1.substring(a, a + 2);
					mess += CryptManager.cellCode_To_ID(code) + " , ";
				}
				SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, mess);
				return;
			} else if(gmCommand.equalsIgnoreCase("DEBUGS"))
	        {
				Config.CONFIG_DEBUG = true;
				Config.SMALL_DEBUG = true;
	        }
				else if(gmCommand.equalsIgnoreCase("DEBUG"))
	        
	        {
	            Player perso = _perso;
	            try
	            {
	                perso = World.getPersoByName(infos[1]);
	            }
	            catch(Exception e)
	            {
	                perso = _perso;
	            }
	            if (perso == null){
	            	String str = "Le personnage n'a pas ete trouve";
	            	SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
	            	return;
	            }
	            	
	            SocketManager.GAME_SEND_GV_PACKET(perso);
	            perso.set_duelID(-1);
	            perso.set_ready(false);
	            perso.fullPDV();
	            try{
	        		perso.get_fight().leftFight(perso, null, true);
	            }catch (Exception e) {}
	            perso.set_fight(null);
	            SocketManager.GAME_SEND_GV_PACKET(perso);
	            SocketManager.GAME_SEND_ADD_PLAYER_TO_MAP(perso.get_curCarte(), perso);
	            perso.get_curCell().addPerso(perso);
	            return;
	        }else if (gmCommand.equalsIgnoreCase("CREATEGUILD")) {
				Player perso = _perso;
				if (infos.length > 1) {
					perso = World.getPersoByName(infos[1]);
				}
				if (perso == null) {
					String mess = "Le personnage n'existe pas.";
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, mess);
					return;
				}

				if (!perso.isOnline()) {
					String mess = "Le personnage " + perso.get_name()
							+ " n'etait pas connecte";
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, mess);
					return;
				}
				if (perso.get_guild() != null || perso.getGuildMember() != null) {
					String mess = "Le personnage " + perso.get_name()
							+ " a deja une guilde";
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, mess);
					return;
				}
				SocketManager.GAME_SEND_gn_PACKET(perso);
				String mess = perso.get_name()
						+ ": Panneau de creation de guilde ouvert";
				SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, mess);
				return;
			} else if (gmCommand.equalsIgnoreCase("TOOGLEAGGRO")) {
				Player perso = _perso;

				String name = null;
				try {
					name = infos[1];
				} catch (Exception e) {
				}
				;

				perso = World.getPersoByName(name);

				if (perso == null) {
					String mess = "Le personnage n'existe pas.";
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, mess);
					return;
				}

				perso.set_canAggro(!perso.canAggro());
				String mess = perso.get_name();
				if (perso.canAggro())
					mess += " peut maintenant etre aggresser";
				else
					mess += " ne peut plus etre agresser";
				SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, mess);

				if (!perso.isOnline()) {
					mess = "(Le personnage " + perso.get_name()
							+ " n'etait pas connecte)";
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, mess);
				}
			} else if (gmCommand.equalsIgnoreCase("ANNOUNCE")) {
				infos = msg.split(" ", 2);
				String mess = infos[1];
				SocketManager.GAME_SEND_MESSAGE_TO_ALL(mess,
						Config.CONFIG_MOTD_COLOR);
				return;
			} else if (gmCommand.equalsIgnoreCase("DEMORPH")) {
				Player target = _perso;
				if (infos.length > 1)// Si un nom de perso est spécifié
				{
					target = World.getPersoByName(infos[1]);
					if (target == null) {
						String str = "Le personnage n'a pas ete trouve";
						SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
						return;
					}
				}
				int morphID = target.get_classe() * 10 + target.get_sexe();
				target.set_gfxID(morphID);
				SocketManager.GAME_SEND_ERASE_ON_MAP_TO_MAP(target.get_curCarte(),
						target.get_GUID());
				SocketManager.GAME_SEND_ADD_PLAYER_TO_MAP(target.get_curCarte(),
						target);
				String str = "Le joueur a ete transforme";
				SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
			} else if (gmCommand.equalsIgnoreCase("GONAME")
					|| gmCommand.equalsIgnoreCase("JOIN")) {
				Player P = World.getPersoByName(infos[1]);
				if (P == null) {
					String str = "Le personnage n'existe pas";
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
					return;
				}
				short mapID = P.get_curCarte().get_id();
				int cellID = P.get_curCell().getID();

				Player target = _perso;
				if (infos.length > 2)// Si un nom de perso est spécifié
				{
					target = World.getPersoByName(infos[2]);
					if (target == null) {
						String str = "Le personnage n'a pas ete trouve";
						SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
						return;
					}
					if (target.get_fight() != null) {
						String str = "La cible est en combat";
						SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
						return;
					}
				}
				target.teleport(mapID, cellID);
				String str = "Le joueur a ete teleporte";
				SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
			} else if (gmCommand.equalsIgnoreCase("NAMEGO")) {
				Player target = World.getPersoByName(infos[1]);
				if (target == null) {
					String str = "Le personnage n'existe pas";
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
					return;
				}
				if (target.get_fight() != null) {
					String str = "La cible est en combat";
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
					return;
				}
				Player P = _perso;
				if (infos.length > 2)// Si un nom de perso est spécifié
				{
					P = World.getPersoByName(infos[2]);
					if (P == null) {
						String str = "Le personnage n'a pas ete trouve";
						SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
						return;
					}
				}
				if (P.isOnline()) {
					short mapID = P.get_curCarte().get_id();
					int cellID = P.get_curCell().getID();
					target.teleport(mapID, cellID);
					String str = "Le joueur a ete teleporte";
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
				} else {
					String str = "Le joueur n'est pas en ligne";
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
				}
			} else if (gmCommand.equalsIgnoreCase("NAMEANNOUNCE")) {
				infos = msg.split(" ", 2);
				String prefix = "[" + _perso.get_name() + "]";
				SocketManager.GAME_SEND_MESSAGE_TO_ALL(prefix + infos[1],
						Config.CONFIG_MOTD_COLOR);
				return;
			} else if (gmCommand.equalsIgnoreCase("TELEPORT")) {
				short mapID = -1;
				int cellID = -1;
				try {
					mapID = Short.parseShort(infos[1]);
					cellID = Integer.parseInt(infos[2]);
				} catch (Exception e) {
				}
				;
				if (mapID == -1 || cellID == -1 || World.getCarte(mapID) == null) {
					String str = "MapID ou cellID invalide";
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
					return;
				}
				if (World.getCarte(mapID).getCase(cellID) == null) {
					String str = "MapID ou cellID invalide";
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
					return;
				}
				Player target = _perso;
				if (infos.length > 3)// Si un nom de perso est spécifié
				{
					target = World.getPersoByName(infos[3]);
					if (target == null || target.get_fight() != null) {
						String str = "Le personnage n'a pas ete trouve ou est en combat";
						SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
						return;
					}
				}
				target.teleport(mapID, cellID);
				String str = "Le joueur a ete teleporte";
				SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
			} else if (gmCommand.equalsIgnoreCase("GOMAP")) {
				int mapX = 0;
				int mapY = 0;
				int cellID = 311;
				int contID = 0;// Par défaut Amakna
				try {
					mapX = Integer.parseInt(infos[1]);
					mapY = Integer.parseInt(infos[2]);
					cellID = Integer.parseInt(infos[3]);
					contID = Integer.parseInt(infos[4]);
				} catch (Exception e) {
				}
				;
				Gmap map = World.getCarteByPosAndCont(mapX, mapY, contID);
				if (map == null) {
					String str = "Position ou continent invalide";
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
					return;
				}
				if (map.getCase(cellID) == null) {
					String str = "CellID invalide";
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
					return;
				}
				Player target = _perso;
				if (infos.length > 5)// Si un nom de perso est spécifié
				{
					target = World.getPersoByName(infos[5]);
					if (target == null || target.get_fight() != null) {
						String str = "Le personnage n'a pas ete trouve ou est en combat";
						SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
						return;
					}
					if (target.get_fight() != null) {
						String str = "La cible est en combat";
						SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
						return;
					}
				}
				target.teleport(map.get_id(), cellID);
				String str = "Le joueur a ete teleporte";
				SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
			}
			else if (gmCommand.equalsIgnoreCase("MUTEMAP")) {
				if (infos.length < 2) {
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out,
							"Vous devez préciser un temps en secondes");
					return;
				}
				long time = Long.parseLong(infos[1]);
				Gmap map = _perso.get_curCarte();
				map.muteMap(time);
				SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out,
						"Vous avez effectué un mute sur la map actuelle.");
				return;
			} else if (gmCommand.equalsIgnoreCase("UNMUTEMAP")) {
				Gmap map = _perso.get_curCarte();
				if (map.isMuted()) {
					map.unMuteMap();
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out,
							"La map a été démutée");
				} else {
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out,
							"La map n'est pas mutée");
				}
				return;

			} else if (gmCommand.equalsIgnoreCase("MAPANNOUNCE")) {
				if (infos.length >= 2) {
					String message = msg.split(" ", 2)[1];
					message = BeautifullMessage(message);
					SocketManager.GAME_SEND_Im_PACKET_TO_MAP(_perso.get_curCarte(),
							new StringBuilder("1243;").append(_perso.get_name())
									.append("~").append(message).toString());
					for (Fight f : _perso.get_curCarte().get_fights2().values()) {
						SocketManager.GAME_SEND_Im_PACKET_TO_FIGHT(f, 7,
								new StringBuilder("1243;")
										.append(_perso.get_name()).append("~")
										.append(message).toString());
					}
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out,
							"Message envoyé.");
				} else
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out,
							"Vous n'avez pas précisé de message.");
				return;
			} else if (gmCommand.equalsIgnoreCase("MUTE")) {
				Player perso = _perso;
				String message = "";
				String name = null;
				int time = 0;
				try {
					name = infos[1];
					time = Integer.parseInt(infos[2]);
					if (infos.length >= 4)
						message = msg.split(" ", 4)[3];
				} catch (Exception e) {
				}
				;

				perso = World.getPersoByName(name);
				if (perso == null || time <= 0) {
					String mess = "Le personnage n'existe pas ou la duree est invalide.";
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, mess);
					return;
				}
				String mess = "Vous avez mute " + perso.get_name() + " pour "
						+ time + " minutes";
				if (perso.get_compte() == null) {
					mess = "(Le personnage " + perso.get_name()
							+ " n'etait pas connecte)";
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, mess);
					return;
				}
				perso.get_compte().mute(time, message, _perso.get_name());
				SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, mess);

				if (!perso.isOnline()) {
					mess = "(Le personnage " + perso.get_name()
							+ " n'etait pas connecte)";
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, mess);
				} else {
					String temps_str = time+" minute" + ((time > 1)?"s":"");
					SocketManager.GAME_SEND_MESSAGE_TO_ALL("Le joueur "+perso.get_name()+" est mute <b>"+temps_str+"</b> par "+_perso.get_name()+" pour la raison suivante: "+message, Config.CONFIG_MOTD_COLOR);
					
				}
				return;
			} else if (gmCommand.equalsIgnoreCase("UNMUTE")) {
				Player perso = _perso;

				String name = null;
				try {
					name = infos[1];
				} catch (Exception e) {
				}
				;

				perso = World.getPersoByName(name);
				if (perso == null) {
					String mess = "Le personnage n'existe pas.";
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, mess);
					return;
				}

				perso.get_compte().unMute();
				String mess = "Vous avez unmute " + perso.get_name();
				SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, mess);
				
				if (!perso.isOnline()) {
					mess = "(Le personnage " + perso.get_name()
							+ " n'etait pas connecte)";
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, mess);
				}
			} else if (gmCommand.equalsIgnoreCase("KICK")) {
				Player perso = _perso;
				String name = null;
				String message = "";
				try {
					name = infos[1];
					if (infos.length >= 3)
						message = msg.split(" ", 3)[2];
				} catch (Exception e) {
				}
				
				perso = World.getPersoByName(name);
				if (perso == null) {
					String mess = "Le personnage n'existe pas.";
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, mess);
					return;
				}
				if (perso.get_compte() != null) {
					if(perso.get_compte().get_gmLvl() > _perso.get_compte().get_gmLvl())
					{
						SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, "Impossible su un GM supérieur à vous");
						return;
					}
				}
				if (perso.isOnline()) {
					perso.get_compte().getGameThread().kick();
					String mess = "Vous avez kick " + perso.get_name();
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, mess);
					SocketManager.GAME_SEND_MESSAGE_TO_ALL("Le joueur "+perso.get_name()+" est kické par "+_perso.get_name()+" pour la raison suivante: "+message, Config.CONFIG_MOTD_COLOR);
					
				} else {
					String mess = "Le personnage " + perso.get_name()
							+ " n'est pas connecte";
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, mess);
				}
			} else if (gmCommand.equalsIgnoreCase("SETALIGN")) {
				byte align = -1;
				try {
					align = Byte.parseByte(infos[1]);
				} catch (Exception e) {
				}
				;
				if (align < Constant.ALIGNEMENT_NEUTRE
						|| align > Constant.ALIGNEMENT_MERCENAIRE) {
					String str = "Valeur invalide";
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
					return;
				}
				Player target = _perso;
				if (infos.length > 2)// Si un nom de perso est spécifié
				{
					target = World.getPersoByName(infos[2]);
					if (target == null) {
						String str = "Le personnage n'a pas ete trouve";
						SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
						return;
					}
				}

				target.modifAlignement(align);

				String str = "L'alignement du joueur a ete modifie";
				SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
			} else if (gmCommand.equalsIgnoreCase("SETREPONSES")) {
				if (infos.length < 3) {
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out,
							"Il manque un/des arguments");
					return;
				}
				int id = 0;
				try {
					id = Integer.parseInt(infos[1]);
				} catch (Exception e) {
				}
				;
				String reps = infos[2];
				NPC_question Q = World.getNPCQuestion(id);
				String str = "";
				if (id == 0 || Q == null) {
					str = "QuestionID invalide";
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
					return;
				}
				Q.setReponses(reps);
				boolean a = SQLManager.UPDATE_NPCREPONSES(id, reps);
				str = "Liste des reponses pour la question " + id + ": "
						+ Q.getReponses();
				if (a)
					str += "(sauvegarde dans la BDD)";
				SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
				return;
			} else if (gmCommand.equalsIgnoreCase("SHOWREPONSES")) {
				int id = 0;
				try {
					id = Integer.parseInt(infos[1]);
				} catch (Exception e) {
				}
				;
				NPC_question Q = World.getNPCQuestion(id);
				String str = "";
				if (id == 0 || Q == null) {
					str = "QuestionID invalide";
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
					return;
				}
				str = "Liste des reponses pour la question " + id + ": "
						+ Q.getReponses();
				SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
				return;
			} else if (gmCommand.equalsIgnoreCase("ADDJOBXP")) {
				int job = -1;
				int xp = -1;
				try {
					job = Integer.parseInt(infos[1]);
					xp = Integer.parseInt(infos[2]);
				} catch (Exception e) {
				}
				;
				if (job == -1 || xp < 0) {
					String str = "Valeurs invalides";
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
					return;
				}
				Player target = _perso;
				if (infos.length > 3)// Si un nom de perso est spécifié
				{
					target = World.getPersoByName(infos[3]);
					if (target == null) {
						String str = "Le personnage n'a pas ete trouve";
						SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
						return;
					}
				}
				StatsMetier SM = target.getMetierByID(job);
				if (SM == null) {
					String str = "Le joueur ne connais pas le metier demande";
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
					return;
				}

				SM.addXp(target, xp);

				String str = "Le metier a ete experimenter";
				SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
			} else if (gmCommand.equalsIgnoreCase("LEARNJOB")) {
				int job = -1;
				try {
					job = Integer.parseInt(infos[1]);
				} catch (Exception e) {
				}
				;
				if (job == -1 || World.getMetier(job) == null) {
					String str = "Valeur invalide";
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
					return;
				}
				Player target = _perso;
				if (infos.length > 2)// Si un nom de perso est spécifié
				{
					target = World.getPersoByName(infos[2]);
					if (target == null) {
						String str = "Le personnage n'a pas ete trouve";
						SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
						return;
					}
				}

				target.learnJob(World.getMetier(job));
				
				String str = "Le metier a ete appris";
				SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
			} else if (gmCommand.equalsIgnoreCase("SIZE")) {
				int size = -1;
				try {
					size = Integer.parseInt(infos[1]);
				} catch (Exception e) {
				}
				;
				if (size == -1) {
					String str = "Taille invalide";
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
					return;
				}
				Player target = _perso;
				if (infos.length > 2)// Si un nom de perso est spécifié
				{
					target = World.getPersoByName(infos[2]);
					if (target == null) {
						String str = "Le personnage n'a pas ete trouve";
						SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
						return;
					}
				}
				target.set_size(size);
				SocketManager.GAME_SEND_ERASE_ON_MAP_TO_MAP(target.get_curCarte(),
						target.get_GUID());
				SocketManager.GAME_SEND_ADD_PLAYER_TO_MAP(target.get_curCarte(),
						target);
				String str = "La taille du joueur a ete modifiee";
				SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
			} else if (gmCommand.equalsIgnoreCase("MORPH")) {
				int morphID = -1;
				try {
					morphID = Integer.parseInt(infos[1]);
				} catch (Exception e) {
				}
				;
				if (morphID == -1) {
					String str = "MorphID invalide";
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
					return;
				}
				Player target = _perso;
				if (infos.length > 2)// Si un nom de perso est spécifié
				{
					target = World.getPersoByName(infos[2]);
					if (target == null) {
						String str = "Le personnage n'a pas ete trouve";
						SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
						return;
					}
				}
				target.set_gfxID(morphID);
				SocketManager.GAME_SEND_ERASE_ON_MAP_TO_MAP(target.get_curCarte(),
						target.get_GUID());
				SocketManager.GAME_SEND_ADD_PLAYER_TO_MAP(target.get_curCarte(),
						target);
				String str = "Le joueur a ete transforme";
				SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
			}
			else if (gmCommand.equalsIgnoreCase("MOVENPC")) {
				int id = 0;
				try {
					id = Integer.parseInt(infos[1]);
				} catch (Exception e) {
				}
				;
				NPC npc = _perso.get_curCarte().getNPC(id);
				if (id == 0 || npc == null) {
					String str = "Npc GUID invalide";
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
					return;
				}
				int exC = npc.get_cellID();
				// on l'efface de la map
				SocketManager.GAME_SEND_ERASE_ON_MAP_TO_MAP(_perso.get_curCarte(),
						id);
				// on change sa position/orientation
				npc.setCellID(_perso.get_curCell().getID());
				npc.setOrientation((byte) _perso.get_orientation());
				// on envoie la modif
				SocketManager.GAME_SEND_ADD_NPC_TO_MAP(_perso.get_curCarte(), npc);
				String str = "Le PNJ a ete deplace";
				if (_perso.get_orientation() == 0 || _perso.get_orientation() == 2
						|| _perso.get_orientation() == 4
						|| _perso.get_orientation() == 6)
					str += " mais est devenu invisible (orientation diagonale invalide).";
				if (SQLManager.DELETE_NPC_ON_MAP(_perso.get_curCarte().get_id(),
						exC)
						&& SQLManager.ADD_NPC_ON_MAP(
								_perso.get_curCarte().get_id(), npc.get_template()
										.get_id(), _perso.get_curCell().getID(),
								_perso.get_orientation()))
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
				else
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out,
							"Erreur au moment de sauvegarder la position");
			} else if (gmCommand.equalsIgnoreCase("BAN")) {
				String message = "";
				int nb_heures = -1;
				Player P = null;
				try
				{
					P = World.getPersoByName(infos[1]);
					nb_heures = Integer.parseInt(infos[2]);
					if (infos.length >= 4) message = msg.split(" ", 4)[3];
				}
				catch (Exception e) {}
				if(nb_heures < 0)
				{
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, "Commande ban : ban PSEUDO TEMPS_EN_HEURES RAISON");
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, "Un temps de 0 équivaut à un ban définitif.");
					return;
				}
				if (P == null)
				{
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out,"Le personnage n'existe pas.");
					return;
				}
				if (P.get_compte() == null) SQLManager.LOAD_ACCOUNT_BY_GUID(P.getAccID());
				if (P.get_compte() == null)
				{
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, "Le compte du personnage n'existe plus.");
					return;
				}
				if(P.get_compte().get_gmLvl() >= _perso.get_compte().get_gmLvl())
				{
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, "Impossible sur un GM supérieur ou égal à vous");
					return;
				}
				//On peut le bannir pour de bon
				if(nb_heures != 0)
				{
					SocketManager.GAME_SEND_MESSAGE_TO_ALL("Le joueur "+P.get_name()+" est banni <b>"+nb_heures+"H</b> par "+_perso.get_name()+" pour la raison suivante: "+message, Config.CONFIG_MOTD_COLOR);
					P.get_compte().ban(nb_heures*3600, false);
				}
				else
				{
					SocketManager.GAME_SEND_MESSAGE_TO_ALL("Le joueur "+P.get_name()+" est banni <b>définitivement</b> par "+_perso.get_name()+" pour la raison suivante: "+message, Config.CONFIG_MOTD_COLOR);
					P.get_compte().ban(-1, false);
				}
				if (P.get_compte().getGameThread() != null) P.get_compte().getGameThread().kick();
				SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out,"Vous avez banni " + P.get_name());
				return;
			} else if (gmCommand.equalsIgnoreCase("PDVPER")) {
				int count = 0;
				try {
					count = Integer.parseInt(infos[1]);
					if (count < 0)
						count = 0;
					if (count > 100)
						count = 100;
					Player perso = _perso;
					if (infos.length == 3)// Si le nom du perso est spécifié
					{
						String name = infos[2];
						perso = World.getPersoByName(name);
						if (perso == null)
							perso = _perso;
					}
					int newPDV = perso.get_PDVMAX() * count / 100;
					perso.set_PDV(newPDV);
					if (perso.isOnline())
						SocketManager.GAME_SEND_STATS_PACKET(perso);
					String mess = "Vous avez fixer le pourcentage de pdv de "
							+ perso.get_name() + " a " + count;
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, mess);
				} catch (Exception e) {
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out,
							"Valeur incorecte");
					return;
				}
				;
			} else if (gmCommand.equalsIgnoreCase("KAMAS")) {
				int count = 0;
				try {
					count = Integer.parseInt(infos[1]);
				} catch (Exception e) {
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out,
							"Valeur incorecte");
					return;
				}
				;
				if (count == 0)
					return;

				Player perso = _perso;
				if (infos.length == 3)// Si le nom du perso est spécifié
				{
					String name = infos[2];
					perso = World.getPersoByName(name);
					if (perso == null)
						perso = _perso;
				}
				long curKamas = perso.get_kamas();
				long newKamas = curKamas + count;
				if (newKamas < 0)
					newKamas = 0;
				if (newKamas > 1000000000)
					newKamas = 1000000000;
				perso.set_kamas(newKamas);
				if (perso.isOnline())
					SocketManager.GAME_SEND_STATS_PACKET(perso);
				String mess = "Vous avez ";
				mess += (count < 0 ? "retirer" : "ajouter") + " ";
				mess += Math.abs(count) + " kamas a " + perso.get_name();
				SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, mess);
			} else if (gmCommand.equalsIgnoreCase("SPAWN")) {
				String Mob = null;
				try {
					Mob = infos[1];
				} catch (Exception e) {
				}
				;
				if (Mob == null)
					return;
				_perso.get_curCarte().spawnGroupOnCommand(
						_perso.get_curCell().getID(), Mob);
			} else if (gmCommand.equalsIgnoreCase("RELOADENCLOS")) {
				System.out
						.println("Suppression des dragodindes de l'enclos sur la MapID .enclos.");
				SQLManager.RESET_MOUNTPARKS();
				SQLManager.LOAD_MOUNTPARKS();
				System.out
						.println("Suppression des dragodindes de l'enclos sur la MapID .enclos : OK !");
				SocketManager
						.GAME_SEND_Im_PACKET_TO_ALL("116;<b>(Information)</b> : L'enclos publique en <b>.enclos</b> vient d'être vidé.");
			} else if (gmCommand.equalsIgnoreCase("RELOADCOMMANDS")) {
				CommandManager.command.clear();
				CommandManager.commandList = "";
				CommandManager.vipCommandList = "";
				GmCommand.gmCommands.clear();
				SQLManager.LOAD_COMMANDS();
				SQLManager.LOAD_GMCOMMANDS();
			} else if (gmCommand.equalsIgnoreCase("EXIT")) {
				System.exit(0);
			} else if (gmCommand.equalsIgnoreCase("TITLE")) {
				Player target = null;
				int TitleID = 0;
				try {
					target = World.getPersoByName(infos[1]);
					TitleID = Integer.parseInt(infos[2]);
				} catch (Exception e) {
				}
				;

				if (target == null) {
					String str = "Le personnage n'a pas ete trouve";
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
					return;
				}

				target.set_title(TitleID);
				SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out,
						"Titre mis en place.");
				SQLManager.SAVE_PERSONNAGE(target, false);
				if (target.get_fight() == null)
					SocketManager.GAME_SEND_ALTER_GM_PACKET(target.get_curCarte(),
							target);
			}
			else if (gmCommand.equalsIgnoreCase("SPAWNSTARS")) {

			} else if (gmCommand.equalsIgnoreCase("SAVE") && !Config.isSaving) {
				Thread t = new Thread(Config.THREAD_SAVE, new SaveThread(), "SaveCommand");
				t.start();
				String mess = "Sauvegarde lancee!";
				SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, mess);
				return;
			} else if (gmCommand.equalsIgnoreCase("GETCOORD")) {
				int cell = _perso.get_curCell().getID();
				String mess = "["
						+ Pathfinding.getCellXCoord(_perso.get_curCarte(), cell)
						+ ","
						+ Pathfinding.getCellYCoord(_perso.get_curCarte(), cell)
						+ "]";
				SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, mess);
				return;
			} else if (gmCommand.equalsIgnoreCase("DELFIGHTPOS")) {
				int cell = -1;
				try {
					cell = Integer.parseInt(infos[2]);
				} catch (Exception e) {
				}
				;
				if (cell < 0 || _perso.get_curCarte().getCase(cell) == null) {
					cell = _perso.get_curCell().getID();
				}
				String places = _perso.get_curCarte().get_placesStr();
				String[] p = places.split("\\|");
				String newPlaces = "";
				String team0 = "", team1 = "";
				try {
					team0 = p[0];
				} catch (Exception e) {
				}
				;
				try {
					team1 = p[1];
				} catch (Exception e) {
				}
				;

				for (int a = 0; a <= team0.length() - 2; a += 2) {
					String ccc = p[0].substring(a, a + 2);
					if (cell == CryptManager.cellCode_To_ID(ccc))
						continue;
					newPlaces += ccc;
				}
				newPlaces += "|";
				for (int a = 0; a <= team1.length() - 2; a += 2) {
					String ccc = p[1].substring(a, a + 2);
					if (cell == CryptManager.cellCode_To_ID(ccc))
						continue;
					newPlaces += ccc;
				}
				_perso.get_curCarte().setPlaces(newPlaces);
				if (!SQLManager.SAVE_MAP_DATA(_perso.get_curCarte()))
					return;
				SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out,
						"Les places ont ete modifiees (" + newPlaces + ")");
				return;
			} else if (gmCommand.equalsIgnoreCase("UNBAN")) {
				Player P = World.getPersoByName(infos[1]);
				String message = "";
				if(infos.length >= 3) message = msg.split(" ", 3)[2];
				if (P == null) {
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out,
							"Personnage non trouve");
					return;
				}
				if (P.get_compte() == null)
					SQLManager.LOAD_ACCOUNT_BY_GUID(P.getAccID());
				if (P.get_compte() == null) {
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, "Erreur");
					return;
				}
				P.get_compte().unBan();
				SocketManager.GAME_SEND_MESSAGE_TO_ALL("Le joueur "+P.get_name()+" est débanni par "+_perso.get_name()+" pour la raison suivante: "+message, Config.CONFIG_MOTD_COLOR);
				SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out,"Vous avez debanni " + P.get_name());
				return;
			} else if (gmCommand.equalsIgnoreCase("ADDFIGHTPOS")) {
				int team = -1;
				int cell = -1;
				try {
					team = Integer.parseInt(infos[1]);
					cell = Integer.parseInt(infos[2]);
				} catch (Exception e) {
				}
				;
				if (team < 0 || team > 1) {
					String str = "Team ou cellID incorects";
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
					return;
				}
				if (cell < 0 || _perso.get_curCarte().getCase(cell) == null
						|| !_perso.get_curCarte().getCase(cell).isWalkable(true)) {
					cell = _perso.get_curCell().getID();
				}
				String places = _perso.get_curCarte().get_placesStr();
				String[] p = places.split("\\|");
				boolean already = false;
				String team0 = "", team1 = "";
				try {
					team0 = p[0];
				} catch (Exception e) {
				}
				;
				try {
					team1 = p[1];
				} catch (Exception e) {
				}
				;

				// Si case déjà utilisée
				Main.printDebug("0 => " + team0 + "\n1 =>" + team1 + "\nCell: "
						+ CryptManager.cellID_To_Code(cell));
				for (int a = 0; a <= team0.length() - 2; a += 2)
					if (cell == CryptManager.cellCode_To_ID(team0.substring(a,
							a + 2)))
						already = true;
				for (int a = 0; a <= team1.length() - 2; a += 2)
					if (cell == CryptManager.cellCode_To_ID(team1.substring(a,
							a + 2)))
						already = true;
				if (already) {
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out,
							"La case est deja dans la liste");
					return;
				}
				if (team == 0)
					team0 += CryptManager.cellID_To_Code(cell);
				else if (team == 1)
					team1 += CryptManager.cellID_To_Code(cell);

				String newPlaces = team0 + "|" + team1;

				_perso.get_curCarte().setPlaces(newPlaces);
				if (!SQLManager.SAVE_MAP_DATA(_perso.get_curCarte()))
					return;
				SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out,
						"Les places ont ete modifiees (" + newPlaces + ")");
				return;
			} else if (gmCommand.equalsIgnoreCase("SETMAXGROUP")) {
				infos = msg.split(" ", 4);
				byte id = -1;
				try {
					id = Byte.parseByte(infos[1]);
				} catch (Exception e) {
				}
				;
				if (id == -1) {
					String str = "Valeur invalide";
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
					return;
				}
				String mess = "Le nombre de groupe a ete fixe";
				_perso.get_curCarte().setMaxGroup(id);
				boolean ok = SQLManager.SAVE_MAP_DATA(_perso.get_curCarte());
				if (ok)
					mess += " et a ete sauvegarder a la BDD";
				SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, mess);
			} else if (gmCommand.equalsIgnoreCase("ADDREPONSEACTION")) {
				infos = msg.split(" ", 4);
				int id = -30;
				int repID = 0;
				String args = infos[3];
				try {
					repID = Integer.parseInt(infos[1]);
					id = Integer.parseInt(infos[2]);
				} catch (Exception e) {
				}
				;
				NPC_reponse rep = World.getNPCreponse(repID);
				if (id == -30 || rep == null) {
					String str = "Au moins une des valeur est invalide";
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
					return;
				}
				String mess = "L'action a ete ajoute";

				rep.addAction(new Action(id, args, ""));
				boolean ok = SQLManager.ADD_REPONSEACTION(repID, id, args);
				if (ok)
					mess += " et ajoute a la BDD";
				SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, mess);
			} else if (gmCommand.equalsIgnoreCase("SETINITQUESTION")) {
				infos = msg.split(" ", 4);
				int id = -30;
				int q = 0;
				try {
					q = Integer.parseInt(infos[2]);
					id = Integer.parseInt(infos[1]);
				} catch (Exception e) {
				}
				;
				if (id == -30) {
					String str = "NpcID invalide";
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
					return;
				}
				String mess = "L'action a ete ajoute";
				NpcTemplates npc = World.getNPCTemplate(id);

				npc.setInitQuestion(q);
				boolean ok = SQLManager.UPDATE_INITQUESTION(id, q);
				if (ok)
					mess += " et ajoute a la BDD";
				SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, mess);
			} else if (gmCommand.equalsIgnoreCase("ADDENDFIGHTACTION")) {
				infos = msg.split(" ", 4);
				int id = -30;
				int type = 0;
				String args = infos[3];
				String cond = infos[4];
				try {
					type = Integer.parseInt(infos[1]);
					id = Integer.parseInt(infos[2]);

				} catch (Exception e) {
				}
				;
				if (id == -30) {
					String str = "Au moins une des valeur est invalide";
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
					return;
				}
				String mess = "L'action a ete ajoute";
				_perso.get_curCarte().addEndFightAction(type,
						new Action(id, args, cond));
				boolean ok = SQLManager.ADD_ENDFIGHTACTION(_perso.get_curCarte()
						.get_id(), type, id, args, cond);
				if (ok)
					mess += " et ajoute a la BDD";
				SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, mess);
				return;
			} else if (gmCommand.equalsIgnoreCase("SPAWNFIX")) {
				String groupData = infos[1];

				_perso.get_curCarte().addStaticGroup(_perso.get_curCell().getID(),
						groupData);
				String str = "Le grouppe a ete fixe";
				// Sauvegarde DB de la modif
				if (SQLManager.SAVE_NEW_FIXGROUP(_perso.get_curCarte().get_id(),
						_perso.get_curCell().getID(), groupData))
					str += " et a ete sauvegarde dans la BDD";
				SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
				return;
			} else if (gmCommand.equalsIgnoreCase("ADDNPC")) {
				int id = 0;
				try {
					id = Integer.parseInt(infos[1]);
				} catch (Exception e) {
				}
				;
				if (id == 0 || World.getNPCTemplate(id) == null) {
					String str = "NpcID invalide";
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
					return;
				}
				NPC npc = _perso.get_curCarte().addNpc(id,
						_perso.get_curCell().getID(), _perso.get_orientation());
				SocketManager.GAME_SEND_ADD_NPC_TO_MAP(_perso.get_curCarte(), npc);
				String str = "Le PNJ a ete ajoute";
				if (_perso.get_orientation() == 0 || _perso.get_orientation() == 2
						|| _perso.get_orientation() == 4
						|| _perso.get_orientation() == 6)
					str += " mais est invisible (orientation diagonale invalide).";

				if (SQLManager.ADD_NPC_ON_MAP(_perso.get_curCarte().get_id(), id,
						_perso.get_curCell().getID(), _perso.get_orientation()))
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
				else
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out,
							"Erreur au moment de sauvegarder la position");
			} else if (gmCommand.equalsIgnoreCase("DELNPC")) {
				int id = 0;
				try {
					id = Integer.parseInt(infos[1]);
				} catch (Exception e) {
				}
				;
				NPC npc = _perso.get_curCarte().getNPC(id);
				if (id == 0 || npc == null) {
					String str = "Npc GUID invalide";
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
					return;
				}
				int exC = npc.get_cellID();
				// on l'efface de la map
				SocketManager.GAME_SEND_ERASE_ON_MAP_TO_MAP(_perso.get_curCarte(),
						id);
				_perso.get_curCarte().removeNpcOrMobGroup(id);

				String str = "Le PNJ a ete supprime";
				if (SQLManager.DELETE_NPC_ON_MAP(_perso.get_curCarte().get_id(),
						exC))
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
				else
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out,
							"Erreur au moment de sauvegarder la position");

			} else if (gmCommand.equalsIgnoreCase("VIEWSTUFF"))
			{
				Player P = null;
				try {
					P = World.getPersoByName(infos[1]);
				} catch (Exception e) {
				};
				if (P == null || !P.isOnline()) {
					String str = "Le personnage n'a pas ete trouve.";
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
					return;
				}
				//Récupération du stuff
				int nb_ob = 0;
				StringBuilder mess = new StringBuilder();
				StringBuilder mess_items = new StringBuilder();
				Objects obj = P.getObjetByPos(Constant.ITEM_POS_COIFFE);
				if(obj != null)
				{
					mess.append("°0, ");
					mess_items.append(obj.getTemplate().getID()).append("!").append(obj.parseStatsString());
					nb_ob++;
				}
				else mess.append("Pas de coiffe, ");
				obj = P.getObjetByPos(Constant.ITEM_POS_CAPE);
				if(obj != null)
				{
					mess.append("°").append(nb_ob).append(", ");
					if(nb_ob != 0) mess_items.append("!");
					mess_items.append(obj.getTemplate().getID()).append("!").append(obj.parseStatsString());
					nb_ob++;
				}
				else mess.append("Pas de cape, ");
				obj = P.getObjetByPos(Constant.ITEM_POS_FAMILIER);
				if(obj != null)
				{
					mess.append("°").append(nb_ob).append(", ");
					if(nb_ob != 0) mess_items.append("!");
					mess_items.append(obj.getTemplate().getID()).append("!").append(obj.parseStatsString());
					nb_ob++;
				}
				else mess.append("Pas de familier, ");
				obj = P.getObjetByPos(Constant.ITEM_POS_AMULETTE);
				if(obj != null)
				{
					mess.append("°").append(nb_ob).append(", ");
					if(nb_ob != 0) mess_items.append("!");
					mess_items.append(obj.getTemplate().getID()).append("!").append(obj.parseStatsString());
					nb_ob++;
				}
				else mess.append("Pas d'amulette, ");
				obj = P.getObjetByPos(Constant.ITEM_POS_CEINTURE);
				if(obj != null)
				{
					mess.append("°").append(nb_ob).append(", ");
					if(nb_ob != 0) mess_items.append("!");
					mess_items.append(obj.getTemplate().getID()).append("!").append(obj.parseStatsString());
					nb_ob++;
				}
				else mess.append("Pas de ceinture, ");
				obj = P.getObjetByPos(Constant.ITEM_POS_BOTTES);
				if(obj != null)
				{
					mess.append("°").append(nb_ob).append(", ");
					if(nb_ob != 0) mess_items.append("!");
					mess_items.append(obj.getTemplate().getID()).append("!").append(obj.parseStatsString());
					nb_ob++;
				}
				else mess.append("Pas de bottes.");
				SocketManager.GAME_SEND_cMK_PACKET(_perso, "F", P.get_GUID(), P.get_name(), mess.append("|").append(mess_items).toString());
				//SUITE DES ITEMS
				nb_ob = 0;
				mess = new StringBuilder();
				mess_items = new StringBuilder();
				obj = P.getObjetByPos(Constant.ITEM_POS_ANNEAU1);
				if(obj != null)
				{
					mess.append("°0, ");
					mess_items.append(obj.getTemplate().getID()).append("!").append(obj.parseStatsString());
					nb_ob++;
				}
				else mess.append("Pas d'anneau 1, ");
				obj = P.getObjetByPos(Constant.ITEM_POS_ANNEAU2);
				if(obj != null)
				{
					mess.append("°").append(nb_ob).append(", ");
					if(nb_ob != 0) mess_items.append("!");
					mess_items.append(obj.getTemplate().getID()).append("!").append(obj.parseStatsString());
					nb_ob++;
				}
				else mess.append("Pas d'anneau 2, ");
				obj = P.getObjetByPos(Constant.ITEM_POS_ARME);
				if(obj != null)
				{
					mess.append("°").append(nb_ob).append(", ");
					if(nb_ob != 0) mess_items.append("!");
					mess_items.append(obj.getTemplate().getID()).append("!").append(obj.parseStatsString());
					nb_ob++;
				}
				else mess.append("Pas d'arme, ");
				obj = P.getObjetByPos(Constant.ITEM_POS_DOFUS1);
				if(obj != null)
				{
					mess.append("°").append(nb_ob).append(", ");
					if(nb_ob != 0) mess_items.append("!");
					mess_items.append(obj.getTemplate().getID()).append("!").append(obj.parseStatsString());
					nb_ob++;
				}
				else mess.append("Pas de dofus 1, ");
				obj = P.getObjetByPos(Constant.ITEM_POS_DOFUS2);
				if(obj != null)
				{
					mess.append("°").append(nb_ob).append(", ");
					if(nb_ob != 0) mess_items.append("!");
					mess_items.append(obj.getTemplate().getID()).append("!").append(obj.parseStatsString());
					nb_ob++;
				}
				else mess.append("Pas de dofus 2, ");
				obj = P.getObjetByPos(Constant.ITEM_POS_DOFUS3);
				if(obj != null)
				{
					mess.append("°").append(nb_ob).append(", ");
					if(nb_ob != 0) mess_items.append("!");
					mess_items.append(obj.getTemplate().getID()).append("!").append(obj.parseStatsString());
					nb_ob++;
				}
				else mess.append("Pas de dofus 3.");
				SocketManager.GAME_SEND_cMK_PACKET(_perso, "F", P.get_GUID(), P.get_name(), mess.append("|").append(mess_items).toString());
				//SUITE ET FIN ITEMS
				nb_ob = 0;
				mess = new StringBuilder();
				mess_items = new StringBuilder();
				obj = P.getObjetByPos(Constant.ITEM_POS_BOUCLIER);
				if(obj != null)
				{
					mess.append("°0, ");
					mess_items.append(obj.getTemplate().getID()).append("!").append(obj.parseStatsString());
					nb_ob++;
				}
				else mess.append("Pas de bouclier, ");
				obj = P.getObjetByPos(Constant.ITEM_POS_DOFUS4);
				if(obj != null)
				{
					mess.append("°").append(nb_ob).append(", ");
					if(nb_ob != 0) mess_items.append("!");
					mess_items.append(obj.getTemplate().getID()).append("!").append(obj.parseStatsString());
					nb_ob++;
				}
				else mess.append("Pas de dofus 4, ");
				obj = P.getObjetByPos(Constant.ITEM_POS_DOFUS5);
				if(obj != null)
				{
					mess.append("°").append(nb_ob).append(", ");
					if(nb_ob != 0) mess_items.append("!");
					mess_items.append(obj.getTemplate().getID()).append("!").append(obj.parseStatsString());
					nb_ob++;
				}
				else mess.append("Pas de dofus 5, ");
				obj = P.getObjetByPos(Constant.ITEM_POS_DOFUS6);
				if(obj != null)
				{
					mess.append("°").append(nb_ob).append(", ");
					if(nb_ob != 0) mess_items.append("!");
					mess_items.append(obj.getTemplate().getID()).append("!").append(obj.parseStatsString());
					nb_ob++;
				}
				else mess.append("Pas de dofus 6.");
				SocketManager.GAME_SEND_cMK_PACKET(_perso, "F", P.get_GUID(), P.get_name(), mess.append("|").append(mess_items).toString());
				return;
			} else if (gmCommand.equalsIgnoreCase("BANIP")) {
				String message = "";
				int nb_heures = -1;
				Player P = null;
				try
				{
					P = World.getPersoByName(infos[1]);
					nb_heures = Integer.parseInt(infos[2]);
					if (infos.length >= 4) message = msg.split(" ", 4)[3];
				}
				catch (Exception e) {}
				if(nb_heures < 0)
				{
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, "Commande banip : banip PSEUDO TEMPS_EN_HEURES RAISON");
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, "Un temps de 0 équivaut à un ban définitif.");
					return;
				}
				if (P == null)
				{
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out,"Le personnage n'existe pas.");
					return;
				}
				if (P.get_compte() == null) SQLManager.LOAD_ACCOUNT_BY_GUID(P.getAccID());
				if (P.get_compte() == null)
				{
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, "Le compte du personnage n'existe plus.");
					return;
				}
				if(P.get_compte().get_gmLvl() >= _perso.get_compte().get_gmLvl())
				{
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, "Impossible sur un GM supérieur ou égal à vous");
					return;
				}
				//On peut le bannir pour de bon
				if(nb_heures != 0)
				{
					SocketManager.GAME_SEND_MESSAGE_TO_ALL("Le joueur "+P.get_name()+" est banni IP <b>"+nb_heures+"H</b> par "+_perso.get_name()+" pour la raison suivante: "+message, Config.CONFIG_MOTD_COLOR);
					World.Banip(P.get_compte(), nb_heures);
				}
				else
				{
					SocketManager.GAME_SEND_MESSAGE_TO_ALL("Le joueur "+P.get_name()+" est banni IP <b>définitivement</b> par "+_perso.get_name()+" pour la raison suivante: "+message, Config.CONFIG_MOTD_COLOR);
					
					World.Banip(P.get_compte(), 0);
				}
				if (P.get_compte().getGameThread() != null) P.get_compte().getGameThread().kick();
				SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out,"Vous avez banni l'ip de " + P.get_name());
				return;
			} else if (gmCommand.equalsIgnoreCase("UNBANIP")) {
				Player P = World.getPersoByName(infos[1]);
				String message = "";
				if(infos.length >= 3) message = msg.split(" ", 3)[2];
				if (P == null) {
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out,
							"Personnage non trouve");
					return;
				}
				if (P.get_compte() == null)
					SQLManager.LOAD_ACCOUNT_BY_GUID(P.getAccID());
				if (P.get_compte() == null) {
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, "Erreur");
					return;
				}
				World.unBanip(P.get_compte());
				SocketManager.GAME_SEND_MESSAGE_TO_ALL("Le joueur "+P.get_name()+" est débanni IP par "+_perso.get_name()+" pour la raison suivante: "+message, Config.CONFIG_MOTD_COLOR);
				SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out,"Vous avez debanni l'ip de " + P.get_name());
				
				return;
			} else if (gmCommand.equalsIgnoreCase("DELTRIGGER")) {
				int cellID = -1;
				try {
					cellID = Integer.parseInt(infos[1]);
				} catch (Exception e) {
				}
				;
				if (cellID == -1 || _perso.get_curCarte().getCase(cellID) == null) {
					String str = "CellID invalide";
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
					return;
				}

				_perso.get_curCarte().getCase(cellID).clearOnCellAction();
				boolean success = SQLManager.REMOVE_TRIGGER(_perso.get_curCarte()
						.get_id(), cellID);
				String str = "";
				if (success)
					str = "Le trigger a ete retire";
				else
					str = "Le trigger n'a pas ete retire";
				SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
			} else if (gmCommand.equalsIgnoreCase("ADDTRIGGER")) {
				int actionID = -1;
				String args = "", cond = "";
				try {
					actionID = Integer.parseInt(infos[1]);
					args = infos[2];
					cond = infos[3];
				} catch (Exception e) {
				}
				;
				if (args.equals("") || actionID <= -3) {
					String str = "Valeur invalide";
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
					return;
				}

				_perso.get_curCell().addOnCellStopAction(actionID, args, cond);
				boolean success = SQLManager.SAVE_TRIGGER(_perso.get_curCarte()
						.get_id(), _perso.get_curCell().getID(), actionID, 1, args,
						cond);
				String str = "";
				if (success)
					str = "Le trigger a ete ajoute";
				else
					str = "Le trigger n'a pas ete ajoute";
				SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
			} else if (gmCommand.equalsIgnoreCase("DELNPCITEM")) {
				if (_compte.get_gmLvl() < 3)
					return;
				int npcGUID = 0;
				int itmID = -1;
				try {
					npcGUID = Integer.parseInt(infos[1]);
					itmID = Integer.parseInt(infos[2]);
				} catch (Exception e) {
				}
				;
				NpcTemplates npc = _perso.get_curCarte().getNPC(npcGUID).get_template();
				if (npcGUID == 0 || itmID == -1 || npc == null) {
					String str = "NpcGUID ou itmID invalide";
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
					return;
				}

				String str = "";
				if (npc.delItemVendor(itmID))
					str = "L'objet a ete retire";
				else
					str = "L'objet n'a pas ete retire";
				SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
			} else if (gmCommand.equalsIgnoreCase("ADDNPCITEM")) {
				if (_compte.get_gmLvl() < 3)
					return;
				int npcGUID = 0;
				int itmID = -1;
				try {
					npcGUID = Integer.parseInt(infos[1]);
					itmID = Integer.parseInt(infos[2]);
				} catch (Exception e) {
				}
				;
				NpcTemplates npc = _perso.get_curCarte().getNPC(npcGUID).get_template();
				ObjTemplate item = World.getObjTemplate(itmID);
				if (npcGUID == 0 || itmID == -1 || npc == null || item == null) {
					String str = "NpcGUID ou itmID invalide";
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
					return;
				}

				String str = "";
				if (npc.addItemVendor(item))
					str = "L'objet a ete rajoute";
				else
					str = "L'objet n'a pas ete rajoute";
				SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
			} else if (gmCommand.equalsIgnoreCase("ADDMOUNTPARK")) {
				int size = -1;
				int owner = -2;
				int price = -1;
				try {
					size = Integer.parseInt(infos[1]);
					owner = Integer.parseInt(infos[2]);
					price = Integer.parseInt(infos[3]);
					if (price > 20000000)
						price = 20000000;
					if (price < 0)
						price = 0;
				} catch (Exception e) {
				}
				;
				if (size == -1 || owner == -2 || price == -1
						|| _perso.get_curCarte().getMountPark() != null) {
					String str = "Infos invalides ou map deja config.";
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
					return;
				}
				MountPark MP = new MountPark(owner, _perso.get_curCarte(), _perso
						.get_curCell().getID(), size, "", -1, price);
				_perso.get_curCarte().setMountPark(MP);
				SQLManager.SAVE_MOUNTPARK(MP);
				String str = "L'enclos a ete config. avec succes";
				SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
			} else if (gmCommand.equalsIgnoreCase("SHUTDOWN")) {
				int time = 30, OffOn = 0;
				try {
					OffOn = Integer.parseInt(infos[1]);
					time = Integer.parseInt(infos[2]);
				} catch (Exception e) {
				}
				;

				if (OffOn == 1 && _TimerStart)// demande de démarer le reboot
				{
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out,
							"Un shutdown est deja programmer.");
				} else if (OffOn == 1 && !_TimerStart) {
					_timer = createTimer(time);
					_timer.start();
					_TimerStart = true;
					String timeMSG = "minutes";
					if (time <= 1) {
						timeMSG = "minute";
					}
					SocketManager.GAME_SEND_Im_PACKET_TO_ALL("115;" + time + " "
							+ timeMSG);
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out,
							"Shutdown lance.");
				} else if (OffOn == 0 && _TimerStart) {
					_timer.stop();
					_TimerStart = false;
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out,
							"Shutdown arrete.");
				} else if (OffOn == 0 && !_TimerStart) {
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out,
							"Aucun shutdown n'est lance.");
				}
			} else if (gmCommand.equalsIgnoreCase("SETADMIN")) {
					int gmLvls = -100;
					try {
						gmLvls = Integer.parseInt(infos[1]);
					} catch (Exception e) {
					}
					;
					if (gmLvls == -100) {
						String str = "Valeur incorrecte";
						SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
						return;
					}
					Player target = _perso;
					if (infos.length > 2)// Si un nom de perso est spécifié
					{
						target = World.getPersoByName(infos[2]);
						if (target == null) {
							String str = "Le personnage n'a pas ete trouve";
							SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
							return;
						}
					}
					target.get_compte().setGmLvl(gmLvls);
					SQLManager.UPDATE_ACCOUNT_DATA(target.get_compte());
					String str = "Le niveau GM du joueur a ete modifie";
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
				} else if (gmCommand.equalsIgnoreCase("DOACTION")) {
					// DOACTION NAME TYPE ARGS COND
					if (infos.length < 4) {
						String mess = "Nombre d'argument de la commande incorect !";
						SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, mess);
						return;
					}
					int type = -100;
					String args = "", cond = "";
					Player perso = _perso;
					try {
						perso = World.getPersoByName(infos[1]);
						if (perso == null)
							perso = _perso;
						type = Integer.parseInt(infos[2]);
						args = infos[3];
						if (infos.length > 4)
							cond = infos[4];
					} catch (Exception e) {
						String mess = "Arguments de la commande incorect !";
						SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, mess);
						return;
					}
					(new Action(type, args, cond)).apply(perso, null, -1, -1);
					String mess = "Action effectuee !";
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, mess);
				} else

				if (gmCommand.equalsIgnoreCase("LEVEL")) {
					int count = 0;
					try {
						count = Integer.parseInt(infos[1]);
						if (count < 1)
							count = 1;
						if (count > World.getExpLevelSize())
							count = World.getExpLevelSize();
						Player perso = _perso;
						if (infos.length == 3)// Si le nom du perso est spécifié
						{
							String name = infos[2];
							perso = World.getPersoByName(name);
							if (perso == null)
								perso = _perso;
						}
						if (perso.get_lvl() < count) {
							while (perso.get_lvl() < count) {
								perso.levelUp(false, true);
							}
							if (perso.isOnline()) {
								SocketManager.GAME_SEND_SPELL_LIST(perso);
								SocketManager.GAME_SEND_NEW_LVL_PACKET(perso
										.get_compte().getGameThread().get_out(),
										perso.get_lvl());
								SocketManager.GAME_SEND_STATS_PACKET(perso);
							}
						}
						String mess = "Vous avez fixer le niveau de "
								+ perso.get_name() + " a " + count;
						SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, mess);
					} catch (Exception e) {
						SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out,
								"Valeur incorecte");
						return;
					}
					;
				} else if (gmCommand.equalsIgnoreCase("CAPITAL")) {
					int pts = -1;
					try {
						pts = Integer.parseInt(infos[1]);
					} catch (Exception e) {
					}
					;
					if (pts == -1) {
						String str = "Valeur invalide";
						SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
						return;
					}
					Player target = _perso;
					if (infos.length > 2)// Si un nom de perso est spécifié
					{
						target = World.getPersoByName(infos[2]);
						if (target == null) {
							String str = "Le personnage n'a pas ete trouve";
							SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
							return;
						}
					}
					target.addCapital(pts);
					SocketManager.GAME_SEND_STATS_PACKET(target);
					String str = "Le capital a ete modifiee";
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
				} else 
				if (gmCommand.equalsIgnoreCase("ITEMSET")) {
					int tID = 0;
					String nom = null;
					try {
						if (infos.length > 3)
							nom = infos[3];
						else if (infos.length > 1)
							tID = Integer.parseInt(infos[1]);

					} catch (Exception e) {
					}
					;
					ItemSet IS = World.getItemSet(tID);
					if (tID == 0 || IS == null) {
						String mess = "La panoplie " + tID + " n'existe pas ";
						SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, mess);
						return;
					}
					boolean useMax = false;
					if (infos.length > 2)
						useMax = infos[2].equals("MAX");// Si un jet est spécifié

					Player perso = _perso;
					if (nom != null)
						try {
							perso = World.getPersoByName(nom);
						} catch (Exception e) {
						}
					for (ObjTemplate t : IS.getItemTemplates()) {
						Objects obj = t.createNewItem(1, useMax, -1);
						if (perso != null) {
							if (perso.addObjet(obj, true))// Si le joueur n'avait pas
															// d'item similaire
								World.addObjet(obj, true);
						} else if (_perso.addObjet(obj, true))// Si le joueur n'avait
																// pas d'item similaire
							World.addObjet(obj, true);
					}
					String str = "Creation de la panoplie " + tID + " reussie";
					if (useMax)
						str += " avec des stats maximums";
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
				} else

				if (gmCommand.equalsIgnoreCase("ITEM")
						|| gmCommand.equalsIgnoreCase("!getitem")) {
					boolean isOffiCmd = gmCommand.equalsIgnoreCase("!getitem");
					if (_compte.get_gmLvl() < 2) {
						SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out,
								"Vous n'avez pas le niveau MJ requis");
						return;
					}
					int tID = 0;
					try {
						tID = Integer.parseInt(infos[1]);
					} catch (Exception e) {
					}
					;
					if (tID == 0) {
						String mess = "Le template " + tID + " n'existe pas ";
						SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, mess);
						return;
					}
					int qua = 1;
					if (infos.length >= 3)// Si une quantité est spécifiée
					{
						try {
							qua = Integer.parseInt(infos[2]);
						} catch (Exception e) {
						}
						;
					}
					boolean useMax = false;
					if (infos.length == 4 && !isOffiCmd)// Si un jet est spécifié
					{
						if (infos[3].equalsIgnoreCase("MAX"))
							useMax = true;
					}
					ObjTemplate t = World.getObjTemplate(tID);
					if (t == null) {
						String mess = "Le template " + tID + " n'existe pas ";
						SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, mess);
						return;
					}
					if (qua < 1)
						qua = 1;
					Objects obj = t.createNewItem(qua, useMax, -1);
					if (_perso.addObjet(obj, true))// Si le joueur n'avait pas d'item
													// similaire
						World.addObjet(obj, true);
					String str = "Creation de l'item " + tID + " reussie";
					if (useMax)
						str += " avec des stats maximums";
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
					SocketManager.GAME_SEND_Ow_PACKET(_perso);
				} else if (gmCommand.equalsIgnoreCase("LISTTHREADS")) {
					Main.listThreads(false);
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out,
							"Les threads ont été listés");
					return;
				} else if (gmCommand.equalsIgnoreCase("DELETETHREADS")) {
					Main.listThreads(true);
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out,
							"Les threads ont été listés");
					return;
				} else if (gmCommand.equalsIgnoreCase("MORPHITEM")) {
					int statsID = 0;
					int morphID = 0;
					try {
						statsID = Integer.parseInt(infos[1]);
						morphID = Integer.parseInt(infos[2]);
					} catch (Exception e) {
					}
					;
					if (statsID == 0 || morphID == 0) {
						SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out,
								"MORPHITEM id_stats id_morph quantite jet");
						return;
					}
					int qua = 1;
					if (infos.length >= 4)// Si une quantité est spécifiée
					{
						try {
							qua = Integer.parseInt(infos[3]);
						} catch (Exception e) {
						}
						;
					}
					boolean useMax = false;
					boolean usePM = false;
					boolean usePA = false;
					int i;
					if (infos.length >= 5)// Si un jet est spécifié
					{
						for (i = 4; i < infos.length; i++) {
							if (infos[i].equalsIgnoreCase("MAX"))
								useMax = true;
							if (infos[i].equalsIgnoreCase("PA"))
								usePA = true;
							if (infos[i].equalsIgnoreCase("PM"))
								usePM = true;
						}
					}
					ObjTemplate tstats = World.getObjTemplate(statsID);
					if (tstats == null) {
						String mess = "Le template stats " + statsID + " n'existe pas ";
						SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, mess);
						return;
					}
					ObjTemplate tmorph = World.getObjTemplate(morphID);
					if (tmorph == null) {
						String mess = "Le template stats " + morphID + " n'existe pas ";
						SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, mess);
						return;
					}
					if (tmorph.getType() != tstats.getType()) {
						String mess = "Les deux items doivent être de même type.";
						SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, mess);
						return;
					}

					if (qua < 1)
						qua = 1;
					// tmorph.getStrTemplate()
					int val = -1;
					if (usePA && usePM)
						val = 3;
					else if (usePA)
						val = 1;
					else if (usePM)
						val = 2;

					Objects obj = new Objects(World.getNewItemGuid(), tmorph.getID(), qua,
							Constant.ITEM_POS_NO_EQUIPED,
							tstats.generateNewStatsFromTemplate(
									tstats.getStrTemplate(), useMax, val),
							tstats.getEffectTemplate(tstats.getStrTemplate()),
							tstats.getBoostSpellStats(tstats.getStrTemplate()));
					// tmorph.createNewItem(qua,useMax,-1);
					if (_perso.addObjet(obj, true))// Si le joueur n'avait pas d'item
													// similaire

						World.addObjet(obj, true);
					String str = "Creation de l'item " + statsID + " => " + morphID
							+ " reussie";
					if (useMax)
						str += " avec des stats maximums";
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
					SocketManager.GAME_SEND_Ow_PACKET(_perso);
				} else if (gmCommand.equalsIgnoreCase("CADEAU")) {
					int regalo = 0;
					try {
						regalo = Integer.parseInt(infos[1]);
					} catch (Exception e) {
					}
					Player objetivo = _perso;
					if (infos.length > 2) {
						objetivo = World.getPersoByName(infos[2]);
						if (objetivo == null) {
							String str = "Le personnage n'est pas reconnu.";
							SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
							return;
						}
					}
					objetivo.get_compte().setCadeau(regalo);
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, "Don de "
							+ regalo + " à " + objetivo.get_name());
				} else if (gmCommand.equalsIgnoreCase("ALLCADEAU")) {
					int regalo = 0;
					try {
						regalo = Integer.parseInt(infos[1]);
					} catch (Exception e) {
					}
					for (Player pj : World.getOnlinePersos()) {
						pj.get_compte().setCadeau(regalo);
					}
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, "Don de "
							+ regalo + " à tous les joueurs en ligne.");
				} else

				if (gmCommand.equalsIgnoreCase("NEWITEM")) {
					int itemID = Integer.parseInt(infos[1]);
					int qua = Integer.parseInt(infos[2]);
					boolean max = Integer.parseInt(infos[3]) == 1;
					String donnate = infos[4];
					if (qua < 1)
						qua = 1;
					if (!donnate.equalsIgnoreCase("PA")
							&& !donnate.equalsIgnoreCase("PM")) {
						SocketManager
								.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out,
										"Vous devez choisir soit de d'attribuer un PA ou un PM");
						return;
					}
					ObjTemplate OT = World.getObjTemplate(itemID);
					if (OT == null) {
						SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out,
								"L'item indiqué n'a aucun template de définie");
						return;
					}
					int value = 1;
					if (donnate.equalsIgnoreCase("PA"))
						value = 1;
					else if (donnate.equalsIgnoreCase("PM"))
						value = 2;
					Objects obj = OT.createNewItem(qua, max, value);
					if (_perso.addObjet(obj, true))
						World.addObjet(obj, true);
					if (obj != null && _perso.isOnline()) {
						SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out,
								"Vous venez de créer l'item "
										+ obj.getTemplate().getName() + " avec 1 "
										+ donnate);
					}
					SocketManager.GAME_SEND_Ow_PACKET(_perso);
				} else

				if (gmCommand.equalsIgnoreCase("LEARNSPELL")) {
					int spell = -1;
					try {
						spell = Integer.parseInt(infos[1]);
					} catch (Exception e) {
					}
					;
					if (spell == -1) {
						String str = "Valeur invalide";
						SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
						return;
					}
					Player target = _perso;
					if (infos.length > 2)// Si un nom de perso est spécifié
					{
						target = World.getPersoByName(infos[2]);
						if (target == null) {
							String str = "Le personnage n'a pas ete trouve";
							SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
							return;
						}
					}

					target.learnSpell(spell, 1, true, true);

					String str = "Le sort a ete appris";
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
				} else

				if (gmCommand.equalsIgnoreCase("SPELLPOINT")) {
					int pts = -1;
					try {
						pts = Integer.parseInt(infos[1]);
					} catch (Exception e) {
					}
					;
					if (pts == -1) {
						String str = "Valeur invalide";
						SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
						return;
					}
					Player target = _perso;
					if (infos.length > 2)// Si un nom de perso est spécifié
					{
						target = World.getPersoByName(infos[2]);
						if (target == null) {
							String str = "Le personnage n'a pas ete trouve";
							SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
							return;
						}
					}
					target.addSpellPoint(pts);
					SocketManager.GAME_SEND_STATS_PACKET(target);
					String str = "Le nombre de point de sort a ete modifiee";
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
				}
				else if (gmCommand.equalsIgnoreCase("ARENA")) {
					
					try{
						ResultSet RS = SQLManager.executeQuery("SELECT * FROM arena ORDER BY quote DESC LIMIT 0, 10", Config.DB_NAME);
						int rank = 0;
						while(RS.next()){
							rank++;
							if (rank < 5) {
								for (Player cc: Team.getPlayers(Team.getTeamByID(RS.getInt("id"))))
								{
									if (rank == 1) {
										int newPackPoints = Util.loadPointsPackByAccount(cc.get_compte()) + 500;
										Util.updatePointsPackByAccount(cc.get_compte(), newPackPoints);
										if (cc.isOnline())
											SocketManager.GAME_SEND_MESSAGE(cc, "Félicitation, vous venez de remporter 500 points pack avec la 1ere place du Top Pvp 2v2 !", AllColor.RED);
									} else if (rank == 2){
										int newPackPoints = Util.loadPointsPackByAccount(cc.get_compte()) + 400;
										Util.updatePointsPackByAccount(cc.get_compte(), newPackPoints);
										if (cc.isOnline())
											SocketManager.GAME_SEND_MESSAGE(cc, "Félicitation, vous venez de remporter 400 points pack avec la 2e place du Top Pvp 2v2 !", AllColor.RED);
									} else if (rank == 3){
										int newPackPoints = Util.loadPointsPackByAccount(cc.get_compte()) + 300;
										Util.updatePointsPackByAccount(cc.get_compte(), newPackPoints);
										if (cc.isOnline())
											SocketManager.GAME_SEND_MESSAGE(cc, "Félicitation, vous venez de remporter 300 points pack avec la 3e place du Top Pvp 2v2 !", AllColor.RED);
									} else if (rank == 4){
										int newPackPoints = Util.loadPointsPackByAccount(cc.get_compte()) + 200;
										Util.updatePointsPackByAccount(cc.get_compte(), newPackPoints);
										if (cc.isOnline())
											SocketManager.GAME_SEND_MESSAGE(cc, "Félicitation, vous venez de remporter 200 points pack avec la 4e place du Top Pvp 2v2 !", AllColor.RED);
									} else if (rank == 5){
										int newPackPoints = Util.loadPointsPackByAccount(cc.get_compte()) + 200;
										Util.updatePointsPackByAccount(cc.get_compte(), newPackPoints);
										if (cc.isOnline())
											SocketManager.GAME_SEND_MESSAGE(cc, "Félicitation, vous venez de remporter 200 points pack avec la 5e place du Top Pvp 2v2 !", AllColor.RED);
									}
								}
							}
						}
						RS.getStatement().close();
						RS.close();
					}catch (Exception e){e.printStackTrace();}
					
					for (Entry<Integer, Team> team: Team.getTeams().entrySet())
					{
						team.getValue().setCote(0);
						Team.updateTeam(team.getKey());
					}
					SocketManager.GAME_SEND_MESSAGE_TO_ALL("Les récompenses d'arène 2v2 sont livrées ! La période d'arène est terminée, le classement retourne à 0. Bonne chance pour la nouvelle saison !!", AllColor.RED);
					return;
				}
				else if (gmCommand.equalsIgnoreCase("HONOR")) {
					int honor = 0;
					try {
						honor = Integer.parseInt(infos[1]);
					} catch (Exception e) {
					}
					;
					Player target = _perso;
					if (infos.length > 2)// Si un nom de perso est spécifié
					{
						target = World.getPersoByName(infos[2]);
						if (target == null) {
							String str = "Le personnage n'a pas ete trouve";
							SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
							return;
						}
					}
					String str = "Vous avez ajouté " + honor + " honneur a "
							+ target.get_name();
					if (target.get_align() == Constant.ALIGNEMENT_NEUTRE) {
						str = "Le joueur est neutre ...";
						SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);
						return;
					}
					target.addHonor(honor);
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, str);

				} else if (gmCommand.equalsIgnoreCase("LOCK")) {
					byte LockValue = 1;// Accessible
					try {
						LockValue = Byte.parseByte(infos[1]);
					} catch (Exception e) {
					}
					;

					if (LockValue > 2)
						LockValue = 2;
					if (LockValue < 0)
						LockValue = 0;
					World.set_state((short) LockValue);
					if (LockValue == 1) {
						SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out,
								"Serveur accessible.");
					} else if (LockValue == 0) {
						SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out,
								"Serveur inaccessible.");
					} else if (LockValue == 2) {
						SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out,
								"Serveur en sauvegarde.");
					}
				} else if (gmCommand.equalsIgnoreCase("PURGERAM")) {
					try {
						SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, "Tentative de purge de la ram.");
						Runtime r=Runtime.getRuntime();
						try
						{
							r.runFinalization();
							r.gc();
							System.gc();
							SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, "Ram purgée.");
						}
						catch(Exception e)
						{
							SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, "Impossible de purger la ram.");
						}
					} catch (Exception e) {
						SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out,
								"Impossible de supprimer les clones");
					}

				} else if (gmCommand.equalsIgnoreCase("BLOCK")) {
					byte GmAccess = 0;
					byte KickPlayer = 0;
					try {
						GmAccess = Byte.parseByte(infos[1]);
						KickPlayer = Byte.parseByte(infos[2]);
					} catch (Exception e) {
					}
					;

					World.setGmAccess(GmAccess);
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out,
							"Serveur bloque au GmLevel : " + GmAccess);
					if (KickPlayer > 0) {
						for (Player z : World.getOnlinePersos()) {
							if (z.get_compte().get_gmLvl() < GmAccess)
								z.get_compte().getGameThread().closeSocket();
						}
						SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out,
								"Les joueurs de GmLevel inferieur a " + GmAccess
										+ " ont ete kicks.");
					}
				} else if (gmCommand.equalsIgnoreCase("FULLHDV")) {
					int numb = 1;
					try {
						numb = Integer.parseInt(infos[1]);
					} catch (Exception e) {
					}
					;
					fullHdv(numb);
				}
			
		} else if (gmCommand.equalsIgnoreCase("DROP_ITEM") && _perso.get_compte().get_gmLvl() == 5) {
			SQLManager.REMOVE_ITEMS();
			SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, "Suprression des items Ok ! Todo: load backup");
		} else {
			SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, "Commande non reconnue ou incomplete. INFOS pour la liste");
			return;
		}
	}
	
	private void fullHdv(int ofEachTemplate) {
		SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out,
				"Démarrage du remplissage!");

		Objects objet = null;
		HdvEntry entry = null;
		byte amount = 0;
		int hdv = 0;

		int lastSend = 0;
		long time1 = System.currentTimeMillis();// TIME
		for (ObjTemplate curTemp : World.getObjTemplates())// Boucler dans les
															// template
		{
			try {
				if (Config.NOTINHDV.contains(curTemp.getID()))
					continue;
				for (int j = 0; j < ofEachTemplate; j++)// Ajouter plusieur fois
														// le template
				{
					if (curTemp.getType() == 85)
						break;

					objet = curTemp.createNewItem(1, false, -1);
					hdv = getHdv(objet.getTemplate().getType());

					if (hdv < 0)
						break;

					amount = (byte) Formulas.getRandomValue(1, 3);

					entry = new HdvEntry(calculPrice(objet, amount), amount,
							-1, objet);
					objet.setQuantity(entry.getAmount(true));

					World.getHdv(hdv).addEntry(entry);
					World.addObjet(objet, false);
				}
			} catch (Exception e) {
				continue;
			}

			if ((System.currentTimeMillis() - time1) / 1000 != lastSend
					&& (System.currentTimeMillis() - time1) / 1000 % 3 == 0) {
				lastSend = (int) ((System.currentTimeMillis() - time1) / 1000);
				SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out,
						(System.currentTimeMillis() - time1) / 1000
								+ "sec Template: " + curTemp.getID());
			}
		}
		SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out,
				"Remplissage fini en " + (System.currentTimeMillis() - time1)
						+ "ms");
		World.saveAll(null);
		SocketManager.GAME_SEND_MESSAGE_TO_ALL("HDV remplis!",
				Config.CONFIG_MOTD_COLOR);
	}

	private int getHdv(int type) {
		int rand = Formulas.getRandomValue(1, 4);
		int map = -1;

		switch (type) {
		case 12:
		case 14:
		case 26:
		case 43:
		case 44:
		case 45:
		case 66:
		case 70:
		case 71:
		case 86:
			if (rand == 1) {
				map = 4271;
			} else if (rand == 2) {
				map = 4607;
			} else {
				map = 7516;
			}
			return map;
		case 1:
		case 9:
			if (rand == 1) {
				map = 4216;
			} else if (rand == 2) {
				map = 4622;
			} else {
				map = 7514;
			}
			return map;
		case 18:
		case 72:
		case 77:
		case 90:
		case 97:
		case 113:
		case 116:
			if (rand == 1) {
				map = 8759;
			} else {
				map = 8753;
			}
			return map;
		case 63:
		case 64:
		case 69:
			if (rand == 1) {
				map = 4287;
			} else if (rand == 2) {
				map = 4595;
			} else if (rand == 3) {
				map = 7515;
			} else {
				map = 7350;
			}
			return map;
		case 33:
		case 42:
			if (rand == 1) {
				map = 2221;
			} else if (rand == 2) {
				map = 4630;
			} else {
				map = 7510;
			}
			return map;
		case 84:
		case 93:
		case 112:
		case 114:
			if (rand == 1) {
				map = 4232;
			} else if (rand == 2) {
				map = 4627;
			} else {
				map = 12262;
			}
			return map;
		case 38:
		case 95:
		case 96:
		case 98:
		case 108:
			if (rand == 1) {
				map = 4178;
			} else if (rand == 2) {
				map = 5112;
			} else {
				map = 7289;
			}
			return map;
		case 10:
		case 11:
			if (rand == 1) {
				map = 4183;
			} else if (rand == 2) {
				map = 4562;
			} else {
				map = 7602;
			}
			return map;
		case 13:
		case 25:
		case 73:
		case 75:
		case 76:
			if (rand == 1) {
				map = 8760;
			} else {
				map = 8754;
			}
			return map;
		case 5:
		case 6:
		case 7:
		case 8:
		case 19:
		case 20:
		case 21:
		case 22:
			if (rand == 1) {
				map = 4098;
			} else if (rand == 2) {
				map = 5317;
			} else {
				map = 7511;
			}
			return map;
		case 39:
		case 40:
		case 50:
		case 51:
		case 88:
			if (rand == 1) {
				map = 4179;
			} else if (rand == 2) {
				map = 5311;
			} else {
				map = 7443;
			}
			return map;
		case 87:
			if (rand == 1) {
				map = 6159;
			} else {
				map = 6167;
			}
			return map;
		case 34:
		case 52:
		case 60:
			if (rand == 1) {
				map = 4299;
			} else if (rand == 2) {
				map = 4629;
			} else {
				map = 7397;
			}
			return map;
		case 41:
		case 49:
		case 62:
			if (rand == 1) {
				map = 4247;
			} else if (rand == 2) {
				map = 4615;
			} else if (rand == 3) {
				map = 7501;
			} else {
				map = 7348;
			}
			return map;
		case 15:
		case 35:
		case 36:
		case 46:
		case 47:
		case 48:
		case 53:
		case 54:
		case 55:
		case 56:
		case 57:
		case 58:
		case 59:
		case 65:
		case 68:
		case 103:
		case 104:
		case 105:
		case 106:
		case 107:
		case 109:
		case 110:
		case 111:
			if (rand == 1) {
				map = 4262;
			} else if (rand == 2) {
				map = 4646;
			} else {
				map = 7413;
			}
			return map;
		case 78:
			if (rand == 1) {
				map = 8757;
			} else {
				map = 8756;
			}
			return map;
		case 2:
		case 3:
		case 4:
			if (rand == 1) {
				map = 4174;
			} else if (rand == 2) {
				map = 4618;
			} else {
				map = 7512;
			}
			return map;
		case 16:
		case 17:
		case 81:
			if (rand == 1) {
				map = 4172;
			} else if (rand == 2) {
				map = 4588;
			} else {
				map = 7513;
			}
			return map;
		case 83:
			if (rand == 1) {
				map = 10129;
			} else {
				map = 8482;
			}
			return map;
		case 82:
			return 8039;
		default:
			return -1;
		}
	}

	private int calculPrice(Objects obj, int logAmount) {
		int amount = (byte) (Math.pow(10, (double) logAmount) / 10);
		int stats = 0;

		for (int curStat : obj.getStats().getMap().values()) {
			stats += curStat;
		}
		if (stats > 0)
			return (int) (((Math.cbrt(stats) * Math.pow(obj.getTemplate()
					.getLevel(), 2)) * 10 + Formulas.getRandomValue(1, obj
					.getTemplate().getLevel() * 100)) * amount);
		else
			return (int) ((Math.pow(obj.getTemplate().getLevel(), 2) * 10 + Formulas
					.getRandomValue(1, obj.getTemplate().getLevel() * 100)) * amount);
	}

	private String BeautifullMessage(String str) {
		str = str.trim();
		if (str.equalsIgnoreCase("stop flood")
				|| str.equalsIgnoreCase("stop flood !"))
			return "Veuillez s'il vous plait arreter de flooder.";
		return str;
	}
}