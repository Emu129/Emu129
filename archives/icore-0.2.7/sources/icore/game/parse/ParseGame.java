package org.icore.game.parse;

import java.util.concurrent.atomic.AtomicReference;

import org.icore.client.Player;
import org.icore.common.Constant;
import org.icore.common.CryptManager;
import org.icore.common.Pathfinding;
import org.icore.common.SocketManager;
import org.icore.common.World;
import org.icore.fight.Fight;
import org.icore.fight.Fight.Fighter;
import org.icore.fight.extending.Collector;
import org.icore.fight.extending.Prism;
import org.icore.fight.extending.Stalk;
import org.icore.fight.extending.Stalk.Traque;
import org.icore.game.GameServer;
import org.icore.game.GameThread;
import org.icore.game.GameThread.GameAction;
import org.icore.kernel.Config;
import org.icore.kernel.Main;
import org.icore.object.House;
import org.icore.object.Gmap;
import org.icore.object.Gmap.Case;
import org.icore.object.spell.Spell.SortStats;

public class ParseGame {

	public static void parseGamePacket(String packet, Player _perso)
	{
		switch(packet.charAt(1))
		{
			case 'A':
				if(_perso == null)
					return;
				parseGameActionPacket(packet, _perso);
			break;
			case 'C':
				if(_perso == null)
					return;
				_perso.sendGameCreate();
			break;
			case 'd': // demande de reciblage challenge
				Game_on_Gdi_packet(packet, _perso);
			case 'f':
				Game_on_showCase(packet, _perso);
			break;
			case 'I':
				Game_on_GI_packet(_perso);
			break;
			case 'K':
				Game_on_GK_packet(packet, _perso);
			break;
			case 'P'://PvP Toogle
				_perso.toggleWings(packet.charAt(2));
			break;
			case 'p':
				Game_on_ChangePlace_packet(packet, _perso);
			break;
			case 'Q':
				Game_onLeftFight(packet, _perso);
			break;
			case 'R':
				Game_on_Ready(packet, _perso);
			break;
			case 't':
				if(_perso.get_fight() == null)return;
				_perso.get_fight().playerPass(_perso);
			break;
		}
	}

	
	public static void Game_onLeftFight(String packet, Player _perso)
	{
		int targetID = -1;
		if(!packet.substring(2).isEmpty())
		{
			try
			{
				targetID = Integer.parseInt(packet.substring(2));
			}catch(Exception e){};
		}
		if(_perso.get_fight() == null)return;
		if(targetID > 0)//Expulsion d'un joueurs autre que soi-meme
		{
			if(_perso.getArena() == 1 || _perso.getKolizeum() == 1){
	    		SocketManager.GAME_SEND_MESSAGE(_perso, "Impossible d'expulser un joueur en arène !", Config.CONFIG_MOTD_COLOR);
	    		return;
	    	}
			Player target = World.getPersonnage(targetID);
			//On ne quitte pas un joueur qui : est null, ne combat pas, n'est pas de ça team.
			if(target == null || target.get_fight() == null || target.get_fight().getTeamID(target.get_GUID()) != _perso.get_fight().getTeamID(_perso.get_GUID()))return;
			_perso.get_fight().leftFight(_perso, target, false);
			
		}else
		{
			if(_perso.getArena() == 1 || _perso.getKolizeum() == 1){
	    		SocketManager.GAME_SEND_MESSAGE(_perso, "Impossible d'habandonner un match en arène !", Config.CONFIG_MOTD_COLOR);
	    		return;
	    	}
			_perso.get_fight().leftFight(_perso, null, false);
		}
	}

	public static void Game_on_showCase(String packet, Player _perso)
	{
		if(_perso == null)return;
		if(_perso.get_fight() == null)return;
		if(_perso.get_fight().get_state() != Constant.FIGHT_STATE_ACTIVE)return;
		int cellID = -1;
		try
		{
			cellID = Integer.parseInt(packet.substring(2));
		}catch(Exception e){};
		if(cellID == -1)return;
		_perso.get_fight().showCaseToTeam(_perso.get_GUID(),cellID);
	}

