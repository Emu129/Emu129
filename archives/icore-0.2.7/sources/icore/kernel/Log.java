package org.icore.kernel;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintStream;
import java.util.Calendar;

public class Log {
	
	public static PrintStream PS;
	public static BufferedWriter Log_GameSock;
	public static BufferedWriter Log_Game;
	public static BufferedWriter Log_Realm;
	public static BufferedWriter Log_IpCheck;
	public static BufferedWriter Log_MJ;
	public static BufferedWriter Log_RealmSock;
	public static BufferedWriter Log_Shop;
	public static BufferedWriter Log_Debug;
	public static BufferedWriter Log_Chat;
	public static BufferedWriter Log_FM; //Return / Skryn ;D
	
	public static void launchLogSystem(boolean log, String Flouet)
	{
		String CONFIG_LOG_MJ_FLOUET = Flouet;
		try
		{
			String date = Calendar.getInstance().get(Calendar.DAY_OF_MONTH)+"-"+(Calendar.getInstance().get(Calendar.MONTH)+1)+"-"+Calendar.getInstance().get(Calendar.YEAR);
			if(log)
			{
				if(CONFIG_LOG_MJ_FLOUET.isEmpty())
				{
					Log_GameSock = new BufferedWriter(new FileWriter("Logs/Game_"+date+"_packets.txt", true));
					Log_Game = new BufferedWriter(new FileWriter("Logs/Game_"+date+".txt", true));
					Log_Realm = new BufferedWriter(new FileWriter("Logs/Realm_"+date+".txt", true));
					Log_IpCheck = new BufferedWriter(new FileWriter("Logs/IpCheck_"+date+".txt", true));
					Log_RealmSock = new BufferedWriter(new FileWriter("Logs/Realm_"+date+"_packets.txt", true));
					Log_Shop = new BufferedWriter(new FileWriter("Logs/Shop_"+date+".txt", true));
					Log_FM = new BufferedWriter(new FileWriter("Logs/FM_"+date+".txt", true));
					Log_MJ = new BufferedWriter(new FileWriter("Logs/Gms_"+date+"_GM.txt",true));
					Log_Debug = new BufferedWriter(new FileWriter("Logs/Thread_"+date+"_Thread.txt",true));
					Log_Chat = new BufferedWriter(new FileWriter("Logs/Chat_"+date+"_Chat.txt",true));
					String nom = "Logs/Errors/Error_"+date+"_error.txt";
					int i = 0;
					while(new File(nom).exists())
					{
						nom = "Logs/Errors/Error_"+date+"_error_"+i+".txt";
						i++;
					}
					PS = new PrintStream(new File(nom));
				}
				else
				{
					Log_MJ = new BufferedWriter(new FileWriter(CONFIG_LOG_MJ_FLOUET+"/Logs/Gms_"+date+"_GM.txt",true));
					Log_Debug = new BufferedWriter(new FileWriter(CONFIG_LOG_MJ_FLOUET+"/Logs/Thread_"+date+"_Thread.txt",true));
					Log_Chat = new BufferedWriter(new FileWriter(CONFIG_LOG_MJ_FLOUET+"/Logs/Chat_"+date+"_Chat.txt",true));
					Log_GameSock = new BufferedWriter(new FileWriter(CONFIG_LOG_MJ_FLOUET+"/Logs/Game_"+date+"_packets.txt", true));
					Log_Game = new BufferedWriter(new FileWriter(CONFIG_LOG_MJ_FLOUET+"/Logs/Game_"+date+".txt", true));
					Log_Realm = new BufferedWriter(new FileWriter(CONFIG_LOG_MJ_FLOUET+"/Logs/Realm_"+date+".txt", true));
					Log_IpCheck = new BufferedWriter(new FileWriter(CONFIG_LOG_MJ_FLOUET+"/Logs/IpCheck_"+date+".txt", true));
					Log_RealmSock = new BufferedWriter(new FileWriter(CONFIG_LOG_MJ_FLOUET+"/Logs/Realm_"+date+"_packets.txt", true));
					Log_Shop = new BufferedWriter(new FileWriter(CONFIG_LOG_MJ_FLOUET+"/Logs/Shop_"+date+".txt", true));
					Log_FM = new BufferedWriter(new FileWriter(CONFIG_LOG_MJ_FLOUET+"/Logs/FM_"+date+".txt", true));
					
					String nom = CONFIG_LOG_MJ_FLOUET+"/Logs/Errors/Error_"+date+"_error.txt";
					int i = 0;
					while(new File(nom).exists())
					{
						nom = CONFIG_LOG_MJ_FLOUET+"/Logs/Errors/Error_"+date+"_error_"+i+".txt";
						i++;
					}
					PS = new PrintStream(new File(nom));
				}
				Config.canLog = true;
				System.setErr(PS);
				PS.append("Lancement du serveur..\n");
				PS.flush();
				String str = "Lancement du serveur...\n";
				Log_GameSock.write(str);
				Log_Game.write(str);
				Log_MJ.write(str);
				Log_Realm.write(str);
				Log_IpCheck.write(str);
				Log_RealmSock.write(str);
				Log_Shop.write(str);
				Log_FM.write(str);
				Log_Debug.write(str);
				Log_Chat.write(str);
				Log_Debug.newLine();
				Log_Debug.flush();
				Log_GameSock.flush();
				Log_Game.flush();
				Log_MJ.flush();
				Log_Realm.flush();
				Log_IpCheck.flush();
				Log_RealmSock.flush();
				Log_Shop.flush();
				Log_Chat.flush();
			}
		}catch(IOException e)
		{
			/*On créer les dossiers*/
			System.out.println("Les fichiers de logs n'ont pas pu etre creer");
			System.out.println("Creation des dossiers");

			if(CONFIG_LOG_MJ_FLOUET.isEmpty())
			{
				new File("Logs").mkdir();
				new File("Logs/Errors").mkdir();
			}
			else
			{
				new File(CONFIG_LOG_MJ_FLOUET+"/Logs").mkdir();
				new File(CONFIG_LOG_MJ_FLOUET+"/Logs/Errors").mkdir();
			}
			System.out.println(e.getMessage());
			System.exit(1);
		}
	}
	
