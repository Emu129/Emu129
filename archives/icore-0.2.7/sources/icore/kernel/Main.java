package org.icore.kernel;

import java.io.IOException;
import java.net.InetAddress;
import java.util.Calendar;

import org.icore.common.Constant;
import org.icore.common.SQLManager;
import org.icore.common.SendManager;
import org.icore.common.SocketManager;
import org.icore.common.World;
import org.icore.game.GameServer;
import org.icore.kernel.Cmd.Color;
import org.icore.realm.RealmServer;

public class Main {
	
	public static void main(String[] args)
	{
		
		Runtime.getRuntime().addShutdownHook(new Thread()
		{
			public void run()
			{
				closeServers();
			}
		}
		);
		
		Config.THREAD_GAME = new ThreadGroup(Thread.currentThread().getThreadGroup(), "GameThread");
		Config.THREAD_REALM = new ThreadGroup(Thread.currentThread().getThreadGroup(), "RealmThread");
		Config.THREAD_IA = new ThreadGroup(Thread.currentThread().getThreadGroup(), "IaThread");
		Config.THREAD_SAVE = new ThreadGroup(Thread.currentThread().getThreadGroup(), "SaveThread");
		Config.THREAD_GAME_SEND = new ThreadGroup(Thread.currentThread().getThreadGroup(), "GameThreadSend");
		
		long startTime = 0L;
		startTime = System.currentTimeMillis();
		Cmd.clear();
	        
		Cmd.setTitle("iCore > Release "+Constant.versionE+" - Loading in progress...");
			
		System.out.println("---------------------------------------\n");
		Cmd.println("iCore stating ! Please waiting...\n", Color.RED);
		System.out.println("---------------------------------------\n");
		
		if (Config.SMALL_DEBUG)
			System.out.println("Loading configuration :");
		Config.loadConfiguration();
		Config.isInit = true;
		if (Config.SMALL_DEBUG) {
			System.out.println("Configuration Ok !");
			System.out.println("Connecting Database :");
		}
		if(SQLManager.setUpConnexion()) { if (Config.SMALL_DEBUG) System.out.println("Connected !"); }
		else
		{
			Cmd.print("Disable DB connexion ! Please check available user and password !\n", Color.RED);
			try {
				Thread.sleep(2000);
			} catch (InterruptedException e) {
				e.printStackTrace();
			}
			closeServers();
			System.exit(0);
		}
		if (!Config.SMALL_DEBUG) 
			Cmd.print("Loading the GameServer");
		
		if (Config.SMALL_DEBUG)
			System.out.println("Creating World :");
		startTime = System.currentTimeMillis();
		World.createWorld();
		Config.isRunning = true;
		String Ip = "";
		try
		{
			Ip = InetAddress.getLocalHost().getHostAddress();
		}catch(Exception e)
		{
			System.out.println(e.getMessage());
			try {
				Thread.sleep(10000);
			} catch (InterruptedException e1) {}
			System.exit(1);
		}
		Ip = Config.IP;
		Config.gameServer = new GameServer(Ip);
		Config.realmServer = new RealmServer();
		if(Config.CONFIG_USE_IP)
		if(Config.CONFIG_SOCKET_USE_COMPACT_DATA)
		{
			SendManager.FlushTimer().start();
		}
		Config.Time = ((System.currentTimeMillis() - startTime) / 1000) + "s ("+(System.currentTimeMillis() - startTime)+" ms)";
		listThreads(false);
		oniCoreStarted();
		refreshTitle();
		new CmdAnalyzer();
	}
	
	public static void closeServers()
	{
		System.out.println("Arret du serveur demande ...");
		if(Config.isRunning)
		{
			try
			{
				Config.isRunning = false;
				Config.gameServer.kickAll();
			}
			catch(Exception e){e.printStackTrace();}
			World.saveAll(null);
			SQLManager.closeCons();
		}
		System.out.println("Arret du serveur: OK");
		Config.isRunning = false;
	}