	public static void Game_on_Ready(String packet, Player _perso)
	{
		if(_perso.get_fight() == null)return;
		if(_perso.get_fight().get_state() != Constant.FIGHT_STATE_PLACE)return;
		_perso.set_ready(packet.substring(2).equalsIgnoreCase("1"));
		_perso.get_fight().verifIfAllReady();
		SocketManager.GAME_SEND_FIGHT_PLAYER_READY_TO_FIGHT(_perso.get_fight(),3,_perso.get_GUID(),packet.substring(2).equalsIgnoreCase("1"));
	}
	
	public static void Game_on_ChangePlace_packet(String packet, Player _perso)
	{
		if(_perso.get_fight() == null)return;
		try
		{
			int cell = Integer.parseInt(packet.substring(2));
			_perso.get_fight().changePlace( _perso, cell);
		}catch(NumberFormatException e){return;};
	}
	
	public static void Game_on_Gdi_packet(String packet, Player _perso)
	{
		int chalID = 0;
		chalID = Integer.parseInt(packet.split("i")[1]);
		if(chalID != 0 && _perso.get_fight() != null) {
			 Fight fight = _perso.get_fight();
			 if(fight.get_challenges().containsKey(chalID))
				 fight.get_challenges().get(chalID).show_cibleToPerso(_perso);
		}
			
	}

	public static void Game_on_GK_packet(String packet, Player _perso)
	{	
		int GameActionId = -1;
		String[] infos = packet.substring(3).split("\\|");
		try {
			GameActionId = Integer.parseInt(infos[0]);
		} catch (Exception e) {
			return;
		}
		;
		if (GameActionId == -1) {
			return;
		}
		GameAction GA = _perso.get_compte().getGameThread().get_actions().get(GameActionId);
		if (GA == null) {
			return;
		}
		boolean isOk = packet.charAt(2) == 'K';

		switch (GA._actionID) {
			case 1://Deplacement
				if (isOk) {
					//Hors Combat
					if (_perso.get_fight() == null) {
						_perso.get_curCell().removePlayer(_perso.get_GUID());
						SocketManager.GAME_SEND_BN(_perso.get_compte().getGameThread().get_out());
						String path = GA._args;
						//On prend la case ciblï¿½e
						Case nextCell = _perso.get_curCarte().getCase(CryptManager.cellCode_To_ID(path.substring(path.length() - 2)));
						Case targetCell = _perso.get_curCarte().getCase(CryptManager.cellCode_To_ID(GA._packet.substring(GA._packet.length() - 2)));
						if (nextCell == null) {
							nextCell = _perso.get_curCell();
						}
						if (targetCell == null) {
							targetCell = _perso.get_curCell();
						}
						//On dï¿½finie la case et on ajoute le personnage sur la case
						_perso.set_curCell(nextCell);
						_perso.set_orientation(CryptManager.getIntByHashedValue(path.charAt(path.length() - 3)));
						_perso.get_curCell().addPerso(_perso);
                        if(!_perso._isGhosts) _perso.set_away(false);
						if (targetCell.getObject() != null) {
							//Si c'est une "borne" comme Emotes, ou Crï¿½ation guilde
							if (targetCell.getObject().getID() == 1324) {
								Constant.applyPlotIOAction(_perso, _perso.get_curCarte().get_id(), targetCell.getID());
							}
                                                        //Statues phoenix
							else if(targetCell.getObject().getID() == 542)
							{
								if(_perso._isGhosts) _perso.set_Alive();
							}
						}
						_perso.get_curCarte().onPlayerArriveOnCell(_perso, _perso.get_curCell().getID());
					} else//En combat
					{
						_perso.get_fight().onGK(_perso);
						return;
					}

				} else {
					//Si le joueur s'arrete sur une case
					int newCellID = -1;
					try {
						newCellID = Integer.parseInt(infos[1]);
					} catch (Exception e) {
						return;
					}
					;
					if (newCellID == -1) {
						return;
					}
					String path = GA._args;
					_perso.get_curCell().removePlayer(_perso.get_GUID());
					_perso.set_curCell(_perso.get_curCarte().getCase(newCellID));
					_perso.set_orientation(CryptManager.getIntByHashedValue(path.charAt(path.length() - 3)));
					_perso.get_curCell().addPerso(_perso);
					SocketManager.GAME_SEND_BN(_perso.get_compte().getGameThread().get_out());
				}
				break;

			case 500://Action Sur Map
				_perso.finishActionOnCell(GA);
				break;

		}
		_perso.get_compte().getGameThread().removeAction(GA);
	}
	public static void Game_on_GI_packet(Player _perso)
	  {
		Gmap map = _perso.get_curCarte();
		GameThread gt = _perso.get_compte().getGameThread();
	    int debug = 0;
		

	    try
	    {
			if(_perso.get_fight() != null)
			{
				//Only percepteur
				SocketManager.GAME_SEND_MAP_GMS_PACKETS(_perso.get_curCarte(), _perso);
				SocketManager.GAME_SEND_GDK_PACKET(gt.get_out());
				return;
			}
		  ;
	      SocketManager.GAME_SEND_Rp_PACKET(gt.getPerso(), gt.getPerso().get_curCarte().getMountPark()); debug++;

	      House.LoadHouse(gt.getPerso(), gt.getPerso().get_curCarte().get_id()); debug++;

	      SocketManager.GAME_SEND_MAP_GMS_PACKETS(gt.getPerso().get_curCarte(), gt.getPerso()); debug++;
	      SocketManager.GAME_SEND_MAP_MOBS_GMS_PACKETS(gt.getPerso().get_compte().getGameThread().get_out(), gt.getPerso().get_curCarte()); debug++;
	      SocketManager.GAME_SEND_MAP_NPCS_GMS_PACKETS(gt.get_out(), gt.getPerso().get_curCarte()); debug++;
	      SocketManager.GAME_SEND_MAP_PERCO_GMS_PACKETS(gt.get_out(), gt.getPerso().get_curCarte()); debug++;

	      SocketManager.GAME_SEND_MAP_OBJECTS_GDS_PACKETS(gt.get_out(), gt.getPerso().get_curCarte()); debug++;
	      SocketManager.GAME_SEND_GDK_PACKET(gt.get_out()); debug++;
	      SocketManager.GAME_SEND_MAP_FIGHT_COUNT(gt.get_out(), gt.getPerso().get_curCarte()); debug++;
		  SocketManager.GAME_SEND_MERCHANT_LIST(_perso, _perso.get_curCarte().get_id()); debug++;
		  SocketManager.SEND_GM_PRISME_TO_MAP(gt.get_out(), map); debug++;
	      Fight.FightStateAddFlag(gt.getPerso().get_curCarte(), gt.getPerso()); debug++;

	      gt.getPerso().get_curCarte().sendFloorItems(gt.getPerso()); debug++;
	    }
	    catch (Exception e)
	    {
	      SocketManager.send(gt.getPerso(), "cC+i");
	      Main.printDebug("Erreur GI numéro: " + debug);
	    }
	  }

