package org.icore.kernel;

import java.io.BufferedReader;
import java.io.FileReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.Timer;

import org.icore.common.Constant;
import org.icore.game.GameServer;
import org.icore.realm.RealmServer;

public class Config {

	//Config
	private static final String CONFIG_FILE = "iCore.txt";
	//Database
	public static String DB_HOST;
	public static String DB_USER;
	public static String DB_PASS;
	public static String DB_NAME;
	public static boolean CONFIG_SOCKET_USE_COMPACT_DATA = false;
	public static int CONFIG_SOCKET_TIME_COMPACT_DATA = 200;
	//Ips & Ports
	public static String IP = "127.0.0.1";
	public static String GAMESERVER_IP;
	public static int CONFIG_REALM_PORT = 443;
	public static int CONFIG_GAME_PORT 	= 5555;
	//Console
	public static boolean ALLOW_CLEAR_CONSOLE = true;
	public static boolean ALLOW_REFRESH_TITLE = true;
	public static boolean CONFIG_DEBUG = false;
	public static boolean SMALL_DEBUG = false; 
	//Shops System
	public static boolean USE_LIVE_ACTION = false;
	public static boolean USE_SHOP_PACK = false;
	//Basics variables
	public static String CONFIG_LOG_MJ_FLOUET = "";
	public static boolean CONFIG_POLICY = false;
	public static int CONFIG_MAX_PERSOS = 5;
	public static short CONFIG_START_MAP = 10298;
	public static int CONFIG_START_CELL = 314;
	public static int LVL_PVP = 15;
	public static boolean ALLOW_MULE_PVP = false;
	public static boolean AURA_SYSTEM = false;
	public static boolean isInit = false;
	public static long FLOOD_TIME = 30000;
	public static boolean CONFIG_ALLOW_MULTI = false;
	public static boolean CONFIG_ZAAP = false;
	public static int CONFIG_LOAD_DELAY = 60000;
	public static int CONFIG_RELOAD_MOB_DELAY = 18000000;
	public static int CONFIG_PLAYER_LIMIT = 200;
	public static boolean CONFIG_IP_LOOPBACK = true;
	public static boolean ALLOW_DISANKALIKE_STATS = false;
	public static boolean CONFIG_CUSTOM_STARTMAP;
	public static boolean CONFIG_USE_MOBS = false;
	public static boolean CONFIG_USE_IP = false;
	public static int CONFIG_START_LEVEL = 1;
	public static int CONFIG_START_KAMAS = 0;
	public static int CONFIG_SAVE_TIME = 10*60*10000;
	public static int CONFIG_TRAQUE_DIFFERENCE = 15;
	public static String CONFIG_MOTD = "B30016";
	public static String CONFIG_MOTD_COLOR = "";
	public static boolean ANTI_SURCHARGE = false;
	public static boolean START_WITH_PANO_AVENTURIER = false;
	public static String CONFIG_MESSAGE_BIENVENUE = "";
	public static boolean CONFIG_TAILLE_VAR = true;
	public static int CONFIG_LOAD_SAVE = 6800;
	public static boolean CONFIG_XP_DEFI = false;
	public static short CONFIG_MAP_JAIL = 0;
	public static int CONFIG_CELL_JAIL = 0;
	//Threads
	public static Timer repeatFmTimer = new Timer(); //Skryn/Return
	public static  Timer fightTimers = new Timer();
	public static GameServer gameServer;
	public static RealmServer realmServer;
	public static String Time = "";
	public static final double REDUCTION = 0.5;
	public static ThreadGroup THREAD_GAME = null;
	public static ThreadGroup THREAD_GAME_SEND = null;
	public static ThreadGroup THREAD_REALM = null;
	public static ThreadGroup THREAD_IA = null;
	public static ThreadGroup THREAD_SAVE = null;
	//VoteSystem
	public static long CONFIG_SPAM_VOTE = 5; //En minutes
	public static String CONFIG_LINK_VOTE;
	//Prisms
	public static int PRISMES_DELAIS_NEW_POSE = 60;
	private static Map<Integer, Long> WhenHasPosePrism = new HashMap<Integer, Long>();
	private static int PosePrism = 0;
	public static ArrayList<Integer> CartesWithoutPrismes = new ArrayList<Integer>();
	//Rates
	public static int CONFIG_DROP = 1;
	public static int XP_PVP = 10;
	public static int XP_PVM = 1;
	public static int KAMAS = 1;
	public static int HONOR = 1;
	public static int XP_METIER = 1;
	public static int RATE_FM = 1;
	//Main
	public static boolean isRunning = false;	
	public static boolean canLog;
	public static boolean isSaving = false;
	//Arene
	public static ArrayList<Integer> arenaMap = new ArrayList<Integer>(8);
	public static int CONFIG_ARENA_TIMER = 10*60*1000;// 10 minutes
	//BDD
	public static int CONFIG_DB_COMMIT = 30*1000;
	//Inactivité
	public static int CONFIG_MAX_IDLE_TIME = 60000;//En millisecondes
	//HDV
	public static ArrayList<Integer> NOTINHDV = new ArrayList<Integer>();
	//Challenges et Etoiles
	public static int CONFIG_SECONDS_FOR_BONUS = 180; 
	public static int CONFIG_BONUS_MAX = 200;
	// Temps en combat
	public static long CONFIG_MS_FOR_START_FIGHT = 45000;
	//PubSystem
	public static int CONFIG_LOAD_PUB = 60000;
    public static String PUB1 = "";
	public static String PUB2 = "";
	public static String PUB3 = "";
	public static String RESTRICTED_MAPS = "";
	public static String CONFIG_COLOR_BLEU = "3366FF";
	public static boolean CONFIG_PUB = false;
	//Morph & Spells
	public static String CONFIG_SORT_INDEBUFFABLE = new String();
	public static ArrayList<Integer> CONFIG_MORPH_PROHIBIDEN = new ArrayList<Integer>();
	//Kolizeum 
	public static String KOLIMAPS;
	public static int KOLIMAX_PLAYER;
	public static int KOLI_LEVEL;
	public static int COINS_ID;
	public static int RATE_COINS;
	public static int WINXP;
	public static int WINKAMAS;
	//Formule de tacle
	//0% | 50% | 50% | 80% | 100%
	//AgiTacleur>X , AgiTacleur>X,X , AgiCible>X,X , AgiCible>X,X , AgiCible>X
	public static String FORMULE_TACLE = "50,1,50,1,50,50,100,100";
	public static String TACLE_POURCENTAGE = "0,50,50,80,100";
	//Config
	static BufferedReader config;
	
