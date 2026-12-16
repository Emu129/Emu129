package org.icore.kernel;

import java.io.Console;
import java.sql.ResultSet;
import java.sql.SQLException;

import org.icore.client.Player;
import org.icore.common.Constant;
import org.icore.common.SQLManager;
import org.icore.common.SocketManager;
import org.icore.common.World;
import org.icore.game.GameServer.SaveThread;
import org.icore.kernel.Cmd.Color;
import org.icore.kernel.Cmd;
import org.icore.kernel.Config;

public class CmdAnalyzer implements Runnable{
	private Thread _t;
	Player _perso;

	public CmdAnalyzer() {
		
		this._t = new Thread(this);
		_t.setDaemon(true);
		_t.start();
	}
	
	@Override
	public void run() {
		while (Config.isRunning){
			Console console = System.console();
		    String command = console.readLine();
		    try{
		    evalCommand(command);
		    }catch(Exception e){}
		    finally {
		    	try {
					Thread.sleep(1000);
				} catch (InterruptedException e) {}
		    }
		}
	}
	public void evalCommand(String command)
	{
		String[] args = command.split(" ");
		String fct =args[0].toUpperCase();
		if(fct.equals("SAVE"))
		{
			Thread t = new Thread(new SaveThread());
			t.start();
		} else if(fct.equals("EXIT")) {
			
			SQLManager.LOAD_ACTION();
			System.exit(0);
			
		} else if(fct.equals("STAFF")) {
			
	      	  try{
	      		 
	      		sendInfo("------------ Staff en ligne ----------------");
	      		ResultSet RS = SQLManager.executeQuery("SELECT pseudo from accounts WHERE logged = '1' AND level > '0';", Config.DB_NAME);
	      		while (RS.next()) {
	      			sendInfo("- "+RS.getString("pseudo"));
	 		    }
	     		RS.getStatement().close();
	    		RS.close();
	    		
	    		sendInfo("----------------------------------------");
	      	  } catch(SQLException e){ e.printStackTrace();}
	      	  
		} else if(fct.equals("TOOGLE_DEBUG")) {
			
			Config.CONFIG_DEBUG = !Config.CONFIG_DEBUG;
			Config.SMALL_DEBUG = Config.CONFIG_DEBUG;
			if(Config.CONFIG_DEBUG)
			{
				sendInfo("Debug active !");
			}else
			{
				sendInfo("Debug desactive !");
			}
			
		} else if(fct.equals("TOOGLE_SMALL")) {
			
			Config.SMALL_DEBUG = !Config.SMALL_DEBUG;
			if(Config.SMALL_DEBUG)
			{
				sendInfo("SmallDebug active !");
			}else
			{
				sendInfo("SmallDebug desactive !");
			}
			
		} else if(fct.equals("TOOGLE_LOG")) {
			
			Config.canLog = !Config.canLog;
			if(Config.canLog) {
				sendInfo("Log active !");
			}else {
				sendInfo("Log desactive !");
			}
		} else if(fct.equalsIgnoreCase("ANNOUNCE")) {	
			String announce = command.substring(9);
			String PrefixConsole = "<b>Serveur</b> : ";
			SocketManager.GAME_SEND_MESSAGE_TO_ALL(PrefixConsole+announce, Config.CONFIG_MOTD_COLOR);
			sendEcho("<Announce:> "+announce);
		} else if(fct.equals("CLS")) {
			
			Main.reiCoreStarted();
			
		} else if(fct.equals("KICK")) {
		
			Player perso = _perso;
			String name = null;
			try {
				name = command.substring(5);
			} catch(Exception e){};
			perso = World.getPersoByName(name);
			if(perso == null) {
				String mess = "Le personnage n'existe pas.";
				sendEcho(mess);
				return;
			}
			if(perso.isOnline()) {
				perso.get_compte().getGameThread().kick();
				String mess = "Vous avez kick "+perso.get_name();
				sendEcho(mess);
			} else {
				String mess = "Le personnage "+perso.get_name()+" n'est pas connecte";
				sendEcho(mess);
			}
			
		} else if(fct.equals("RELOADSERV")) {
			
			sendEcho("Rechargement de la configuration");
			Config.loadConfiguration();
            sendEcho("Rechargement des données en cours...");
			SQLManager.LOAD_ITEMS_FULL();
			sendEcho("Chargement des items : Ok");
			SQLManager.LOAD_MOB_TEMPLATE();
			sendEcho("Chargement des mobs : Ok");
			SQLManager.LOAD_NPC_TEMPLATE();
			SQLManager.LOAD_NPC_QUESTIONS();
			SQLManager.LOAD_NPC_ANSWERS();
			sendEcho("Chargement des NPC complets : Ok");
			SQLManager.LOAD_COMPTES();
			sendEcho("Chargement des comptes : Ok");
			SQLManager.LOAD_MOUNTPARKS();
			SQLManager.LOAD_MOUNTS();
			sendEcho("Chargement des montures et enclos : Ok");
			SQLManager.LOAD_TRIGGERS();
			sendEcho("Chargement des triggers : Ok");
			SQLManager.LOAD_OBJ_TEMPLATE();
			SQLManager.LOAD_ITEM_ACTIONS();
			sendEcho("Chargement des item actions : Ok");
			SQLManager.LOAD_SORTS();
			sendEcho("Chargement des sorts : Ok");
			sendEcho("Chargement des données terminée, Good :)");
				
		} else if(fct.equals("?")||command.equals("HELP")) {
			
			sendInfo("------------Commandes:------------");
			sendInfo("- SAVE pour sauvegarder le serveur.");
			sendInfo("- EXIT pour fermer le serveur.");
			sendInfo("- TOOGLE_DEBUG pour activer/desactiver le mode debug.");
			sendInfo("- TOOGLE_SMALL pour actier/desactiver le mode debug 2.");
			sendInfo("- TOOGLE_LOG pour activer/desactiver le systeme de logs");
			sendInfo("- INFOS pour afficher les informations comme en jeu.");
			sendInfo("- STAFF lister les membres du staff co.");
			sendInfo("- ANNOUNCE pour envoyer un message aux joueurs.");
			sendInfo("- KICK [Pseudo] pour kicker le joueur.");
			sendInfo("- RELOADSERV pour reload le serveur.");
			sendInfo("- CLS pour effacer le contenu de la console");
			sendInfo("- Touches CTRL+C pour stop le serveur.");
			sendInfo("- HELP ou ? pour afficher cette liste.");
			sendInfo("----------------------------------");
			
		} else if(fct.equals("INFOS")) {
			
			long uptime = System.currentTimeMillis() - Config.gameServer.getStartTime();
			int jour = (int) (uptime/(1000*3600*24));
			uptime %= (1000*3600*24);
			int hour = (int) (uptime/(1000*3600));
			uptime %= (1000*3600);
			int min = (int) (uptime/(1000*60));
			uptime %= (1000*60);
			int sec = (int) (uptime/(1000));
			
			String mess =		"iCore "+Constant.versionE+" - Dofus 1.29 Core\n"
					+			"Uptime: "+jour+"d "+hour+"h "+min+"m "+sec+"s\n"
					+			"Joueurs En Ligne: "+Config.gameServer.getPlayerNumber()+"\n"
					+			"Record de Connexions: "+Config.gameServer.getMaxPlayer()+"\n";		
			sendInfo(mess);
			
		} else if(fct.equals("ECHO")) {
			try{
				String message = command.substring(5);
				sendEcho(message);
			}catch(Exception e) {}
			
		} else {
			
			sendError("Commande non reconnue ou incomplete.");
			
		}
	}

	public static void sendInfo(String msg)
	{
		Cmd.println(msg, Color.GREEN);
	}
	public static void sendError(String msg)
	{
		Cmd.println(msg, Color.RED);
	}
	public static void send(String msg)
	{
		Cmd.println(msg);
	}
	public static void sendDebug(String msg)
	{
		if(Config.CONFIG_DEBUG) Cmd.println(msg, Color.YELLOW);
	}
	public static void sendEcho(String msg)
	{
		Cmd.println(msg, Color.BLUE);
	}
	
}