	public static void parseGameActionPacket(String packet, Player _perso)
	{
		int actionID;
		try
		{
			actionID = Integer.parseInt(packet.substring(2,5));
		}catch(NumberFormatException e){return;};
		
		int nextGameActionID = 0;
		if(_perso.get_compte().getGameThread().get_actions().size() > 0)
		{
			//On prend le plus haut GameActionID + 1
			nextGameActionID = (Integer)(_perso.get_compte().getGameThread().get_actions().keySet().toArray()[_perso.get_compte().getGameThread().get_actions().size()-1])+1;
		}
		GameAction GA = new GameAction(nextGameActionID,actionID,packet);
		
		switch(actionID)
		{
			case 1://Deplacement
				game_parseDeplacementPacket(GA, _perso);
			break;
			
			case 300://Sort
				game_tryCastSpell(packet, _perso);
			break;
			
			case 303://Attaque CaC
				game_tryCac(packet, _perso);
			break;
			
			case 500://Action Sur Map
				game_action(GA, _perso);
			break;
			
			case 512: //Prismes
				if (_perso.get_align() == Constant.ALIGNEMENT_NEUTRE) 
					return;
				_perso.openPrismeMenu();
			break;
			
			case 507://Panneau intérieur de la maison
				house_action(packet, _perso);
			break;
			
			case 618://Mariage oui
				_perso.setisOK(Integer.parseInt(packet.substring(5,6)));
				SocketManager.GAME_SEND_cMK_PACKET_TO_MAP(_perso.get_curCarte(), "", _perso.get_GUID(), _perso.get_name(), "Oui");
				if(World.getMarried(0).getisOK() > 0 && World.getMarried(1).getisOK() > 0)
				{
					World.Wedding(World.getMarried(0), World.getMarried(1), 1);
				}
				if(World.getMarried(0) != null && World.getMarried(1) != null)
				{
					World.PriestRequest((World.getMarried(0)==_perso?World.getMarried(1):World.getMarried(0)), (World.getMarried(0)==_perso?World.getMarried(1).get_curCarte():World.getMarried(0).get_curCarte()), _perso.get_isTalkingWith());
				}
			break;
			case 619://Mariage non
				_perso.setisOK(0);
				SocketManager.GAME_SEND_cMK_PACKET_TO_MAP(_perso.get_curCarte(), "", _perso.get_GUID(), _perso.get_name(), "Non");
				World.Wedding(World.getMarried(0), World.getMarried(1), 0);
			break;
			
			case 900://Demande Defie
				game_ask_duel(packet, _perso);
			break;
			case 901://Accepter Defie
				game_accept_duel(packet, _perso);
			break;
			case 902://Refus/Anuler Defie
				game_cancel_duel(packet, _perso);
			break;
			case 903://Rejoindre combat
				game_join_fight(packet, _perso);
			break;
			case 906://Agresser
				game_aggro(packet, _perso);
			break;
			case 909://Perco
				game_perco(packet, _perso);
			break;
			case 912:// Attaquer prisme
				if (_perso.get_align() == Constant.ALIGNEMENT_NEUTRE) 
					return;
				Game_attaque_prisme(packet, _perso);
			break;
		}	
	}
	