	static void loadConfiguration()
	{
		boolean log = false;
		try {
			config = new BufferedReader(new FileReader(CONFIG_FILE));
			String line = "";
			while ((line=config.readLine())!=null)
			{
				if(line.split("=").length == 1) continue ;
				String param = line.split("=")[0].trim();
				String value = line.split("=")[1].trim();
				if(param.equalsIgnoreCase("DEBUG"))
				{
					if(value.equalsIgnoreCase("true"))
					{
						CONFIG_DEBUG = true;
						System.out.println("Mode Debug: On");
					}
				}else if(param.equalsIgnoreCase("SEND_POLICY"))
				{
					if(value.equalsIgnoreCase("true"))
					{
						CONFIG_POLICY = true;
					}
				}else if(param.equalsIgnoreCase("BONUS_MAX"))
				{
					CONFIG_BONUS_MAX = Integer.parseInt(value);
					if(CONFIG_BONUS_MAX < 0 )
						CONFIG_BONUS_MAX = 0;
					if(CONFIG_BONUS_MAX > 1000)
						CONFIG_BONUS_MAX = 1000;
				}else if(param.equalsIgnoreCase("INDUNGEON_CHALLENGE"))
				{
					CONFIG_MS_FOR_START_FIGHT = Integer.parseInt(value);
					if(CONFIG_MS_FOR_START_FIGHT < 1 )
						CONFIG_MS_FOR_START_FIGHT = 1;
					if(CONFIG_MS_FOR_START_FIGHT > 300)
						CONFIG_MS_FOR_START_FIGHT = 300;
					CONFIG_MS_FOR_START_FIGHT *= 1000;
				}else if(param.equalsIgnoreCase("SECONDS_FOR_BONUS"))
				{
					CONFIG_SECONDS_FOR_BONUS = Integer.parseInt(value);
					if(CONFIG_SECONDS_FOR_BONUS < 1 )
						CONFIG_SECONDS_FOR_BONUS = 1;
					if(CONFIG_SECONDS_FOR_BONUS > 3600)
						CONFIG_SECONDS_FOR_BONUS = 3600;
				}else if(param.equalsIgnoreCase("LOG"))
				{
					if(value.equalsIgnoreCase("true"))
					{
						log = true;
					}
				}else if(param.equalsIgnoreCase("PERCO_TAILLE_VAR"))
				{
					if(value.equalsIgnoreCase("false"))
					{
						CONFIG_TAILLE_VAR = false;
					}
				}else if(param.equalsIgnoreCase("SMALL_DEBUG"))
				{
					if(value.equalsIgnoreCase("true"))
					{
						SMALL_DEBUG = true;
					}
				}else if(param.equalsIgnoreCase("USE_CUSTOM_START"))
				{
					if(value.equalsIgnoreCase("true"))
					{
						CONFIG_CUSTOM_STARTMAP = true;
					}
				}else if(param.equalsIgnoreCase("ALLOW_LIVE_ACTION"))
				{
					if(value.equalsIgnoreCase("true"))
					{
						USE_LIVE_ACTION = true;
					}
				}else if(param.equalsIgnoreCase("ALLOW_SHOP_PACK"))
				{
					if(value.equalsIgnoreCase("true"))
					{
						USE_SHOP_PACK = true;
					}
				}else if(param.equalsIgnoreCase("START_KAMAs"))
				{
					CONFIG_START_KAMAS = Integer.parseInt(value);
					if(CONFIG_START_KAMAS < 0 )
						CONFIG_START_KAMAS = 0;
					if(CONFIG_START_KAMAS > 1000000000)
						CONFIG_START_KAMAS = 1000000000;
				}else if(param.equalsIgnoreCase("START_LEVEL"))
				{
					CONFIG_START_LEVEL = Integer.parseInt(value);
					if(CONFIG_START_LEVEL < 1 )
						CONFIG_START_LEVEL = 1;
					if(CONFIG_START_LEVEL > 200)
						CONFIG_START_LEVEL = 200;
				}else if(param.equalsIgnoreCase("START_MAP"))
				{
					CONFIG_START_MAP = Short.parseShort(value);
				}else if(param.equalsIgnoreCase("START_CELL"))
				{
					CONFIG_START_CELL = Integer.parseInt(value);
				}else if(param.equalsIgnoreCase("KAMAS"))
				{
					KAMAS = Integer.parseInt(value);
				}else if(param.equalsIgnoreCase("HONOR"))
				{
					HONOR = Integer.parseInt(value);
				}else if(param.equalsIgnoreCase("MAP_JAIL"))
				{
					CONFIG_MAP_JAIL = (short)Integer.parseInt(value);
				}else if(param.equalsIgnoreCase("CELL_JAIL"))
				{
					CONFIG_CELL_JAIL = Integer.parseInt(value);
				}else if(param.equalsIgnoreCase("SAVE_TIME"))
				{
					CONFIG_SAVE_TIME = Integer.parseInt(value)*60*1000000000;
				}else if(param.equalsIgnoreCase("WIN_XP"))
				{
					WINXP  = Integer.parseInt(value);
				}else if(param.equalsIgnoreCase("WIN_KAMAS"))
				{
					WINKAMAS = Integer.parseInt(value);
				}else if(param.equalsIgnoreCase("XP_PVM"))
				{
					XP_PVM = Integer.parseInt(value);
				}else if (param.equalsIgnoreCase("MAPS_NO_PRISMES")){
					for (String curID : value.split(",")) {
						CartesWithoutPrismes.add(Integer.parseInt(curID));
					}
				}else if (param.equalsIgnoreCase("PRISMES_DELAIS_NEW_POSE")){
					PRISMES_DELAIS_NEW_POSE = Integer.parseInt(value);
				}
				else if(param.equalsIgnoreCase("XP_PVP"))
				{
					XP_PVP = Integer.parseInt(value);
				}
				else if(param.equalsIgnoreCase("LVL_PVP"))
				{
					LVL_PVP = Integer.parseInt(value);
			    }else if (param.equalsIgnoreCase("LOAD_SAVE_DELAY"))
	            {
	            CONFIG_LOAD_SAVE =(Integer.parseInt(value) * 1000);
	            }
				else if(param.equalsIgnoreCase("DROP"))
				{
					CONFIG_DROP = Integer.parseInt(value);
				}
				else if(param.equalsIgnoreCase("LOCALIP_LOOPBACK"))
				{
					if(value.equalsIgnoreCase("true"))
					{
						CONFIG_IP_LOOPBACK = true;
					}
				}else if(param.equalsIgnoreCase("ZAAP"))
				{
					if(value.equalsIgnoreCase("true"))
					{
						CONFIG_ZAAP = true;
					}
				}else if(param.equalsIgnoreCase("XP_DEFI"))
				{
					if(value.equalsIgnoreCase("false"))
					{
						CONFIG_XP_DEFI = true;
					}
				}else if(param.equalsIgnoreCase("ANTI_SURCHARGE"))
				{
					if(value.equalsIgnoreCase("true"))
					{
						ANTI_SURCHARGE = true;
					}
				}else if (param.equalsIgnoreCase("LINK_VOTE")){
					
					CONFIG_LINK_VOTE = value;
					
				}else if(param.equalsIgnoreCase("USE_IP"))
				{
					if(value.equalsIgnoreCase("true"))
					{
						CONFIG_USE_IP = true;
					}
				}
				else if(param.equalsIgnoreCase("LOG_FLOUET"))
				{
					CONFIG_LOG_MJ_FLOUET = line.split("=",2)[1].trim();
				}
				else if(param.equalsIgnoreCase("MOTD"))
				{
					CONFIG_MOTD = line.split("=",2)[1];
				}
				else if(param.equalsIgnoreCase("RESTRICTED_MAPS"))
				{
					RESTRICTED_MAPS = line.split("=",2)[1].trim();
				}
				else if(param.equalsIgnoreCase("MOTD_COLOR"))
				{
					CONFIG_MOTD_COLOR = value;
				}
				else if(param.equalsIgnoreCase("XP_METIER"))
				{
					
					XP_METIER = Integer.parseInt(value);
				}
				else if(param.equalsIgnoreCase("ACTIVER_CARACTERISTIQUES_2"))
                {
                                     if(value.equalsIgnoreCase("true"))
                                     {
                                             ALLOW_DISANKALIKE_STATS = true;
                                     }
                       }
				else if(param.equalsIgnoreCase("GAME_PORT"))
				{
					CONFIG_GAME_PORT = Integer.parseInt(value);
				}else if(param.equalsIgnoreCase("REALM_PORT"))
				{
					CONFIG_REALM_PORT = Integer.parseInt(value);
				}else if(param.equalsIgnoreCase("FLOODER_TIME"))
				{
					FLOOD_TIME = Integer.parseInt(value);
				}
				else if (param.equalsIgnoreCase("RATE_COINS"))
				{
					RATE_COINS = Integer.parseInt(value);
				}
				else if (param.equalsIgnoreCase("PLAYERS_PER_TEAM"))
				{
					KOLIMAX_PLAYER = Integer.parseInt(value);
				}
				else if (param.equalsIgnoreCase("RATE_FM"))
				{
					RATE_FM = Integer.parseInt(value);
				}
				else if (param.equalsIgnoreCase("FORMULE_TACLE"))
				{
					FORMULE_TACLE = value;
				}
				else if (param.equalsIgnoreCase("TACLE_POURCENTAGE"))
				{
					TACLE_POURCENTAGE = value;
				}
				else if(param.equalsIgnoreCase("HOST_IP"))
				{
					IP = value;
				}
				else if (param.equalsIgnoreCase("KOLIMAPS"))
				{
					KOLIMAPS = value;
				}
				else if (param.equalsIgnoreCase("COINS_ID"))
				{
					COINS_ID = Integer.parseInt(value);
				}
				else if (param.equalsIgnoreCase("TRANCHE_LVL"))
				{
					KOLI_LEVEL = Integer.parseInt(value);
				}
				else if(param.equalsIgnoreCase("DB_HOST"))
				{
					DB_HOST = value;
				}else if(param.equalsIgnoreCase("DB_USER"))
				{
					DB_USER = value;
				}else if(param.equalsIgnoreCase("DB_PASS"))
				{
					if(value == null) value = "";
					DB_PASS = value;
				}else if(param.equalsIgnoreCase("DB_NAME"))
				{
					DB_NAME = value;
				}else if(param.equalsIgnoreCase("MAX_PERSO_PAR_COMPTE"))
				{
					CONFIG_MAX_PERSOS = Integer.parseInt(value);
				}else if (param.equalsIgnoreCase("USE_MOBS"))
				{
					CONFIG_USE_MOBS = value.equalsIgnoreCase("true");
				}else if (param.equalsIgnoreCase("ALLOW_MULTI_ACCOUNT"))
				{
					CONFIG_ALLOW_MULTI = value.equalsIgnoreCase("true");
				}else if (param.equalsIgnoreCase("LOAD_ACTION_DELAY"))
				{
					CONFIG_LOAD_DELAY = (Integer.parseInt(value) * 1000);
				}else if (param.equalsIgnoreCase("PLAYER_LIMIT"))
				{
					CONFIG_PLAYER_LIMIT = Integer.parseInt(value);
				}else if (param.equalsIgnoreCase("ARENA_MAP"))
				{
					for(String curID : value.split(","))
					{
						arenaMap.add(Integer.parseInt(curID));
					}
				}else if (param.equalsIgnoreCase("ARENA_TIMER"))
				{
					CONFIG_ARENA_TIMER = Integer.parseInt(value);
				}else if (param.equalsIgnoreCase("AURA_SYSTEM"))
				{
					AURA_SYSTEM = value.equalsIgnoreCase("true");
				}else if (param.equalsIgnoreCase("ALLOW_MULE_PVP"))
				{
					ALLOW_MULE_PVP = value.equalsIgnoreCase("true");
				}else if (param.equalsIgnoreCase("MAX_IDLE_TIME"))
				{
					CONFIG_MAX_IDLE_TIME = (Integer.parseInt(value)*60000);
				}else if (param.equalsIgnoreCase("NOT_IN_HDV"))
				{
					for(String curID : value.split(","))
					{
						NOTINHDV.add(Integer.parseInt(curID));
					}
				}else if(param.equalsIgnoreCase("START_WITH_PANO_AVENTURIER"))
				{
					if(value.equalsIgnoreCase("true"))
					{
						START_WITH_PANO_AVENTURIER = true;
					}
				}else if (param.equalsIgnoreCase("LOAD_PUB_DELAY"))
		          {
		              CONFIG_LOAD_PUB=(Integer.parseInt(value) * 1000);
		          }
		          else if (param.equalsIgnoreCase("PUB1"))
		          {
		                  PUB1 = value;
		          }else if (param.equalsIgnoreCase("PUB2"))
		          {
		                  PUB2 = value;
		          }else if (param.equalsIgnoreCase("PUB3"))
		          {
		                  PUB3 = value;
		          }else if(param.equalsIgnoreCase("PUB_ACTIVEE"))
					{
						if(value.equalsIgnoreCase("true"))
						{
							CONFIG_PUB = true;
						}     
						
				}else if(param.equalsIgnoreCase("ALLOW_CLEAR_CONSOLE"))
	        	  {
		        	  if (!value.equalsIgnoreCase("true"))
			              continue;
			            ALLOW_CLEAR_CONSOLE = true;
	        	  }
				else if(param.equalsIgnoreCase("ALLOW_REFRESH_TITLE"))
	        	  {
		        	  if (!value.equalsIgnoreCase("true"))
			              continue;
			            ALLOW_REFRESH_TITLE = true;
	        	  
				}else if(param.equalsIgnoreCase("MESSAGE_BIENVENUE"))
				{
					CONFIG_MESSAGE_BIENVENUE = line.split("=",2)[1];
				}else if (param.equalsIgnoreCase("USE_COMPACT_DATA"))
				{
					CONFIG_SOCKET_USE_COMPACT_DATA = value.equalsIgnoreCase("true");
				}else if(param.equalsIgnoreCase("CONFIG_SORT_INDEBUFFABLE"))
				{
					CONFIG_SORT_INDEBUFFABLE = value;
				}else if(param.equalsIgnoreCase("CONFIG_MORPH_PROHIBIDEN"))
				{
					for(String split : value.split("\\|"))
					{
						String[] infos = split.split(":");
						CONFIG_MORPH_PROHIBIDEN.add(Integer.parseInt(infos[0]));
					}
				}else if (param.equalsIgnoreCase("TIME_COMPACT_DATA"))
					CONFIG_SOCKET_TIME_COMPACT_DATA = Integer.parseInt(value);
				}
			
			if(DB_NAME == null || DB_HOST == null || DB_PASS == null || DB_USER == null)
			{
				throw new Exception();
			}
		} catch (Exception e) {
            System.out.println(e.getMessage());
			System.out.println("Config file > "+CONFIG_FILE+" < doesn't exist or unreadable !");
			System.out.println("Server closed...");
			System.exit(1);
		}
		if(CONFIG_DEBUG)Constant.DEBUG_MAP_LIMIT = 20000;
		Log.launchLogSystem(log, CONFIG_LOG_MJ_FLOUET);
	}
	
	public void setWhenHasPosePrism(Map<Integer, Long> whenHasPosePrism) {
		WhenHasPosePrism = whenHasPosePrism;
	}

	public static Map<Integer, Long> getWhenHasPosePrism() {
		return WhenHasPosePrism;
	}

	public static void setPosePrism(int posePrism) {
		PosePrism = posePrism;
	}

	public static int getPosePrism() {
		return PosePrism;
	}
	
}
