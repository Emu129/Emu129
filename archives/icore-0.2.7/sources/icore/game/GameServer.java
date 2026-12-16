package org.icore.game;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.Timer;
import java.util.TimerTask;

import org.icore.client.Account;
import org.icore.client.Player;
import org.icore.client.check.IpCheck;
import org.icore.common.CryptManager;
import org.icore.common.Formulas;
import org.icore.common.SQLManager;
import org.icore.common.SocketManager;
import org.icore.common.World;
import org.icore.kernel.Cmd;
import org.icore.kernel.Cmd.Color;
import org.icore.kernel.Config;
import org.icore.kernel.Log;
import org.icore.kernel.Main;

public class GameServer implements Runnable{

	private ServerSocket _SS;
	private Thread _t;
	private ArrayList<GameThread> _clients = new ArrayList<GameThread>();
	private ArrayList<Account> _waitings = new ArrayList<Account>();
	private Timer _saveTimer;
	private Timer _loadActionTimer;
	private Timer _reloadMobTimer;
	private long _startTime;
	private int _maxPlayer = 0;
	private Timer _loadSaveTimer;
	private Timer _loadPubTimer;
	private Timer _loadMountTrash;
	private Timer _reboot;
	private int _rebootTime = 0;
	public static boolean isFirstLoad = false;
	private boolean firstMess = false;
	public static Map<String, Long> lastIpTiming = new HashMap<String, Long>();
	