	public static void Game_attaque_prisme(String packet, Player _perso) {
		try {
			if (_perso == null)
				return;
			if (_perso.get_fight() != null)
				return;
			if (_perso.get_isTalkingWith() != 0 || _perso.get_isTradingWith() != 0 || _perso.getCurJobAction() != null) {
				return;
			}
			if (_perso.get_align() == Constant.ALIGNEMENT_NEUTRE) 
				return;
			int id = Integer.parseInt(packet.substring(5));
			Prism Prisme = World.getPrisme(id);
			if ( (Prisme.getInFight() == 0 || Prisme.getInFight() == -2))
				return;
			SocketManager.SEND_GA_Action_ALL_MAPS(_perso.get_curCarte(), "", 909, _perso.get_GUID() + "", id + "");
			_perso.get_curCarte().iniciarFightVSPrisme(_perso, Prisme);
			
		} catch (Exception e) {}
	}
	public static void house_action(String packet, Player _perso)
	{
		int actionID = Integer.parseInt(packet.substring(5));
		House h = _perso.getInHouse();
		if(h == null) return;
		switch(actionID)
		{
			case 81://Vérouiller maison
				h.Lock(_perso);
			break;
			case 97://Acheter maison
				h.BuyIt(_perso);
			break;
			case 98://Vendre
			case 108://Modifier prix de vente
				h.SellIt(_perso);
			break;
		}
	}
	
	
	public static void game_perco(String packet, Player _perso)
	{
		try
		{
			if(_perso == null)return;
			if(_perso.get_fight() != null)return;
			if(_perso.get_isTalkingWith() != 0 ||
			   _perso.get_isTradingWith() != 0 ||
			   _perso.getCurJobAction() != null ||
			   _perso.get_curExchange() != null ||
			   _perso.is_away())
					{
						return;
					}
			int id = Integer.parseInt(packet.substring(5));
			Collector target = World.getPerco(id);
			if(target == null || target.get_inFight() > 0) return;
			if(target.get_Exchange())
			{
				Player p = World.getPersonnage(target.getExchangeWith());
				if(p != null && p.isOnline() && p.get_isOnPercepteurID() == id)
				{
					SocketManager.GAME_SEND_Im_PACKET(_perso, "1180");
					return;
				}
				else
				{
					target.set_Exchange(false);
					target.setExchangeWith(-1);
				}
			}
			SocketManager.GAME_SEND_GA_PACKET_TO_MAP(_perso.get_curCarte(),"", 909, _perso.get_GUID()+"", id+"");
			_perso.get_curCarte().startFigthVersusPercepteur(_perso, target);
		}catch(Exception e){};
	}
	