	public static void addToDebug(String str)
	{
		if(!Config.canLog)return;
		String date = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)+":"+Calendar.getInstance().get(+Calendar.MINUTE)+":"+Calendar.getInstance().get(Calendar.SECOND);
		try {
			Log.Log_Debug.write("["+date+"] "+str);
			Log.Log_Debug.newLine();
			Log.Log_Debug.flush();
		} catch (IOException e) {}
	}

	public static String makeHeader()
	{
		StringBuilder mess = new StringBuilder();
		mess.append("  <b>ManEmu</b>\n");
		return mess.toString();
	}
	
	public static void listThreads(boolean isError)
	{
		addToDebug("\nListage des threads");
		if(isError)
			SocketManager.GAME_SEND_cMK_PACKET_TO_ADMIN("@", 0, "Thread", "La RAM est surchargée !");
		try
		{
			addToDebug("Il y a actuellement "+Config.gameServer.getPlayerNumber()+" joueurs.");
			ThreadGroup threadg = Thread.currentThread().getThreadGroup();
			if(!Thread.currentThread().getThreadGroup().getName().equalsIgnoreCase("main"))
			{
				 threadg = threadg.getParent(); 
			}
			addToDebug("Il y a "+threadg.activeCount()+" threads");
			Thread[] threads = new Thread[threadg.activeCount()];
			threadg.enumerate(threads);
			for(Thread t : threads)
			{
				if(!isError) addToDebug(t.getThreadGroup().getName()+" "+t.getName()+" ("+t.getState()+") => "+t.getId());
				//else if(t.getThreadGroup() != threadg) t.interrupt();
			}
		}
		catch(Exception e)
		{
			addToDebug("Erreur de listage");
		}
		if(isError)
		{
			try
			{
				addToDebug("Suppression de "+Config.THREAD_IA.activeCount()+" Threads IA.");
				Thread[] threadd = new Thread[Config.THREAD_IA.activeCount()];
				Config.THREAD_IA.enumerate(threadd);
				for(Thread t : threadd)
				{
					t.interrupt();
				}
				addToDebug("Il reste "+Config.THREAD_IA.activeCount()+" Threads IA.");
			}
			catch(Exception e){ e.printStackTrace();
			
			SocketManager.GAME_SEND_cMK_PACKET_TO_ADMIN("@", 0, "Thread", "Suppression impossible"); }
			try
			{
				addToDebug("Tentative de purge de la ram");
				Runtime r=Runtime.getRuntime();
				r.runFinalization();
				r.gc();
				System.gc();
				addToDebug("Ram purgée.");
				Config.gameServer.restartGameServer();
				Config.realmServer.restartServer();
			}
			catch(Exception e1)
			{
				addToDebug("Impossible de purger la ram.");
			}
		}
	}
	public static void oniCoreStarted() {
		if (Config.ALLOW_CLEAR_CONSOLE)
			Cmd.clear();
		
		System.out.println("---------------------------------------\n");
		Cmd.println(Version(), Color.RED);
		System.out.println("---------------------------------------\n");
		Cmd.println("iCore started in " + Config.Time + " ! Waiting connections....", Color.GREEN);
		Cmd.println("You can whrite some commands in this console (Help or ? for the list).", Color.YELLOW);
		new CmdAnalyzer();
	}
	
	public static void reiCoreStarted() {
		Cmd.clear();
		System.out.println("---------------------------------------\n");
		Cmd.println(Version(), Color.RED);
		System.out.println("---------------------------------------\n");
		Cmd.println("Console nettoyee avec succes....", Color.GREEN);
		Cmd.println("Vous pouvez ecrire des commandes dans cette console (Help ou ? pour la liste).", Color.YELLOW);
		/*try {
			Thread.sleep(500);
		} catch (InterruptedException e) { }*/
		new CmdAnalyzer();
	}
	
	public static void refreshTitle() {
		if (!Config.ALLOW_REFRESH_TITLE)
			Cmd.setTitle("iCore - Version "+Constant.versionE+" - Online");
		else {
		
		   if(!Config.isRunning)return;
		   StringBuilder title = new StringBuilder();
		   title.append("iCore > RealmPort: ").append(Config.CONFIG_REALM_PORT).append(" - GamePort: ").append(Config.CONFIG_GAME_PORT);
		   title.append(" - Online: ").append(Config.gameServer.getPlayerNumber()).append(" - Status: ");
	           switch(World.get_state()) {
	              case (short)1:title.append("On");break;
	              case (short)2:title.append("Save");break;
	              default:title.append("Off");break;
	           }
		   Cmd.setTitle(title.toString());
		}
	}
	
	public static void startedHeader(int progress) {
		Cmd.clear();
		System.out.println("---------------------------------------\n");
		Cmd.println("iCore stating ! Please waiting...\n", Color.RED);
		System.out.println("---------------------------------------\n");
		System.out.println("Loading progress: "+progress+"%\n");
	}
	
	public static String Version() {
		StringBuilder mess = new StringBuilder();
		mess.append("iCore "+Constant.versionE+" - Dofus 1.29 Core\n");
		return mess.toString();
	}
	
	public static void printDebug(String debugInfo) {
		if(Config.SMALL_DEBUG)
			Cmd.println(debugInfo, Color.YELLOW);
		
	}
	
	public static void printDebug(int debugInfo) {
		if(Config.CONFIG_DEBUG) 
			Cmd.println(Integer.toString(debugInfo), Color.YELLOW);
	}
	
	public static void printDebug() {
		if(Config.CONFIG_DEBUG) 
			Cmd.println("", Color.YELLOW);
	}
	
	public static void printError(String error) {
		if(Config.CONFIG_DEBUG) 
			Cmd.println(error, Color.RED);
	}
}