	public GameServer(String Ip)
	{
		try {
			_saveTimer = new Timer("SaveTimer");
			_saveTimer.schedule(new TimerTask()
			{
				public void run()
				{
					if(!Config.isSaving)
					{
						Thread t = new Thread(Config.THREAD_SAVE, new SaveThread(), "SaveThread");
						t.start();
					}
				}
			}, Config.CONFIG_SAVE_TIME,Config.CONFIG_SAVE_TIME);
			
			// TODO : Systéme de pub : Taparisse
			if(Config.CONFIG_PUB == true) {
			  _loadPubTimer = new Timer("TimerPub");
		      _loadPubTimer.schedule(new TimerTask()
		      {
		              public void run()
		              {
		                      int rand = Formulas.getRandomValue(1, 3);
		                      switch(rand)
		                      {
		                              case 1:
		                                      SocketManager.GAME_SEND_MESSAGE_TO_ALL(Config.PUB1, Config.CONFIG_COLOR_BLEU);
		                              break;
		                              case 2:
		                                      SocketManager.GAME_SEND_MESSAGE_TO_ALL(Config.PUB2, Config.CONFIG_COLOR_BLEU);
		                                              break;
		                              case 3:
		                                      SocketManager.GAME_SEND_MESSAGE_TO_ALL(Config.PUB3, Config.CONFIG_COLOR_BLEU);
		                                              break;
		                      }

		                      
		              }

		     }, Config.CONFIG_LOAD_PUB,Config.CONFIG_LOAD_PUB);
			}
			
			//Reben
			_reboot = new Timer("TimerReboot");
			_reboot.schedule(new TimerTask()
			{
				public void run()
				{
					_rebootTime++;
					if(_rebootTime < 8)
					{
						SocketManager.GAME_SEND_MESSAGE_TO_ALL("Le serveur redémarre dans "+(8 - _rebootTime)+" heure"+(_rebootTime > 1 ?"s":""), Config.CONFIG_COLOR_BLEU);
						return;
					}
					SocketManager.GAME_SEND_MESSAGE_TO_ALL("Démarrage du reboot !", Config.CONFIG_COLOR_BLEU);
					SocketManager.GAME_SEND_MESSAGE_TO_ALL("Une sauvegarde du serveur est en cours... Vous pouvez continuer de jouer, mais l'accès au serveur est temporairement bloqué. La connexion sera de nouveau disponible d'ici quelques instants. Merci de votre patience.", Config.CONFIG_MOTD_COLOR);
					World.saveAll(null);
					SocketManager.GAME_SEND_MESSAGE_TO_ALL("La sauvegarde du serveur est terminée. L'accès au serveur est de nouveau disponible. Merci de votre compréhension.", Config.CONFIG_MOTD_COLOR);
					try {
						Thread.sleep(2000);
					} catch (InterruptedException e) {
						// TODO Auto-generated catch block
						e.printStackTrace();
					}
					System.exit(0);
				}
			}, 3600000,3600000);
			// Système de sauvegarde automatique
			_loadSaveTimer = new Timer("TimerLoadSave");
			_loadSaveTimer.schedule(new TimerTask()
			{
				public void run()
				{
					SocketManager.GAME_SEND_MESSAGE_TO_ALL("Une sauvegarde du serveur est en cours... Vous pouvez continuer de jouer, mais l'accès au serveur est temporairement bloqué. La connexion sera de nouveau disponible d'ici quelques instants. Merci de votre patience.", Config.CONFIG_MOTD_COLOR);
					World.saveAll(null);
					SocketManager.GAME_SEND_MESSAGE_TO_ALL("La sauvegarde du serveur est terminée. L'accès au serveur est de nouveau disponible. Merci de votre compréhension.", Config.CONFIG_MOTD_COLOR);
				}
			}, Config.CONFIG_LOAD_SAVE,Config.CONFIG_LOAD_SAVE);
			
			_loadActionTimer = new Timer("TimerLiveActions");
			_loadActionTimer.schedule(new TimerTask()
			{
				public void run()
				{
					for(Player perso : World.getOnlinePersos()){ 
						if (Config.USE_SHOP_PACK)
							SQLManager.LOAD_PERSO_PACKS(perso);
						if (Config.USE_LIVE_ACTION)
							SQLManager.LOAD_ACTION();
					}
					if (!firstMess) {
						Cmd.println(">Shop systeme Online !", Color.RED);
						firstMess = true;
					}
				}
			}, Config.CONFIG_LOAD_DELAY,Config.CONFIG_LOAD_DELAY);
			
			_reloadMobTimer = new Timer("TimerReloadMobs");
			_reloadMobTimer.schedule(new TimerTask()
			{
				public void run()
				{
					World.RefreshAllMob();
					GameServer.addToLog(">La recharge des mobs est finie\n");
				}
			}, Config.CONFIG_RELOAD_MOB_DELAY,Config.CONFIG_RELOAD_MOB_DELAY);
			
			
			_loadMountTrash = new Timer("TimerMountTrash");
			_loadMountTrash.schedule(new TimerTask()
			{
				public void run()
				{
					SQLManager.RESET_MOUNTPARKS();
					SQLManager.LOAD_MOUNTPARKS();
					Main.printDebug(">Supression montures enclos 8747\n");
				}
			}, 10*60*1000,10*60*1000);
			
			_SS = new ServerSocket(Config.CONFIG_GAME_PORT);
			if(Config.CONFIG_USE_IP)
				Config.GAMESERVER_IP = CryptManager.CryptIP(Ip)+CryptManager.CryptPort(Config.CONFIG_GAME_PORT);
			_startTime = System.currentTimeMillis();
			_t = new Thread(this,"GameServer");
			_t.start();
		} catch (IOException e) {
			addToLog("IOException: "+e.getMessage());
			Main.addToDebug("IOException Game-main: "+e.getMessage());
			Main.closeServers();
		}
	}
	public void restartGameServer()
	{
		if(!_t.isAlive())
		{
			Main.addToDebug("GameServer planté, tentative de le redémarer.");
			_t.start();
		}
	}
	
	public static class SaveThread implements Runnable
	{
		public void run()
		{
			if(!Config.isSaving)
			{
				SocketManager.GAME_SEND_Im_PACKET_TO_ALL("1164");
				World.saveAll(null);
				SocketManager.GAME_SEND_Im_PACKET_TO_ALL("1165");
			}
		}
	}
	
	public ArrayList<GameThread> getClients() {
		return _clients;
	}