	public static synchronized void game_aggro(String packet, Player _perso)
	{
		try
		{
			int id = Integer.parseInt(packet.substring(5));
			Player target = World.getPersonnage(id);
			if(_perso == null)return;
			if(_perso.get_fight() != null || target.get_fight() != null)return; //Return / Skryn
			if(target == null || !target.isOnline() || target.get_fight() != null
			|| target.get_curCarte().get_id() != _perso.get_curCarte().get_id()
			|| target.get_align() == _perso.get_align()
			|| _perso.get_curCarte().get_placesStr().equalsIgnoreCase("|")
			|| !target.canAggro())
				return;
			if(World.isRestrictedMap(_perso.get_curCarte().get_id()))
			{
				Traque traque = Stalk.getTraqueByOwner(_perso);
				if(traque == null || traque.getTarget() != target.get_GUID())
				{
					SocketManager.GAME_SEND_MESSAGE(_perso, "Vous ne pouvez pas agresser d'autre joueurs sur cette map.", "A00000");
					return;
				}
			}
			
			if(target.get_align() == 0) 
			{
				_perso.setDeshonor(_perso.getDeshonor()+1);
				SocketManager.GAME_SEND_Im_PACKET(_perso, "084;1");
			}
			_perso.toggleWings('+');
			SocketManager.GAME_SEND_GA_PACKET_TO_MAP(_perso.get_curCarte(),"", 906, _perso.get_GUID()+"", id+"");
			_perso.get_curCarte().newFight(_perso, target, Constant.FIGHT_TYPE_AGRESSION);
		}catch(Exception e){};
	}

	public static void game_action(GameAction GA, Player _perso)
	{
		String packet = GA._packet.substring(5);
		int cellID = -1;
		int actionID = -1;
		
		try
		{
			cellID = Integer.parseInt(packet.split(";")[0]);
			actionID = Integer.parseInt(packet.split(";")[1]);
		}catch(Exception e){}
		//Si packet invalide, ou cellule introuvable
		if(cellID == -1 || actionID == -1 || _perso == null || _perso.get_curCarte() == null ||
				_perso.get_curCarte().getCase(cellID) == null)
			return;
		GA._args = cellID+";"+actionID;
		_perso.get_compte().getGameThread().addAction(GA);
		_perso.startActionOnCell(GA);
	}

	public static synchronized void game_tryCac(String packet, Player _perso)
	{
		try
		{
			if(_perso.get_fight() ==null)return;
			int cellID = -1;
			try
			{
				cellID = Integer.parseInt(packet.substring(5));
			}catch(Exception e){return;};
			
			_perso.get_fight().tryCaC(_perso,cellID);
		}catch(Exception e){};
	}

	public static synchronized void game_tryCastSpell(String packet, Player _perso)
	{
		try
		{
			String[] splt = packet.split(";");
			int spellID = Integer.parseInt(splt[0].substring(5));
			int caseID = Integer.parseInt(splt[1]);
			if(_perso.get_fight() != null)
			{
				SortStats SS = _perso.getSortStatBySortIfHas(spellID);
				if(SS == null)return;
				_perso.get_fight().tryCastSpell(_perso.get_fight().getFighterByPerso(_perso),SS,caseID);
			}
		}catch(NumberFormatException e){return;};
	}

	public static void game_join_fight(String packet, Player _perso)
	{
		if(_perso.get_fight() != null)
            return;
		
		String[] infos = packet.substring(5).split(";");
		if(infos.length == 1)
		{
			try
			{
				Fight F = _perso.get_curCarte().getFight(Integer.parseInt(infos[0]));
				F.joinAsSpect(_perso);
			
			}catch(Exception e){return;};
		}else
		{
			try
			{
				int guid = Integer.parseInt(infos[1]);
				if(_perso.is_away())
				{
					SocketManager.GAME_SEND_GA903_ERROR_PACKET(_perso.get_compte().getGameThread().get_out(),'o',guid);
					return;
				}
				if(World.getPersonnage(guid) == null)return;
				World.getPersonnage(guid).get_fight().joinFight(_perso,guid);
				
			}catch(Exception e){return;};
		}
	}

	public static void game_accept_duel(String packet, Player _perso)
	{
		int guid = -1;
		try{guid = Integer.parseInt(packet.substring(5));}catch(NumberFormatException e){return;};
		if(_perso.get_duelID() != guid || _perso.get_duelID() == -1)return;
		SocketManager.GAME_SEND_MAP_START_DUEL_TO_MAP(_perso.get_curCarte(),_perso.get_duelID(),_perso.get_GUID());
		
		Fight fight = _perso.get_curCarte().newFight(World.getPersonnage(_perso.get_duelID()),_perso,Constant.FIGHT_TYPE_CHALLENGE);
		_perso.set_fight(fight);
		World.getPersonnage(_perso.get_duelID()).set_fight(fight);
		
	}