	public static void addToMjLog(String str)
	{
		if(!Config.canLog)return;
		String date = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)+":"+Calendar.getInstance().get(+Calendar.MINUTE)+":"+Calendar.getInstance().get(Calendar.SECOND);
		try {
			Log_MJ.write(str+"  ["+date+"]");
			Log_MJ.newLine();
			Log_MJ.flush();
		} catch (IOException e) {}
	}
	
	public static void addToShopLog(String str)
	{
		if(!Config.canLog)return;
		String date = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)+":"+Calendar.getInstance().get(+Calendar.MINUTE)+":"+Calendar.getInstance().get(Calendar.SECOND);
		try {
			Log_Shop.write("["+date+"]"+str);
			Log_Shop.newLine();
			Log_Shop.flush();
		} catch (IOException e) {}
	}
	
	public static void addToFmLog(String str)
	{
		if(!Config.canLog)return;
		String date = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)+":"+Calendar.getInstance().get(+Calendar.MINUTE)+":"+Calendar.getInstance().get(Calendar.SECOND);
		try {
			Log_FM.write("["+date+"]"+str);
			Log_FM.newLine();
			Log_FM.flush();
		} catch (IOException e) {}
	}

	public static void addToChatLog(String str)
	{
		if(!Config.canLog)return;
		String date = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)+":"+Calendar.getInstance().get(+Calendar.MINUTE)+":"+Calendar.getInstance().get(Calendar.SECOND);
		try {
			Log_Chat.write("["+date+"]"+str);
			Log_Chat.newLine();
			Log_Chat.flush();
		} catch (IOException e) {}
	}
}
