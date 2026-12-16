package org.icore.realm;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Calendar;

import org.icore.client.check.IpCheck;
import org.icore.kernel.Config;
import org.icore.kernel.Log;
import org.icore.kernel.Main;




public class RealmServer implements Runnable{

	private ServerSocket _SS;
	private Thread _t;
	
	public static int _totalNonAbo = 0;//Total de connections non abo
	public static int _totalAbo = 0;//Total de connections abo
	public static int _queueID = -1;//Numéro de la queue
	public static int _subscribe = 1;//File des non abonnées (0) ou abonnées (1)
	
	public RealmServer()
	{
		try {
			_SS = new ServerSocket(Config.CONFIG_REALM_PORT, 100000000);
			_t = new Thread(this,"RealMServer");
			_t.setDaemon(true);
			_t.start();
		} catch (IOException e) {
			addToLog("IOException: "+e.getMessage());
			Main.closeServers();
		}
		
	}

	public void run()
	{	
		while(Config.isRunning)//bloque sur _SS.accept()
		{
			try
			{
				Socket _s = _SS.accept();
				if(!IpCheck.canRealMConnect(_s.getInetAddress().getHostAddress()))
				{
					_s.close();
				}
				else
				{
					new RealmThread(_s);
				}
			}catch(IOException e)
			{
				addToLog("IOException Realm-run: "+e.getMessage());
				Main.addToDebug("IOException Realm-run: "+e.getMessage());
				e.printStackTrace();
				if(_SS.isClosed()) Main.closeServers();
			}
		}
	}
	public void restartServer()
	{
		if(!_t.isAlive())
		{
			Main.addToDebug("RealmServer HS, redémarrage");
			_t.start();
		}
	}
	public void kickAll()
	{
		try {
			_SS.close();
		} catch (IOException e) {}
	}
	public synchronized static void addToLog(String str)
	{
		Main.printDebug(str);
		if(Config.canLog)
		{
			try {
				String date = Calendar.HOUR_OF_DAY+":"+Calendar.MINUTE+":"+Calendar.SECOND;
				Log.Log_Realm.write(date+": "+str);
				Log.Log_Realm.newLine();
				Log.Log_Realm.flush();
			} catch (IOException e) {}//ne devrait pas avoir lieu
		}
	}
	
	public synchronized static void addToSockLog(String str)
	{
		if(Config.CONFIG_DEBUG)Main.printDebug(str);
		if(Config.canLog)
		{
			try {
				String date = Calendar.HOUR_OF_DAY+":"+Calendar.MINUTE+":"+Calendar.SECOND;
				Log.Log_RealmSock.write(date+": "+str);
				Log.Log_RealmSock.newLine();
				Log.Log_RealmSock.flush();
			} catch (IOException e) {}//ne devrait pas avoir lieu
		}
	}

	public Thread getThread()
	{
		return _t;
	}
}