	public long getStartTime()
	{
		return _startTime;
	}
	
	public int getMaxPlayer()
	{
		return _maxPlayer;
	}
	
	public int getPlayerNumber()
	{
		return _clients.size();
	}
	public void run()
	{	
		while(Config.isRunning)//bloque sur _SS.accept()
		{
			try
			{
				Socket _s = _SS.accept();
				if(!IpCheck.canGameConnect(_s.getInetAddress().getHostAddress()))
				{
					_s.close();
				}
				else
				{
					_clients.add(new GameThread(_s));
					if(_clients.size() > _maxPlayer)_maxPlayer = _clients.size();
				}
			}catch(IOException e)
			{
				addToLog("IOException: "+e.getMessage());
				Main.addToDebug("IOException Game-run: "+e.getMessage());
				e.printStackTrace();
				if(_SS.isClosed())
				{
					Main.addToDebug("Le GameServer est HS, redémarage obligé.");
					Main.closeServers();
				}
			}
		}
	}
	
	public void kickAll()
	{
		try {
			_SS.close();
		} catch (IOException e) {}
		//Copie
		ArrayList<GameThread> c = new ArrayList<GameThread>();
		c.addAll(_clients);
		for(GameThread GT : c)
		{
			try
			{
				GT.closeSocket();
			}catch(Exception e){};	
		}
	}

	public synchronized static void addToLog(String str)
	{
		Main.printDebug(str);
		if(Config.canLog)
		{
			try {
				String date = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)+":"+Calendar.getInstance().get(+Calendar.MINUTE)+":"+Calendar.getInstance().get(Calendar.SECOND);
				Log.Log_Game.write(date+": "+str);
				Log.Log_Game.newLine();
				Log.Log_Game.flush();
			} catch (IOException e) {e.printStackTrace();}//ne devrait pas avoir lieu
		}
	}
	
	public synchronized static void addToSockLog(String str)
	{
		if(Config.CONFIG_DEBUG)Main.printDebug(str);
		if(Config.canLog)
		{
			try {
				String date = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)+":"+Calendar.getInstance().get(+Calendar.MINUTE)+":"+Calendar.getInstance().get(Calendar.SECOND);
				Log.Log_GameSock.write(date+": "+str);
				Log.Log_GameSock.newLine();
				Log.Log_GameSock.flush();
			} catch (IOException e) {}//ne devrait pas avoir lieu
		}
	}
	
	public void delClient(GameThread gameThread)
	{
		_clients.remove(gameThread);
		 if(_clients.size() > _maxPlayer)_maxPlayer = _clients.size();
		 Main.refreshTitle();
	}

	public synchronized Account getWaitingCompte(int guid)
	{
		for (int i = 0; i < _waitings.size(); i++)
		{
			if(_waitings.get(i).get_GUID() == guid)
				return _waitings.get(i);
		}
		return null;
	}
	
	public synchronized void delWaitingCompte(Account _compte)
	{
		_waitings.remove(_compte);
	}
	
	public synchronized void addWaitingCompte(Account _compte)
	{
		_waitings.add(_compte);
	}
	
	public static String getServerTime()
	{
		Date actDate = new Date();
		return "BT"+(actDate.getTime()+3600000);
	}
	public static String getServerDate()
	{
		Date actDate = new Date();
		DateFormat dateFormat = new SimpleDateFormat("dd");
		String jour = Integer.parseInt(dateFormat.format(actDate))+"";
		while(jour.length() <2)
		{
			jour = "0"+jour;
		}
		dateFormat = new SimpleDateFormat("MM");
		String mois = (Integer.parseInt(dateFormat.format(actDate))-1)+"";
		while(mois.length() <2)
		{
			mois = "0"+mois;
		}
		dateFormat = new SimpleDateFormat("yyyy");
		String annee = (Integer.parseInt(dateFormat.format(actDate))-1370)+"";
		return "BD"+annee+"|"+mois+"|"+jour;
	}

	public Thread getThread()
	{
		return _t;
	}
}
