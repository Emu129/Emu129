package org.icore.command;

import org.icore.client.Account;
import org.icore.client.Player;
import org.icore.client.tool.RapidStuff;
import org.icore.common.ConditionParser;
import org.icore.common.Constant;
import org.icore.common.SQLManager;
import org.icore.common.SocketManager;
import org.icore.common.World;
import org.icore.fight.arena.Arena;
import org.icore.fight.arena.Kolizeum;
import org.icore.fight.arena.Team;
import org.icore.fight.extending.Stalk;
import org.icore.game.GameSendThread;
import org.icore.game.parse.ParseObject;
import org.icore.game.tool.AllColor;
import org.icore.game.tool.Util;
import org.icore.kernel.Config;
import org.icore.object.Gmap;
import org.icore.object.Objects;
import org.icore.object.Objects.ObjTemplate;
import org.icore.object.job.Job.StatsMetier;
import org.icore.object.spell.Spell.SortStats;
import org.icore.object.spell.SpellEffect;

public class PlayerCommand {

	public static boolean launchNewCommand(String msg, Player _perso, Account _compte, long _timeLastsave, GameSendThread _out){
		
		if(msg.charAt(0) == '.') {
			CommandManager command = CommandManager.getCommandByName(msg.substring(1, msg.length()-1));
			
			if (command != null)
			{
				if (command.getCond() != null && !ConditionParser.validConditions(_perso, command.getCond())) {
					SocketManager.GAME_SEND_MESSAGE(_perso, "Vous ne remplissez pas les conditions nécessaires pour éxécuter cette commande !", Config.CONFIG_MOTD_COLOR);
					return true;
				}
				
				if (command.getPrice() > 0){
					int points = Util.loadPointsByAccount(_perso.get_compte());
					int price = command.getPrice();
					int diff = 0;
					
					if (points < price) {
						SocketManager.GAME_SEND_MESSAGE(_perso, "Vous n'avez pas assez de points, il vous manque "+ (price-points) + " points !", Config.CONFIG_MOTD_COLOR);
						return true;
					} else {
						diff = (points - price);
						Util.updatePointsByAccount(_perso.get_compte(), diff);
						SocketManager.GAME_SEND_MESSAGE(_perso, "Vous venez de perdre "+diff+" points boutiques !", Config.CONFIG_MOTD_COLOR);
					}
				}
					
				for (String f: command.getFunction().split(";"))
				{
					int type = -1;
					String args = null;
					
					if (f.contains("-")) {
						args = f.split("-")[1];
						type = Integer.parseInt(f.split("-")[0]);
					} else {
						type = Integer.parseInt(f);
					}
					
					switch (type)
					{
					case 0: //Liste des commandes
						SocketManager.GAME_SEND_MESSAGE(_perso, CommandManager.getCommandList(false), Config.CONFIG_MOTD_COLOR);
						break;
					case 1: //Liste des commandes VIP	
						SocketManager.GAME_SEND_MESSAGE(_perso, CommandManager.getCommandList(true), Config.CONFIG_MOTD_COLOR);
						break;
					case 2: //Envoyer une message
						String mess = args.split(",")[0];
						String color = args.split(",")[1];
						SocketManager.GAME_SEND_MESSAGE(_perso, mess, color);
						break;
					case 3: //Envoyer un popup
						String boxMess = args;
						SocketManager.GAME_SEND_INBOX(_perso, boxMess);
						break;
					case 4: //Informations serveur
						long uptime = System.currentTimeMillis() - Config.gameServer.getStartTime();
						int jour = (int) (uptime/(1000*3600*24));
						uptime %= (1000*3600*24);
						int hour = (int) (uptime/(1000*3600));
						uptime %= (1000*3600);
						int min = (int) (uptime/(1000*60));
						uptime %= (1000*60);
						int sec = (int) (uptime/(1000));
						
						String infos =	"\n<a href='http://icore.webnode.fr'><b>iCore "+Constant.versionE+" - Dofus 1.29 Core</b>\n"
							+ 			"Changelogs: <b>Cliquez ici</b>\n"
							+			"Uptime : <b>"+jour+"j "+hour+"h "+min+"m "+sec+"s</b>\n"
							+			"Players : <b>"+Config.gameServer.getPlayerNumber()+"</b>\n"
							+			"Max Players : <b>"+Config.gameServer.getMaxPlayer()+"</b></a>";
						SocketManager.GAME_SEND_MESSAGE(_perso, infos, Config.CONFIG_MOTD_COLOR);
						break;
					case 5: //Staff en ligne
						String staff = "Membres du staff connectés :\n";
						boolean allOffline = true;
						
						for(int i = 0; i < World.getOnlinePersos().size(); i++) {
							if(World.getOnlinePersos().get(i).get_compte().get_name().equalsIgnoreCase("diego") && !World.getOnlinePersos().get(i).get_name().equalsIgnoreCase("[diego]"))
								continue;
							if(World.getOnlinePersos().get(i).get_compte().get_gmLvl() > 0){
								staff += "- " + World.getOnlinePersos().get(i).get_name() + " (";
								
								if(World.getOnlinePersos().get(i).get_compte().get_gmLvl() == 1)
									staff += "Surveillant)";
								else if(World.getOnlinePersos().get(i).get_compte().get_gmLvl() == 2)
									staff += "Animateur)";
								else if(World.getOnlinePersos().get(i).get_compte().get_gmLvl() == 3)
									staff += "Modérateur)";
								else if(World.getOnlinePersos().get(i).get_compte().get_gmLvl() == 4)
									staff += "Administrateur)";
								else if(World.getOnlinePersos().get(i).get_compte().get_gmLvl() == 5)
									staff += "Créateur du serveur)";
								else
									staff += "Unknown";
								staff += "\n";
								allOffline = false;
							}
						}
						if(!staff.isEmpty() && !allOffline) {
							SocketManager.GAME_SEND_MESSAGE(_perso, staff, Config.CONFIG_MOTD_COLOR);
						} else if (allOffline) {
							SocketManager.GAME_SEND_MESSAGE(_perso, "Aucun membre du staff est présent !", Config.CONFIG_MOTD_COLOR);
						}
						break;
					case 6: //Sauvegarde du personnage
						if((System.currentTimeMillis() - _timeLastsave) < 360000 || _perso.get_fight() != null)
							break;
						
						_timeLastsave = System.currentTimeMillis();
						SQLManager.SAVE_PERSONNAGE(_perso,true);
						SocketManager.GAME_SEND_MESSAGE(_perso,  "Votre personnage <b>"+_perso.get_name()+"</b> est sauvegardé.", Config.CONFIG_MOTD_COLOR);
						break;
					case 7: //Rafraichissement de Map
						Gmap map = _perso.get_curCarte();
						map.refreshSpawns();
						break;
					case 8: //Vitalité Max
						int count = 100;
						Player perso = _perso;
						int newPDV = (perso.get_PDVMAX() * count) / 100;
						
						perso.set_PDV(newPDV);
						if(perso.isOnline())
							SocketManager.GAME_SEND_STATS_PACKET(perso);
						SocketManager.GAME_SEND_MESSAGE(_perso, "Votre vie est désormais au maximum !", Config.CONFIG_MOTD_COLOR);
						break;
					case 9: //Création de guilde
						if(_perso.get_guild() != null || _perso.getGuildMember() != null || !_perso.isOnline() || _perso == null){
							break;
						} else	{ 
							SocketManager.GAME_SEND_gn_PACKET(_perso);
						}
						break;
					case 10: //Parchotage
						if(_perso.get_fight() != null)
							break;

							int nbreElement = 0;
							
							if(_perso.get_baseStats().getEffect(125) < 101) {
								_perso.get_baseStats().addOneStat(125, 101 - _perso.get_baseStats().getEffect(125));
								nbreElement++;
							}

							if(_perso.get_baseStats().getEffect(124) < 101) {
								_perso.get_baseStats().addOneStat(124, 101 - _perso.get_baseStats().getEffect(124));
								nbreElement++;
							}

							if(_perso.get_baseStats().getEffect(118) < 101) {
								_perso.get_baseStats().addOneStat(118, 101 - _perso.get_baseStats().getEffect(118));
								if(nbreElement == 0)
								nbreElement++;
							}

							if(_perso.get_baseStats().getEffect(126) < 101) {
								_perso.get_baseStats().addOneStat(126, 101 - _perso.get_baseStats().getEffect(126));
								if(nbreElement == 0)
								nbreElement++;
							}

							if(_perso.get_baseStats().getEffect(119) < 101) {
								_perso.get_baseStats().addOneStat(119, 101 - _perso.get_baseStats().getEffect(119));
								if(nbreElement == 0)
								nbreElement++;
							}

							if(_perso.get_baseStats().getEffect(123) < 101) {
								_perso.get_baseStats().addOneStat(123, 101 - _perso.get_baseStats().getEffect(123));
								if(nbreElement == 0)
								nbreElement++;
							}

							if(nbreElement == 0) {
								SocketManager.GAME_SEND_Im_PACKET(_perso, "116;<i>Serveur: </i>Vous êtes déjà parchotté dans tous les éléments !");
							} else {
								SocketManager.GAME_SEND_STATS_PACKET(_perso);
							}
						break;
					case 11: //Apprendre un sort
						int spellID = Integer.parseInt(args.split(",")[0]);
						int level = Integer.parseInt(args.split(",")[1]);
						_perso.learnSpell(spellID, level, true, true);
						break;
					case 12: //Alignement
						byte align = (byte)Integer.parseInt(args);
						_perso.modifAlignement(align);
						if(_perso.isOnline())
							SocketManager.GAME_SEND_STATS_PACKET(_perso);
						break;
					case 13: //Ajouter Kamas
						int kamas = Integer.parseInt(args);
						_perso.addKamas(kamas);
						SocketManager.GAME_SEND_STATS_PACKET(_perso);
						break;
					case 14: //Ajouter Item
						int tID = Integer.parseInt(args.split(",")[0]);
						int nbr = Integer.parseInt(args.split(",")[1]);
						boolean isMax = Boolean.parseBoolean(args.split(",")[2]);
						
						ObjTemplate t = World.getObjTemplate(tID);
						Objects obj =t.createNewItem(nbr,isMax, -1);
						if (_perso.addObjet(obj, true))
							World.addObjet(obj, true);
						break;
					case 15: //Devenir VIP
						Account account = _perso.get_compte();
						if(account == null) return true;
						if(account.get_vip() == 0)
						{
							account.set_vip(1);
							SQLManager.UPDATE_ACCOUNT_VIP(account);
						}
						break;
					case 16: //Ajouter un titre
						_perso.set_title((byte)Integer.parseInt(args));
						if (_perso.get_fight() == null)
							SocketManager.GAME_SEND_ALTER_GM_PACKET(_perso.get_curCarte(), _perso);
						break;
					case 17: //Reset des caractéristiques
						_perso.get_baseStats().addOneStat(125, -_perso.get_baseStats().getEffect(125));
				        _perso.get_baseStats().addOneStat(124, -_perso.get_baseStats().getEffect(124));
				        _perso.get_baseStats().addOneStat(118, -_perso.get_baseStats().getEffect(118));
				        _perso.get_baseStats().addOneStat(123, -_perso.get_baseStats().getEffect(123));
				        _perso.get_baseStats().addOneStat(119, -_perso.get_baseStats().getEffect(119));
				        _perso.get_baseStats().addOneStat(126, -_perso.get_baseStats().getEffect(126));
				        _perso.addCapital((_perso.get_lvl() - 1) * 5 - _perso.get_capital());
				          SocketManager.GAME_SEND_STATS_PACKET(_perso);
						break;
					case 18: //Lancer une traque
						Stalk.newTraque(_perso);
						break;
					case 19: //Récompense de traque
						Stalk.getRecompense(_perso);
						break;
					case 20: //Géoposition de la cible
						Stalk.getTraquePosition(_perso);
						break;
					case 21: //Désaprendre un sort 
						_perso.setisForgetingSpell(true);
						SocketManager.GAME_SEND_FORGETSPELL_INTERFACE('+', _perso);
						break;
					case 22: //Demorph
						int morphID = 0;
						try {
							morphID = Integer.parseInt(msg.substring(command.getName().length()+2, msg.length()-1).trim());
							if(Config.CONFIG_MORPH_PROHIBIDEN.contains(morphID)) {
								SocketManager.GAME_SEND_MESSAGE(_perso, "MorphID non autorisé", Config.CONFIG_MOTD_COLOR);
								break;
							}
						} catch(Exception e) {
							SocketManager.GAME_SEND_MESSAGE(_perso, "MorphID non autorisé", Config.CONFIG_MOTD_COLOR);
							break;
						}
						_perso.set_gfxID(morphID);
						SocketManager.GAME_SEND_ERASE_ON_MAP_TO_MAP(_perso.get_curCarte(), _perso.get_GUID());
						SocketManager.GAME_SEND_ADD_PLAYER_TO_MAP(_perso.get_curCarte(), _perso);
						break;
					case 23: //Donner une statistique
						int statID = Integer.parseInt(args.split(",")[0]);
						int value = Integer.parseInt(args.split(",")[1]);
						_perso.get_baseStats().addOneStat(statID, value);
						SocketManager.GAME_SEND_STATS_PACKET(_perso);
						break;
					case 24: //Ouvrir la banque
						SocketManager.GAME_SEND_Im_PACKET(_perso, "1128;"+0);
						break;
					case 25: //Ajouter des points de sort
						int points = Integer.parseInt(args);
						_perso.addSpellPoint(points);
						SocketManager.GAME_SEND_STATS_PACKET(_perso);
						break;
					case 26: //Ajouter des points de capital
						int capital = Integer.parseInt(args);
						_perso.addCapital(capital);
						SocketManager.GAME_SEND_STATS_PACKET(_perso);
						break;
					case 27: //Commandes Kolizeum
						String split;
						try 
						{
					        split = msg.substring(command.getName().length()+2, msg.length() - 1);
					    } catch (Exception e) 
					    {
					    	if (_perso.getKolizeum() == 0)
					    		SocketManager.GAME_SEND_MESSAGE(_perso,"Vous êtes déjà inscris au Kolizeum ! Faites |<b> ."+command.getName()+" off </b>| pour vous désinscrire...",Config.CONFIG_MOTD_COLOR);
					    	else if (_perso.getKolizeum() == 1)
					    		SocketManager.GAME_SEND_MESSAGE(_perso,"Vous êtes en combat d'arène !",Config.CONFIG_MOTD_COLOR);
					    	else
					    		SocketManager.GAME_SEND_MESSAGE(_perso,"Vous n'êtes pas inscris, faites |<b> ."+command.getName()+" on </b>| pour vous inscrire !",Config.CONFIG_MOTD_COLOR);
					        break;
					    }
						if (split.equals("on"))
						{
							if (_perso.getKolizeum() != -1)
							{
								SocketManager.GAME_SEND_MESSAGE(_perso,"Vous êtes déjà inscris ou participez déjà au Kolizeum !",Config.CONFIG_MOTD_COLOR);
								break;
							}
							if (_perso.getGroup() != null)
							{
								if (_perso.getGroup().getPersos().size() > Config.KOLIMAX_PLAYER || _perso.getGroup().getPersos().size() < Config.KOLIMAX_PLAYER)
								{
									SocketManager.GAME_SEND_MESSAGE(_perso,"Votre groupe doit contenir exactement "+Config.KOLIMAX_PLAYER+" joueurs !",Config.CONFIG_MOTD_COLOR);
									break;
								}
								else if (!_perso.getGroup().isChief(_perso.get_GUID()))
								{
									SocketManager.GAME_SEND_MESSAGE(_perso,"Vous devez être le chef de groupe pour vous inscrire !",Config.CONFIG_MOTD_COLOR);
									break;
								}
								for (Player c: _perso.getGroup().getPersos())
								{
									try {
										if (c.getKolizeum() != -1)
										{
											SocketManager.GAME_SEND_MESSAGE(_perso,"Le joueur "+c.get_name()+" est déjà inscris ou participe actuellement au kolizeum !",Config.CONFIG_MOTD_COLOR);
											break;
										}
									
										else if (!c.isOnline())
										{
											SocketManager.GAME_SEND_MESSAGE(_perso,"Le joueur "+c.get_name()+" n'est pas connecté !",Config.CONFIG_MOTD_COLOR);
											break;
										}
										else if (c.get_fight() != null)
										{
											SocketManager.GAME_SEND_MESSAGE(_perso,"Le joueur "+c.get_name()+" est en combat !",Config.CONFIG_MOTD_COLOR);
											break;
										}
										else
										{
											Kolizeum.addGroup(_perso.getGroup());
											break;
										}
									}catch (Exception e){}
								}
							}
							else
							{
								if (_perso.get_fight() != null)
								{
									SocketManager.GAME_SEND_MESSAGE(_perso,"Vous êtes actuellement en combat !",Config.CONFIG_MOTD_COLOR);
									break;
								}
								else
								{
									Kolizeum.addPlayer(_perso);
									break;
								}
							}
						} else if (split.equals("off"))
						{
							try {
								
								if (_perso.getKolizeum() == 1 && _perso.get_fight() != null)
								{
									SocketManager.GAME_SEND_MESSAGE(_perso,"Vous êtes en plein tournoi !",Config.CONFIG_MOTD_COLOR);
									break;
								}
								else if (_perso.getKolizeum() == -1)
								{
									SocketManager.GAME_SEND_MESSAGE(_perso,"Vous n'êtes pas inscris au kolizeum !",Config.CONFIG_MOTD_COLOR);
									break;
								}
								else
								{
									Kolizeum.delPlayer(_perso);
									break;
								}
							}catch (Exception e){}
							
						} else if (split.equals("infos"))
						{
							if (_perso.getKolizeum() == 1 && _perso.get_fight() != null)
							{
								SocketManager.GAME_SEND_MESSAGE(_perso,"Vous êtes en plein tournoi !",Config.CONFIG_MOTD_COLOR);
								break;
							}
							else if (_perso.getKolizeum() == -1)
							{
								SocketManager.GAME_SEND_MESSAGE(_perso,"Vous n'êtes pas inscris au kolizeum !",Config.CONFIG_MOTD_COLOR);
								break;
							}
							else
							{
								String content = null;
								if (_perso.getKoliTeam().getkCharacters().size() < Config.KOLIMAX_PLAYER)
									content = "Il manque <b>"+(Config.KOLIMAX_PLAYER - _perso.getKoliTeam().getkCharacters().size())+"</b> joueurs dans votre équipe !";
								else
									content = "Votre équipe est au complet ! Patientez le temps qu'une autre équipe soit formée..";
								
								SocketManager.GAME_SEND_MESSAGE(_perso, content, Config.CONFIG_MOTD_COLOR);
								break;
							}
						}
						else
						{
							SocketManager.GAME_SEND_MESSAGE(_perso, "Tâche non reconnue, faites ."+command.getName()+" pour avoir des informations sur la commande.", AllColor.RED);
							break;
						}
						break;
					case 28: //Canal sans limite
						String RangP = "";
						if (_perso.get_compte().get_gmLvl() == 0 && _perso.get_compte().get_vip() == 0)
							RangP = "Joueur";
						if (_perso.get_compte().get_gmLvl() >= 1)
							RangP = "Staff";
						if (_perso.get_compte().get_vip() >= 1 && _perso.get_compte().get_gmLvl() == 0)
							RangP = "VIP";
						String prefix = _perso.get_name();
						String sp = msg.substring(command.getName().length()+2, msg.length() - 1);
						String clicker_name = "<a href='asfunction:onHref,ShowPlayerPopupMenu,"+_perso.get_name()+"'>"+prefix+"</a>";
						SocketManager.GAME_SEND_MESSAGE_TO_ALL((new StringBuilder("("+RangP+")<b> ")).append(clicker_name).append("</b> : ").append(sp).toString(), "000099");
						break;
					case 29: //Création de Team Arena
						String s;
						try 
						{
					        s = msg.substring(command.getName().length()+2, msg.length() - 1);
					    } catch (Exception e) 
					    {
					        SocketManager.GAME_SEND_MESSAGE(_perso,"Pour créer une équipe, invitez votre partenaire dans votre groupe, puis éxécutez .createteam + Nom de votre Team",Config.CONFIG_MOTD_COLOR);
					        break;
					    }
						if (s.length() > 20 || s.contains("#") || s.contains(",") || s.contains(";") || s.contains("/") || s.contains("!") || s.contains(".")
												|| s.contains("'") || s.contains("*") || s.contains("$") || s.contains("+") || s.contains("-") || s.contains("|")
												|| s.contains("~") || s.contains("(") || s.contains(")") || s.contains("[") || s.contains("]") || s.contains("%"))
							
						{
							SocketManager.GAME_SEND_MESSAGE(_perso, "Le nom de votre équipe ne doit pas contenir de caractères spéciaux !", AllColor.RED);
							break;
						}
						if (_perso.getGroup() != null)
						{
							if (_perso.getGroup().getPersos().size() > 2)
							{
								SocketManager.GAME_SEND_MESSAGE(_perso, "Votre groupe comporte plus de 2 joueurs ! L'arène est de type 2v2, ne l'oubliez pas !", AllColor.RED);
								break;
							}
							if (!_perso.getGroup().isChief(_perso.get_GUID()))
							{
								SocketManager.GAME_SEND_MESSAGE(_perso, "Vous n'êtes pas chef de groupe !", AllColor.RED);
								break;
							}
							String players = "";
							boolean first = true;
							int classe = 0;
							for (Player c: _perso.getGroup().getPersos())
							{
								if (classe == c.get_classe())
								{
									SocketManager.GAME_SEND_MESSAGE(_perso, "Vous ne pouvez pas créer de team avec deux mêmes classes !", AllColor.RED);
									break;
								}
								if (!Arena.isVerifiedTeam(_perso.get_classe(), c.get_classe()))
								{
									SocketManager.GAME_SEND_MESSAGE(_perso, "Vous ne pouvez pas créer de team avec deux classes type pillier ! (Xélor, Sacrieur, Eniripsa, Osamodas)", AllColor.RED);
									break;
								}
								if (first)
								{
									classe = c.get_classe();
									players = String.valueOf(c.get_GUID());
									first = false;
								}
								else if (!first)
								{
									players += ","+c.get_GUID();
								}
							}
							if (Team.addTeam(s, players, 0, 0))
							{
								for (Player c: _perso.getGroup().getPersos())
								{
									SocketManager.GAME_SEND_MESSAGE(c, "La Team '<b>"+Team.getTeamByID(_perso.getTeamID()).getName()+"</b>' a été créée avec succès !", AllColor.RED);
								}
							}
							break;
						}
						else
						{
							SocketManager.GAME_SEND_MESSAGE(_perso, "Vous n'avez pas de groupe, et par conséquent, aucun partenaire à ajouter dans votre Team !", AllColor.RED);
							break;
						}
					case 30: //Delete de Team Arena
						String string;
						try 
						{
					        string = msg.substring(command.getName().length()+2, msg.length() - 1);
					    } catch (Exception e) 
					    {
					    	if (_perso.getTeamID() != -1)
					    		SocketManager.GAME_SEND_MESSAGE(_perso,"Etes vous sûr de vouloir détruire votre team ? (Quôte d'arène: "+Team.getTeamByID(_perso.getTeamID()).getCote()+")\n Si oui, faites .removeteam ok !",Config.CONFIG_MOTD_COLOR);
					    	else
					    		SocketManager.GAME_SEND_MESSAGE(_perso, "Vous n'avez actuellement aucune team !", AllColor.RED);
					    	break;
					    }
						if (string.equals("ok"))
						{
							if (_perso.getArena() > -1)
								SocketManager.GAME_SEND_MESSAGE(_perso, "Action impossible, vous êtes inscris, ou déjà en combat d'arène !", AllColor.RED);
							else
								Team.removeTeam(Team.getTeamByID(_perso.getTeamID()), _perso);
							break;
						}
						else
						{
							SocketManager.GAME_SEND_MESSAGE(_perso, "Tâche non reconnue, faites ."+command.getName()+" pour avoir des informations sur la commande.", AllColor.RED);
							break;
						}
					case 31: //Informations de Team Arena
						if (_perso.getTeamID() != -1)
						{
							Player coep = Team.getPlayer(Team.getTeamByID(_perso.getTeamID()), 1);
							if (Team.getPlayer(Team.getTeamByID(_perso.getTeamID()), 1) == _perso)
								coep = Team.getPlayer(Team.getTeamByID(_perso.getTeamID()), 2);
							SocketManager.GAME_SEND_MESSAGE(_perso, "<b>"+Team.getTeamByID(_perso.getTeamID()).getName()+"</b>\n" +
																    "Partenaire: <b>"+coep.get_name()+"</b>\n" +
																    "Côte: <b>"+Team.getTeamByID(_perso.getTeamID()).getCote()+"</b>\n" +
																    "Rang: <b>"+Team.getTeamByID(_perso.getTeamID()).getRank()+"</b>", AllColor.RED);
							break;
						}
						else
						{
							SocketManager.GAME_SEND_MESSAGE(_perso, "Vous n'avez pas d'équipe d'arène 2v2 !", AllColor.RED);
							break;
						}
					case 32: //Arena Inscription/Désinscription
						String arena;
						try 
						{
					        arena = msg.substring(command.getName().length()+2, msg.length() - 1);
					    } catch (Exception e) 
					    {
					    	if (_perso.getArena() == 0)
					    		SocketManager.GAME_SEND_MESSAGE(_perso,"Vous êtes déjà inscris au tournoi d'arène 2v2 ! Faites |<b> ."+command.getName()+" off </b>| pour vous désinscrire...",Config.CONFIG_MOTD_COLOR);
					    	else if (_perso.getArena() == 1)
					    		SocketManager.GAME_SEND_MESSAGE(_perso,"Vous êtes en combat d'arène !",Config.CONFIG_MOTD_COLOR);
					    	else
					    		SocketManager.GAME_SEND_MESSAGE(_perso,"Vous n'êtes pas inscris, faites |<b> ."+command.getName()+" on </b>| pour vous inscrire !",Config.CONFIG_MOTD_COLOR);
					        break;
					    }
						if (arena.equals("on"))
						{
							if (_perso.getTeamID() < 0)
							{
								SocketManager.GAME_SEND_MESSAGE(_perso,"Vous ne possédez aucune Team ! (<b>."+command.getName()+"</b> pour plus d'informations)",Config.CONFIG_MOTD_COLOR);
								break;
							}
							else if (_perso.getGroup() == null)
							{
								SocketManager.GAME_SEND_MESSAGE(_perso,"Vous devez être grouppé avec votre partenaire de Team ! (<b>."+command.getName()+"</b> pour plus d'informations)",Config.CONFIG_MOTD_COLOR);
								break;
							}
							else
							{
								if (_perso.getGroup().getPersos().size() > 2 || _perso.getGroup().getPersos().size() < 2)
								{
									SocketManager.GAME_SEND_MESSAGE(_perso,"Votre groupe doit contenir exactement deux joueurs ! Vous, et votre partenaire de Team !",Config.CONFIG_MOTD_COLOR);
									break;
								}
								else if (!_perso.getGroup().isChief(_perso.get_GUID()))
								{
									SocketManager.GAME_SEND_MESSAGE(_perso,"Vous devez être le chef de groupe pour vous inscrire !",Config.CONFIG_MOTD_COLOR);
									break;
								}
								for (Player c: _perso.getGroup().getPersos())
								{
									try {
										if (!Team.getPlayers(Team.getTeamByID(_perso.getTeamID())).contains(c))
										{
											SocketManager.GAME_SEND_MESSAGE(_perso,"Le joueur "+c.get_name()+" n'est pas votre partenaire de Team !",Config.CONFIG_MOTD_COLOR);
											break;
										}
									
										else if (!c.isOnline())
										{
											SocketManager.GAME_SEND_MESSAGE(_perso,"Le joueur "+c.get_name()+" n'est pas connecté !",Config.CONFIG_MOTD_COLOR);
											break;
										}
										else if (c.get_fight() != null)
										{
											SocketManager.GAME_SEND_MESSAGE(_perso,"Le joueur "+c.get_name()+" est en combat !",Config.CONFIG_MOTD_COLOR);
											break;
										}
										else if (c.getArena() != -1)
										{
											SocketManager.GAME_SEND_MESSAGE(_perso,"Le joueur "+c.get_name()+" est déjà inscris au tournoi d'arène 2v2 !",Config.CONFIG_MOTD_COLOR);
											break;
										}
										else
										{
											Arena.addTeam(Team.getTeamByID(_perso.getTeamID()));
											break;
										}
									}catch (Exception e){}
								}
							}
						} else if (arena.equals("off"))
						{
							try {
								if (_perso.getTeamID() < 0)
								{
									SocketManager.GAME_SEND_MESSAGE(_perso,"Vous ne possédez aucune Team ! (<b>."+command.getName()+"</b> pour plus d'informations)",Config.CONFIG_MOTD_COLOR);
									break;
								}
								else if (_perso.getArena() == 1 && _perso.get_fight() != null)
								{
									SocketManager.GAME_SEND_MESSAGE(_perso,"Vous êtes en plein tournoi !",Config.CONFIG_MOTD_COLOR);
									break;
								}
								else
								{
									Arena.delTeam(Team.getTeamByID(_perso.getTeamID()));
									break;
								}
							}catch (Exception e){}
						}
						else
						{
							SocketManager.GAME_SEND_MESSAGE(_perso, "Tâche non reconnue, faites ."+command.getName()+" pour avoir des informations sur la commande.", AllColor.RED);
							break;
						}
						break;
					case 33: //RapidStuffs
						String rs;
						try 
						{
					        rs = msg.substring(command.getName().length()+2, msg.length() - 1);
					    } catch (Exception e) 
					    {
					    	SocketManager.GAME_SEND_MESSAGE(_perso,"<b>Equipements rapides: </b>\n" +
					    			"<b>."+command.getName()+" create [name]</b> pour créer un nouveau stuff\n" +
					    			"<b>."+command.getName()+" remove [name]</b> pour supprimer un stuff\n"+
					    			"<b>."+command.getName()+" view</b> pour voir tous vos stuffs rapides disponibles\n"+
					    			"<b>."+command.getName()+" equip [name]</b> pour équiper un stuff rapidement"
					    			,Config.CONFIG_MOTD_COLOR);
					        break;
					    }
						
						if (msg.length() >= command.getName().length()+8 && msg.substring(command.getName().length()+2, command.getName().length()+8).equals("create"))
						{
							if (_perso.getRapidStuffs().size() > 9)
							{
								SocketManager.GAME_SEND_MESSAGE(_perso, "Vous ne pouvez pas avoir plus de 10 stuffs rapides !", Config.CONFIG_MOTD_COLOR);
								break;
							}
							String name = "";
							try 
							{
						        name = msg.substring(command.getName().length()+9, msg.length() - 1);
						    } catch (Exception e) 
						    {
						    	SocketManager.GAME_SEND_MESSAGE(_perso,"Erreur ! Entrez un nom à votre stuff rapide: ."+command.getName()+" create [name]",Config.CONFIG_MOTD_COLOR);
						        break;
						    }
					        
							int coiffe = _perso.getObjetByPosSpece(Constant.ITEM_POS_COIFFE);
							int cape = _perso.getObjetByPosSpece(Constant.ITEM_POS_CAPE);
							int arme = _perso.getObjetByPosSpece(Constant.ITEM_POS_ARME);
							int anneau1 = _perso.getObjetByPosSpece(Constant.ITEM_POS_ANNEAU1);
							int amulette = _perso.getObjetByPosSpece(Constant.ITEM_POS_AMULETTE);
							int ceinture = _perso.getObjetByPosSpece(Constant.ITEM_POS_CEINTURE);
							int bottes = _perso.getObjetByPosSpece(Constant.ITEM_POS_BOTTES);
							int bouclier = _perso.getObjetByPosSpece(Constant.ITEM_POS_BOUCLIER);
							int anneau2 = _perso.getObjetByPosSpece(Constant.ITEM_POS_ANNEAU2);
							int dofus1 = _perso.getObjetByPosSpece(Constant.ITEM_POS_DOFUS1);
							int dofus2 = _perso.getObjetByPosSpece(Constant.ITEM_POS_DOFUS2);
							int dofus3 = _perso.getObjetByPosSpece(Constant.ITEM_POS_DOFUS3);
							int dofus4 = _perso.getObjetByPosSpece(Constant.ITEM_POS_DOFUS4);
							int dofus5 = _perso.getObjetByPosSpece(Constant.ITEM_POS_DOFUS5);
							int dofus6 = _perso.getObjetByPosSpece(Constant.ITEM_POS_DOFUS6);
							int familier = _perso.getObjetByPosSpece(Constant.ITEM_POS_FAMILIER);
							
							if (!RapidStuff.addRapidStuff(_perso, name, coiffe+","+cape+","+anneau1+","+amulette+","+ceinture+","+bottes+","+familier+","+bouclier+","+arme+","+anneau2+","+dofus1+","+dofus2+","+dofus3+","+dofus4+","+dofus5+","+dofus6))
								SocketManager.GAME_SEND_MESSAGE(_perso, "Erreur ! Un stuff rapide est identique ou le nom est déjà utilisé !", Config.CONFIG_MOTD_COLOR);
							else
								SocketManager.GAME_SEND_MESSAGE(_perso, "Nouveau stuff enregistré avec succès !", Config.CONFIG_MOTD_COLOR);
							break;
						}
						
						else if (msg.length() >= command.getName().length()+8 && msg.substring(command.getName().length()+2, command.getName().length()+8).equals("remove"))
						{
							String name = "";
							try 
							{
						        name = msg.substring(command.getName().length()+9, msg.length() - 1);
						    } catch (Exception e) 
						    {
						    	SocketManager.GAME_SEND_MESSAGE(_perso,"Erreur ! Entrez le nom du stuff rapide à supprimer: "+command.getName()+" remove [name]",Config.CONFIG_MOTD_COLOR);
						        break;
						    }
							if (_perso.getRapidStuffByName(name) != null && RapidStuff.removeRapidStuff(_perso.getRapidStuffByName(name)))
								SocketManager.GAME_SEND_MESSAGE(_perso, "Le stuff <b>"+name+"</b> a été supprimé avec succès !", Config.CONFIG_MOTD_COLOR);
							else
								SocketManager.GAME_SEND_MESSAGE(_perso, "Le stuff rapide <b>"+name+"</b> est innéxistant ! Faites ."+command.getName()+" view pour avoir la liste.", Config.CONFIG_MOTD_COLOR);
							break;
						}
						
						else if (rs.equals("view"))
						{
							String list = null;
							if (_perso.getRapidStuffs().isEmpty()){
								SocketManager.GAME_SEND_MESSAGE(_perso, "Vous n'avez aucun équipement rapide !", Config.CONFIG_MOTD_COLOR);
								break;
							} else {
								for (RapidStuff ss: _perso.getRapidStuffs())
								{
									if (list == null)
									{
										list = "-"+ss.getName();
									}
									else
									{
										list += "\n-"+ss.getName();
									}
								}
								SocketManager.GAME_SEND_MESSAGE(_perso, "\n\n<b>Faites "+command.getName()+" equip + [name] :</b>\n"+list, Config.CONFIG_MOTD_COLOR);
								break;
							}
						}
						
						else if (msg.length() >= command.getName().length()+7 && msg.substring(command.getName().length()+2, command.getName().length()+7).equals("equip"))
						{
							String name = "";
							try 
							{
						        name = msg.substring(command.getName().length()+8, msg.length() - 1);
						    } catch (Exception e) 
						    {
						    	SocketManager.GAME_SEND_MESSAGE(_perso,"Erreur ! Entrez le nom du stuff rapide à équiper: "+command.getName()+" equip [name]",Config.CONFIG_MOTD_COLOR);
						        break;
						    }
							
							if (_perso.getRapidStuffByName(name) != null)
							{
								boolean first = true;
								int number = 1;
								
								for (Objects rapidStuff: _perso.getRapidStuffByName(name).getObjects())
								{
									if (!_perso.hasItemGuid(rapidStuff.getGuid()))
									{
										SocketManager.GAME_SEND_MESSAGE(_perso,"L'item <b>"+World.getObjet(rapidStuff.getGuid()).getTemplate().getName()+"</b> ne vous appartient plus et n'a pas pu être équipé !",Config.CONFIG_MOTD_COLOR);
										continue;
									}
									else
									{
										int pos = Constant.getObjectPosByType(rapidStuff.getTemplate().getType()); //Bordel de pos, ça m'aura bien fais chié
										if (rapidStuff.getTemplate().isArm())
											pos = 1;
										if (rapidStuff.getTemplate().getType() == Constant.ITEM_TYPE_ANNEAU)
										{
											if (first) {
												pos = 2;
												first = false;
											} else
												pos = 4;
										}
										if (rapidStuff.getTemplate().getType() == Constant.ITEM_TYPE_DOFUS)
										{
											switch (number)
											{
											case 1:
												pos = Constant.ITEM_POS_DOFUS1;
												number ++;
												break;
											case 2:
												pos = Constant.ITEM_POS_DOFUS2;
												number ++;
												break;
											case 3:
												pos = Constant.ITEM_POS_DOFUS3;
												number ++;
												break;
											case 4:
												pos = Constant.ITEM_POS_DOFUS4;
												number ++;
												break;
											case 5:
												pos = Constant.ITEM_POS_DOFUS5;
												number ++;
												break;
											case 6:
												number = Constant.ITEM_POS_DOFUS6;
												break;
											}
										}
										ParseObject.Object_move(_perso, _out, 1, rapidStuff.getGuid(), pos, true); //On double pour les déséquipements autos
										if (_perso.isEquip()) { //C'est balow
											ParseObject.Object_move(_perso, _out, 1, rapidStuff.getGuid(), pos, false);
											_perso.setEquip(false);
										}
									}
								}
								break;
							} else {
								SocketManager.GAME_SEND_MESSAGE(_perso,"Erreur ! Nom incorrect: "+command.getName()+" equip [name]",Config.CONFIG_MOTD_COLOR);
						        break;
							}
						}
						
						else 
						{
							SocketManager.GAME_SEND_MESSAGE(_perso,"<b>Equipements rapides: </b>\n\n" +
					    			"<b>"+command.getName()+" create [name]</b> pour créer un nouveau stuff\n" +
					    			"<b>"+command.getName()+" remove [name]</b> pour supprimer un stuff\n"+
					    			"<b>"+command.getName()+" view</b> pour voir tous vos stuffs rapides disponbiles\n"+
					    			"<b>"+command.getName()+" equip [name]</b> pour équiper un stuff rapidement"
					    			,Config.CONFIG_MOTD_COLOR);
					        break;
						}
					case 34: //Affichage des points du compte
						int accountPoints = Util.loadPointsByAccount(_perso.get_compte());
						SocketManager.GAME_SEND_MESSAGE(_perso, "Votre compte contient "+accountPoints+ " points boutiques !", Config.CONFIG_MOTD_COLOR);
						break;
					case 35: //Job levelUp
						 String st;
					       int job = 0;
					       int item = 0;
					       try {
					        st = msg.substring(command.getName().length()+2, msg.length() - 1);
					       } catch (Exception e) {
					        SocketManager.GAME_SEND_MESSAGE(_perso,"<b>Liste(Faites .learn + Job):<br /></b> Cordomage,joaillomage,costumage,dague,epee,marteau,pelle,hache,arc,baguette,baton",Config.CONFIG_MOTD_COLOR);
					        return true;
					       }
					       
					       if (st.equalsIgnoreCase("cordomage")){
					    	  item = 7495;
					       	  job = 62;
					       }
					       else if (st.equalsIgnoreCase("joaillomage")){
					    	   item = 7493;
					       	   job = 63;
					       }
					       else if (st.equalsIgnoreCase("costumage")){
					    	   item = 7494;
					       	   job = 64;
					       }
					       else if (st.equalsIgnoreCase("dague")){
					    	   item = 1520;
					       	   job = 43;
					       }
					       else if (st.equalsIgnoreCase("epee")){
					    	   item = 1339;
					       	   job = 44;
					       }
					       else if (st.equalsIgnoreCase("marteau")){
					    	   item = 1561;
					       	   job = 45;
					       } 
					       else if (st.equalsIgnoreCase("pelle")){
					    	   item = 1560;
					       	   job = 46;
					       }
					       else if (st.equalsIgnoreCase("hache")){
					    	   item = 1562;
					       	   job = 47;
					       }
					       else if (st.equalsIgnoreCase("arc")){
					    	   item = 1563;
					       	   job = 48;
					       } 
					       else if (st.equalsIgnoreCase("baguette")){
					    	   item = 1564;
					       	   job = 49;
					       }
					       else if (st.equalsIgnoreCase("baton")){
					    	   item = 1565;
					       	   job = 50;
					       }
					       else {
					    	   SocketManager.GAME_SEND_MESSAGE(_perso, "Metier non reconnu, faites .learn pour avoir la liste", Config.CONFIG_MOTD_COLOR);
					    	   return true;
					       }
					       
						    _perso.learnJob(World.getMetier(job));
						    ObjTemplate a = World.getObjTemplate(item);
						    Objects objs = a.createNewItem(1, false, -1);
						    if(_perso.addObjet(objs, true))//Si le joueur n'avait pas d'item similaire
								World.addObjet(objs,true);
						    
						    StatsMetier SM = _perso.getMetierByID(job);
						    SM.addXp(_perso, 1000000);
						    SocketManager.GAME_SEND_MESSAGE(_perso, "Vous avez appris le métier avec succès et avez reçu l'arme de FM disponibles dans votre inventaire", Config.CONFIG_MOTD_COLOR);
							break;
					case 36: //Modifier la taille du personnage
						int size = Integer.parseInt(msg.substring(command.getName().length()+2, msg.length()-1));
						int lock = Integer.parseInt(args);
						if(size > lock)
							size = lock;
						_perso.set_size(size);
						SocketManager.GAME_SEND_ERASE_ON_MAP_TO_MAP(_perso.get_curCarte(), _perso.get_GUID());
						SocketManager.GAME_SEND_ADD_PLAYER_TO_MAP(_perso.get_curCarte(), _perso);
						break;
					case 37: //FmCac
						Objects object = _perso.getObjetByPos(Constant.ITEM_POS_ARME);
						int price = Integer.parseInt(args);
						
						if(_perso.get_kamas() < price) {
							SocketManager.GAME_SEND_MESSAGE(_perso, "Action impossible : vous avez moins de "+price+" k", Config.CONFIG_MOTD_COLOR);
							return true;
							
						} else if(_perso.get_fight() != null) {
							SocketManager.GAME_SEND_MESSAGE(_perso, "Action impossible : vous ne devez pas être en combat", Config.CONFIG_MOTD_COLOR);
							return true;
						
						} else if(object == null) {
							SocketManager.GAME_SEND_MESSAGE(_perso, "Action impossible : vous ne portez pas d'arme", Config.CONFIG_MOTD_COLOR);
							return true;
						}
			
						boolean containNeutre = false;
						
						for(SpellEffect effect : object.getEffects()) {
							if(effect.getEffectID() == 100 || effect.getEffectID() == 95)
								containNeutre = true;
						}
						if(!containNeutre) {
							SocketManager.GAME_SEND_MESSAGE(_perso, "Action impossible : votre arme n'a pas de dégats neutre", Config.CONFIG_MOTD_COLOR);
							return true;
						}
			
						String answer;
			
						try {
							answer = msg.substring(command.getName().length()+2, msg.length() - 1);
						} catch(Exception e) {
							SocketManager.GAME_SEND_MESSAGE(_perso, "Action impossible : vous n'avez pas spécifié l'élément (air, feu, terre, eau) qui remplacera les dégats/vols de vies neutres", Config.CONFIG_MOTD_COLOR);
							return true;
						}
			
						if(!answer.equalsIgnoreCase("air") && !answer.equalsIgnoreCase("terre") && !answer.equalsIgnoreCase("feu") && !answer.equalsIgnoreCase("eau")) {
							SocketManager.GAME_SEND_MESSAGE(_perso, "Action impossible : l'élément " + answer + " n'existe pas ! (dispo : air, feu, terre, eau)", Config.CONFIG_MOTD_COLOR);
							return true;
						}
			
						for(int i = 0; i < object.getEffects().size(); i++) {
							
							if(object.getEffects().get(i).getEffectID() == 100) {
								if(answer.equalsIgnoreCase("air"))
									object.getEffects().get(i).setEffectID(98);
								
								if(answer.equalsIgnoreCase("feu"))
									object.getEffects().get(i).setEffectID(99);
								
								if(answer.equalsIgnoreCase("terre"))
									object.getEffects().get(i).setEffectID(97);
								
								if(answer.equalsIgnoreCase("eau"))
									object.getEffects().get(i).setEffectID(96);
							}
				
							if(object.getEffects().get(i).getEffectID() == 95) {
								if(answer.equalsIgnoreCase("air"))
									object.getEffects().get(i).setEffectID(93);
								
								if(answer.equalsIgnoreCase("feu"))
									object.getEffects().get(i).setEffectID(94);
									
								if(answer.equalsIgnoreCase("terre"))
									object.getEffects().get(i).setEffectID(92);
								
								if(answer.equalsIgnoreCase("eau"))
									object.getEffects().get(i).setEffectID(91);
								
							}
						}
			
						long new_kamas = _perso.get_kamas() - price ;
						if(new_kamas < 0) new_kamas = 0;
						_perso.set_kamas(new_kamas);
			
						SocketManager.GAME_SEND_STATS_PACKET(_perso);
						SocketManager.GAME_SEND_MESSAGE(_perso, "Votre objet <b>" + object.getTemplate().getName() + "</b> a été forgemagé avec succès en " + answer, Config.CONFIG_MOTD_COLOR);
						SocketManager.GAME_SEND_MESSAGE(_perso, "Pensez à vous déconnecter pour voir les modifications apportés à votre arme !", Config.CONFIG_MOTD_COLOR);
						break;
					case 38: //Téléportation
						short mapID = (short)Integer.parseInt(args.split(",")[0]);
						int cellID = Integer.parseInt(args.split(",")[1]);
						_perso.teleport(mapID, cellID);
						break;
					case 39: //Type LevelUp des sorts
						String [] mySplit = args.split(",");
						int levelUp = Integer.parseInt(mySplit[0]) > 6 ? (6):(Integer.parseInt(mySplit[0]));
						boolean isFree = Boolean.parseBoolean(mySplit[1].toLowerCase());
						
						for(SortStats spell : _perso.getSorts())
						{
						  int curLevel = _perso.getSortStatBySortIfHas(spell.getSpellID()).getLevel();
						  if(curLevel != 6 || curLevel < levelUp)
						  {
							  while (curLevel < levelUp)
							  {
								  if (!isFree) {
									  if(_perso.get_spellPts()>=curLevel && World.getSort(spell.getSpellID()).getStatsByLevel(curLevel+1).getReqLevel() <= _perso.get_lvl())
									  {
										 if (_perso.learnSpell(spell.getSpellID(),curLevel+1,false,false)) {
											 _perso.set_spellPts(_perso.get_spellPts() - curLevel);
										 }
									  }
									  curLevel++;
								  } else {
									  if(World.getSort(spell.getSpellID()).getStatsByLevel(curLevel+1).getReqLevel() <= _perso.get_lvl())
										  _perso.learnSpell(spell.getSpellID(),curLevel+1,false,false);
									  curLevel++;
								  }
							  }
						   }
						}
						SocketManager.GAME_SEND_STATS_PACKET(_perso);
						SocketManager.GAME_SEND_SPELL_LIST(_perso);
						break;
					default:
						break;
					}
				}
				SQLManager.SAVE_PERSONNAGE(_perso, true);
				return true;
			} else {
				SocketManager.GAME_SEND_MESSAGE(_perso, "Commande non reconnue ou incomplète !", Config.CONFIG_MOTD_COLOR);
				return true;
			}
			
		}
		return false;
	}
}