	public static void game_cancel_duel(String packet, Player _perso)
	{
		try
		{
			if(_perso.get_duelID() == -1)return;
			SocketManager.GAME_SEND_CANCEL_DUEL_TO_MAP(_perso.get_curCarte(),_perso.get_duelID(),_perso.get_GUID());
			World.getPersonnage(_perso.get_duelID()).set_away(false);
			World.getPersonnage(_perso.get_duelID()).set_duelID(-1);
			_perso.set_away(false);
			_perso.set_duelID(-1);	
		}catch(NumberFormatException e){return;};
	}

	public static void game_ask_duel(String packet, Player _perso)
	{
		if(_perso.get_curCarte().get_placesStr().equalsIgnoreCase("|"))
		{
			SocketManager.GAME_SEND_DUEL_Y_AWAY(_perso.get_compte().getGameThread().get_out(), _perso.get_GUID());
			return;
		}
		try
		{
			int guid = Integer.parseInt(packet.substring(5));
			if(_perso.is_away() || _perso.get_fight() != null){SocketManager.GAME_SEND_DUEL_Y_AWAY(_perso.get_compte().getGameThread().get_out(), _perso.get_GUID());return;}
			Player Target = World.getPersonnage(guid);
			if(Target == null) return;
			if(Target.is_away() || Target.get_fight() != null || Target.get_curCarte().get_id() != _perso.get_curCarte().get_id()){SocketManager.GAME_SEND_DUEL_E_AWAY(_perso.get_compte().getGameThread().get_out(), _perso.get_GUID());return;}
			
			_perso.set_duelID(guid);
			_perso.set_away(true);
			World.getPersonnage(guid).set_duelID(_perso.get_GUID());
			World.getPersonnage(guid).set_away(true);
			SocketManager.GAME_SEND_MAP_NEW_DUEL_TO_MAP(_perso.get_curCarte(),_perso.get_GUID(),guid);
		}catch(NumberFormatException e){return;}
	}

	public static synchronized void game_parseDeplacementPacket(GameAction GA, Player _perso)
	{
		String path = GA._packet.substring(5);
		GameThread gt = _perso.get_compte().getGameThread();
		if(_perso.get_fight() == null)
		{
			if(_perso.getPodUsed() > _perso.getMaxPod())
			{
				SocketManager.GAME_SEND_Im_PACKET(_perso, "112");
				SocketManager.GAME_SEND_GA_PACKET(gt.get_out(), "", "0", "", "");
				gt.removeAction(GA);
				return;
			}
			AtomicReference<String> pathRef = new AtomicReference<String>(path);
			int result = Pathfinding.isValidPath(_perso.get_curCarte(),_perso.get_curCell().getID(),pathRef, null);
			
			//Si déplacement inutile
			if(result == 0)
			{
				SocketManager.GAME_SEND_GA_PACKET(gt.get_out(), "", "0", "", "");
				gt.removeAction(GA);
				return;
			}
			if(result != -1000 && result < 0)result = -result;
			
			//On prend en compte le nouveau path
			path = pathRef.get();
			//Si le path est invalide
			if(result == -1000)
			{
				GameServer.addToLog(_perso.get_name()+"("+_perso.get_GUID()+") Tentative de  deplacement avec un path invalide");
				path = CryptManager.getHashedValueByInt(_perso.get_orientation())+CryptManager.cellID_To_Code(_perso.get_curCell().getID());	
			}
			//On sauvegarde le path dans la variable
			GA._args = path;
			
			SocketManager.GAME_SEND_GA_PACKET_TO_MAP(_perso.get_curCarte(), ""+GA._id, 1, _perso.get_GUID()+"", "a"+CryptManager.cellID_To_Code(_perso.get_curCell().getID())+path);
			gt.addAction(GA);
			if(_perso.isSitted())_perso.setSitted(false);
			_perso.set_away(true);
		}else
		{
			Fighter F = _perso.get_fight().getFighterByPerso(_perso);
			if(F == null)return;
			GA._args = path;
			_perso.get_fight().fighterDeplace(F,GA);
		}
	}
	
}
