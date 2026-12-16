package org.icore.common;

import java.util.ArrayList;
import java.util.Collection;
import java.util.ConcurrentModificationException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.TreeMap;

import org.icore.client.Account;
import org.icore.client.Player;
import org.icore.client.Player.Stats;
import org.icore.fight.arena.Team;
import org.icore.fight.extending.Collector;
import org.icore.fight.extending.Monster;
import org.icore.fight.extending.Prism;
import org.icore.game.GameSendThread;
import org.icore.game.GameServer;
import org.icore.kernel.Config;
import org.icore.kernel.Cmd;
import org.icore.kernel.Cmd.Color;
import org.icore.kernel.Main;
import org.icore.object.AuctionHouse;
import org.icore.object.Guild;
import org.icore.object.House;
import org.icore.object.Hustle;
import org.icore.object.Gmap;
import org.icore.object.Mount;
import org.icore.object.NpcTemplates;
import org.icore.object.Objects;
import org.icore.object.SoulStone;
import org.icore.object.Trunk;
import org.icore.object.AuctionHouse.HdvEntry;
import org.icore.object.NpcTemplates.NPC_question;
import org.icore.object.NpcTemplates.NPC_reponse;
import org.icore.object.Objects.ObjTemplate;
import org.icore.object.job.Job;
import org.icore.object.job.Job.StatsMetier;
import org.icore.object.spell.Spell;


public class World {
	private static Map<Integer,Account> 	Comptes	= new TreeMap<Integer,Account>();
	private static ArrayList<BanIp> 	Banips	= new ArrayList<BanIp>();
	private static Map<String,Integer> 	ComptebyName	= new TreeMap<String,Integer>();
	private static StringBuilder Challenges = new StringBuilder();
	private static Map<Integer,Player> 	Persos	= new TreeMap<Integer,Player>();
	private static Map<Short,Gmap> 	Cartes	= new TreeMap<Short,Gmap>();
	private static Map<Integer,Objects> 	Objets	= new TreeMap<Integer,Objects>();
	private static Map<Integer,ExpLevel> ExpLevels = new TreeMap<Integer, ExpLevel>();
	private static Map<Integer,Spell>	Sorts = new TreeMap<Integer,Spell>();
	private static Map<Integer,ObjTemplate> ObjTemplates = new TreeMap<Integer,ObjTemplate>();
	private static Map<Integer,Monster> MobTemplates = new TreeMap<Integer,Monster>();
	private static Map<Integer,NpcTemplates> NPCTemplates = new TreeMap<Integer,NpcTemplates>();
	private static Map<Integer,NPC_question> NPCQuestions = new TreeMap<Integer,NPC_question>();
	private static Map<Integer,NPC_reponse> NPCReponses = new TreeMap<Integer,NPC_reponse>();
	private static Map<Integer,IOTemplate> IOTemplate = new TreeMap<Integer,IOTemplate>();
	private static Map<Integer,Mount> Dragodindes = new TreeMap<Integer,Mount>();
	private static Map<Integer,SuperArea> SuperAreas = new TreeMap<Integer,SuperArea>();
	private static Map<Integer,Area> Areas = new TreeMap<Integer,Area>();
	private static Map<Integer,SubArea> SubAreas = new TreeMap<Integer,SubArea>();
	private static Map<Integer,Job> Job = new TreeMap<Integer,Job>();
	private static Map<Integer,ArrayList<Couple<Integer,Integer>>> Crafts = new TreeMap<Integer,ArrayList<Couple<Integer,Integer>>>();
	private static Map<Integer,ItemSet> ItemSets = new TreeMap<Integer,ItemSet>();
	private static Map<Integer,Guild> Guildes = new TreeMap<Integer,Guild>();
	private static Map<Integer,AuctionHouse> Hdvs = new TreeMap<Integer,AuctionHouse>();
	private static Map<Integer,Map<Integer,ArrayList<HdvEntry>>> _hdvsItems = new HashMap<Integer,Map<Integer,ArrayList<HdvEntry>>>();	//Contient tout les items en ventes des comptes dans le format<compteID,<hdvID,items<>>>
	private static Map<Integer,Player> Married = new TreeMap<Integer,Player>(); 
	private static Map<Integer,Hustle> Animations = new TreeMap<Integer,Hustle>();
	private static Map<Short,Gmap.MountPark> MountPark = new TreeMap<Short,Gmap.MountPark>();
	private static Map<Integer,Trunk> Trunks = new TreeMap<Integer,Trunk>();
	private static Map<Integer,Collector> Percepteurs = new TreeMap<Integer,Collector>();
	private static Map<Integer,House> Houses = new TreeMap<Integer,House>();
	private static Map<Short,Collection<Integer>> Seller	= new TreeMap<Short,Collection<Integer>>();
	public static Map<Integer,StatsMetier> upAlchi = new TreeMap<Integer,StatsMetier>();
	public static Map<Integer,StatsMetier> upBrico = new TreeMap<Integer,StatsMetier>();
	public static Map<Integer,StatsMetier> upCM = new TreeMap<Integer,StatsMetier>();
	public static Map<Integer,StatsMetier> upB = new TreeMap<Integer,StatsMetier>();
	public static Map<Integer,StatsMetier> upFE = new TreeMap<Integer,StatsMetier>();
	public static Map<Integer,StatsMetier> upSA = new TreeMap<Integer,StatsMetier>();
	public static Map<Integer,StatsMetier> upFM = new TreeMap<Integer,StatsMetier>();
	public static Map<Integer,StatsMetier> upCo = new TreeMap<Integer,StatsMetier>();
	public static Map<Integer,StatsMetier> upBi = new TreeMap<Integer,StatsMetier>(); //Bijou
	public static Map<Integer,StatsMetier> upFD = new TreeMap<Integer,StatsMetier>();
	public static Map<Integer,StatsMetier> upSB = new TreeMap<Integer,StatsMetier>();
	public static Map<Integer,StatsMetier> upSBg = new TreeMap<Integer,StatsMetier>(); //S baguette
	public static Map<Integer,StatsMetier> upFP = new TreeMap<Integer,StatsMetier>();
	public static Map<Integer,StatsMetier> upM = new TreeMap<Integer,StatsMetier>();
	public static Map<Integer,StatsMetier> upBou = new TreeMap<Integer,StatsMetier>();
	public static Map<Integer,StatsMetier> upT = new TreeMap<Integer,StatsMetier>();
	public static Map<Integer,StatsMetier> upP = new TreeMap<Integer,StatsMetier>();
	public static Map<Integer,StatsMetier> upFH = new TreeMap<Integer,StatsMetier>();
	public static Map<Integer,StatsMetier> upFPc = new TreeMap<Integer,StatsMetier>(); // Pêcheurman... 42.. Sydney... avenue Walaby
	public static Map<Integer,StatsMetier> upC = new TreeMap<Integer,StatsMetier>();//Chasseurs
	public static Map<Integer,StatsMetier> upFMD = new TreeMap<Integer,StatsMetier>();
	public static Map<Integer,StatsMetier> upFME = new TreeMap<Integer,StatsMetier>();
	public static Map<Integer,StatsMetier> upFMM = new TreeMap<Integer,StatsMetier>();
	public static Map<Integer,StatsMetier> upFMP = new TreeMap<Integer,StatsMetier>();
	public static Map<Integer,StatsMetier> upFMH = new TreeMap<Integer,StatsMetier>();
	public static Map<Integer,StatsMetier> upSMA = new TreeMap<Integer,StatsMetier>();
	public static Map<Integer,StatsMetier> upSMB = new TreeMap<Integer,StatsMetier>();
	public static Map<Integer,StatsMetier> upSMBg = new TreeMap<Integer,StatsMetier>();
	public static Map<Integer,StatsMetier> upBouc = new TreeMap<Integer,StatsMetier>();
	public static Map<Integer,StatsMetier> upPO = new TreeMap<Integer,StatsMetier>(); // Poissonniers.
	public static Map<Integer,StatsMetier> upFBou = new TreeMap<Integer,StatsMetier>();
	public static Map<Integer,StatsMetier> upJM = new TreeMap<Integer,StatsMetier>(); //Joaillo
	public static Map<Integer,StatsMetier> upCRM = new TreeMap<Integer,StatsMetier>();//Cordomages
	public static ArrayList<Short> restrictedMaps = null;
	private static Map<Integer, Prism> Prismes = new TreeMap<Integer, Prism>(); //Prismes
	public final static HashMap<String, Gmap> cartesByPos = new HashMap<String, Gmap>();
	
	 
	private static int nextHdvID;	//Contient le derniere ID utilisé pour crée un HDV, pour obtenir un ID non utilisé il faut impérativement l'incrémenter
	private static int nextLigneID;	//Contient le derniere ID utilisé pour crée une ligne dans un HDV
	
	private static int saveTry = 1;
	//Statut du serveur 1: accesible; 0: inaccesible; 2: sauvegarde
	private static short _state = 1;
	
	private static byte _GmAccess = 0;
	
	private static int nextObjetID; //Contient le derniere ID utilisé pour crée un Objet
	
	
	
	public static class Drop
	{
		private int _itemID;
		private int _prosp;
		private float _taux;
		private int _max;
		
		public Drop(int itm,int p,float t,int m)
		{
			_itemID = itm;
			_prosp = p;
			_taux = t;
			_max = m;
		}
		public void setMax(int m)
		{
			_max = m;
		}
		public int get_itemID() {
			return _itemID;
		}

		public int getMinProsp() {
			return _prosp;
		}

		public float get_taux() {
			return _taux;
		}

		public int get_max() {
			return _max;
		}
	}

	public static class ItemSet
	{
		private int _id;
		private ArrayList<ObjTemplate> _itemTemplates = new ArrayList<ObjTemplate>();
		private ArrayList<Stats> _bonuses = new ArrayList<Stats>();
		
		public ItemSet (int id,String items, String bonuses)
		{
			_id = id;
			//parse items String
			for(String str : items.split(","))
			{
				try
				{
					ObjTemplate t = World.getObjTemplate(Integer.parseInt(str.trim()));
					if(t == null)continue;
					_itemTemplates.add(t);
				}catch(Exception e){};
			}
			
			//on ajoute un bonus vide pour 1 item
			_bonuses.add(new Stats());
			//parse bonuses String
			for(String str : bonuses.split(";"))
			{
				Stats S = new Stats();
				//séparation des bonus pour un même nombre d'item
				for(String str2 : str.split(","))
				{
					try
					{
						String[] infos = str2.split(":");
						int stat = Integer.parseInt(infos[0]);
						int value = Integer.parseInt(infos[1]);
						//on ajoute a la stat
						S.addOneStat(stat, value);
					}catch(Exception e){};
				}
				//on ajoute la stat a la liste des bonus
				_bonuses.add(S);
			}
		}

		public int getId()
		{
			return _id;
		}
		
		public Stats getBonusStatByItemNumb(int numb)
		{
			if(numb>_bonuses.size())return new Stats();
			return _bonuses.get(numb-1);
		}
		
		public ArrayList<ObjTemplate> getItemTemplates()
		{
			return _itemTemplates;
		}
	}
	
	 public static class Area {
			private int _id;
			private SuperArea _superArea;
			private String _nom;
			private ArrayList<SubArea> _subAreas = new ArrayList<SubArea>();
			private int _alignement;
			public static int _bontas = 0;
			public static int _brakmars = 0;
			private int _Prisme = 0;
			
			public Area(int id, int superArea, String nom, int alignement, int Prisme) {
				_id = id;
				_nom = nom;
				_superArea = World.getSuperArea(superArea);
				if (_superArea == null) {
					_superArea = new SuperArea(superArea);
					World.addSuperArea(_superArea);
				}
				_alignement = 0;
				_Prisme = Prisme;
				if (World.getPrisme(Prisme) != null) {
					_alignement = alignement;
					_Prisme = Prisme;
				}
				if (_alignement == 1)
					_bontas++;
				else if (_alignement == 2)
					_brakmars++;
			}
			
			public static int subareasBontas() {
				return _bontas;
			}
			
			public static int subareasBrakmars() {
				return _brakmars;
			}
			
			public int getalignement() {
				return _alignement;
			}
			
			public int getPrismeID() {
				return _Prisme;
			}
			
			public void setPrismeID(int Prisme) {
				_Prisme = Prisme;
			}
			
			public void setalignement(int alignement) {
				if (_alignement == 1 && alignement == -1)
					_bontas--;
				else if (_alignement == 2 && alignement == -1)
					_brakmars--;
				else if (_alignement == -1 && alignement == 1)
					_bontas++;
				else if (_alignement == -1 && alignement == 2)
					_brakmars++;
				_alignement = alignement;
			}
			
			public String getnom() {
				return _nom;
			}
			
			public int getID() {
				return _id;
			}
			
			public SuperArea getSuperArea() {
				return _superArea;
			}
			
			public void addSubArea(SubArea sa) {
				_subAreas.add(sa);
			}
			
			public ArrayList<SubArea> getSubAreas() {
				return _subAreas;
			}
			
			public ArrayList<Gmap> getMaps() {
				ArrayList<Gmap> gmap = new ArrayList<Gmap>();
				for (SubArea SA : _subAreas)
					gmap.addAll(SA.getCartes());
				return gmap;
			}
		}
	
	 public static class SubArea {
			private int _id;
			private Area _area;
			private int _alignement;
			private String _nom;
			private ArrayList<Gmap> _Cartes = new ArrayList<Gmap>();
			private boolean _canConquest;
			private int _Prisme;
			public static int _bontas = 0;
			public static int _brakmars = 0;
			
			public SubArea(int id, int areaID, int alignement, String nom, int conquistable, int Prisme) {
				_id = id;
				_nom = nom;
				_area = World.getArea(areaID);
				_alignement = alignement;
				_canConquest = conquistable == 0;
				_Prisme = Prisme;
				if (World.getPrisme(Prisme) != null) {
					_alignement = alignement;
					_Prisme = Prisme;
				}
				if (_alignement == 1)
					_bontas++;
				else if (_alignement == 2)
					_brakmars++;
			}
			
			public String getnom() {
				return _nom;
			}
			
			public int getPrismeID() {
				return _Prisme;
			}
			
			public void setPrismeID(int Prisme) {
				_Prisme = Prisme;
			}
			
			public boolean getConquistable() {
				return _canConquest;
			}
			
			public int getID() {
				return _id;
			}
			
			public Area getArea() {
				return _area;
			}
			
			public int getalignement() {
				return _alignement;
			}
			
			public void setalignement(int alignement) {
				if (_alignement == 1 && alignement == -1)
					_bontas--;
				else if (_alignement == 2 && alignement == -1)
					_brakmars--;
				else if (_alignement == -1 && alignement == 1)
					_bontas++;
				else if (_alignement == -1 && alignement == 2)
					_brakmars++;
				_alignement = alignement;
			}
			
			public ArrayList<Gmap> getCartes() {
				return _Cartes;
			}
			
			public void addCarte(Gmap Carte) {
				_Cartes.add(Carte);
			}
			
			public static int subareasBontas() {
				return _bontas;
			}
			
			public static int subareasBrakmars() {
				return _brakmars;
			}
		}

		public static class SuperArea {
			private int _id;
			private ArrayList<Area> _areas = new ArrayList<Area>();
			
			public SuperArea(int a_id) {
				_id = a_id;
			}
			
			public void addArea(Area A) {
				_areas.add(A);
			}
			
			public int getID() {
				return _id;
			}
		}
	
	public static class Couple<L,R>
	{
	    public L first;
	    public R second;

	    public Couple(L s, R i)
	    {
	         this.first = s;
	         this.second = i;
	    }
	}

	public static class IOTemplate
	{
		private int _id;
		private int _respawnTime;
		private int _duration;
		private int _unk;
		private boolean _walkable;
		
		public IOTemplate(int a_i,int a_r,int a_d,int a_u, boolean a_w)
		{
			_id = a_i;
			_respawnTime = a_r;
			_duration = a_d;
			_unk = a_u;
			_walkable = a_w;
		}
		
		public int getId() {
			return _id;
		}	
		public boolean isWalkable() {
			return _walkable;
		}

		public int getRespawnTime() {
			return _respawnTime;
		}
		public int getDuration() {
			return _duration;
		}
		public int getUnk() {
			return _unk;
		}
	}
	
	public static class Exchange
	{
		private Player perso1;
		private Player perso2;
		private long kamas1 = 0;
		private long kamas2 = 0;
		private ArrayList<Couple<Integer,Integer>> items1 = new ArrayList<Couple<Integer,Integer>>();
		private ArrayList<Couple<Integer,Integer>> items2 = new ArrayList<Couple<Integer,Integer>>();
		private boolean ok1;
		private boolean ok2;
		
		public Exchange(Player p1, Player p2)
		{
			perso1 = p1;
			perso2 = p2;
		}
		
		synchronized public long getKamas(int guid)
		{
			int i = 0;
			if(perso1.get_GUID() == guid)
				i = 1;
			else if(perso2.get_GUID() == guid)
				i = 2;
			
			if(i == 1)
				return kamas1;
			else if (i == 2)
				return kamas2;
			return 0;
		}
		
		synchronized public void toogleOK(int guid)
		{
			int i = 0;
			if(perso1.get_GUID() == guid)
				i = 1;
			else if(perso2.get_GUID() == guid)
				i = 2;
			
			if(i == 1)
			{
				ok1 = !ok1;
				SocketManager.GAME_SEND_EXCHANGE_OK(perso1.get_compte().getGameThread().get_out(),ok1,guid);
				SocketManager.GAME_SEND_EXCHANGE_OK(perso2.get_compte().getGameThread().get_out(),ok1,guid);
			}
			else if (i == 2)
			{
				ok2 = !ok2;
				SocketManager.GAME_SEND_EXCHANGE_OK(perso1.get_compte().getGameThread().get_out(),ok2,guid);
				SocketManager.GAME_SEND_EXCHANGE_OK(perso2.get_compte().getGameThread().get_out(),ok2,guid);
			}
			else 
				return;
			
			
			if(ok1 && ok2)
				apply();
		}
		
		synchronized public void setKamas(int guid, long k)
		{
			ok1 = false;
			ok2 = false;
			
			int i = 0;
			if(perso1.get_GUID() == guid)
				i = 1;
			else if(perso2.get_GUID() == guid)
				i = 2;
			SocketManager.GAME_SEND_EXCHANGE_OK(perso1.get_compte().getGameThread().get_out(),ok1,perso1.get_GUID());
			SocketManager.GAME_SEND_EXCHANGE_OK(perso2.get_compte().getGameThread().get_out(),ok1,perso1.get_GUID());
			SocketManager.GAME_SEND_EXCHANGE_OK(perso1.get_compte().getGameThread().get_out(),ok2,perso2.get_GUID());
			SocketManager.GAME_SEND_EXCHANGE_OK(perso2.get_compte().getGameThread().get_out(),ok2,perso2.get_GUID());
			
			if(i == 1)
			{
				kamas1 = k;
				SocketManager.GAME_SEND_EXCHANGE_MOVE_OK(perso1, 'G', "", k+"");
				SocketManager.GAME_SEND_EXCHANGE_OTHER_MOVE_OK(perso2.get_compte().getGameThread().get_out(), 'G', "", k+"");
			}else if (i == 2)
			{
				kamas2 = k;
				SocketManager.GAME_SEND_EXCHANGE_OTHER_MOVE_OK(perso1.get_compte().getGameThread().get_out(), 'G', "", k+"");
				SocketManager.GAME_SEND_EXCHANGE_MOVE_OK(perso2, 'G', "", k+"");	
			}
		}
		
		synchronized public void cancel()
		{
			if(perso1.get_compte() != null)if(perso1.get_compte().getGameThread() != null)SocketManager.GAME_SEND_EV_PACKET(perso1.get_compte().getGameThread().get_out());
			if(perso2.get_compte() != null)if(perso2.get_compte().getGameThread() != null)SocketManager.GAME_SEND_EV_PACKET(perso2.get_compte().getGameThread().get_out());
			perso1.set_isTradingWith(0);
			perso2.set_isTradingWith(0);
			perso1.setCurExchange(null);
			perso2.setCurExchange(null);
		}
		
		synchronized public void apply()
		{
			//Gestion des Kamas
			perso1.addKamas((-kamas1+kamas2));
			perso2.addKamas((-kamas2+kamas1));
			for(Couple<Integer, Integer> couple : items1)
			{
				if(couple.second == 0)continue;
				if(!perso1.hasItemGuid(couple.first))//Si le perso n'a pas l'item (Ne devrait pas arriver)
				{
					couple.second = 0;//On met la quantité a 0 pour éviter les problemes
					continue;
				}	
				Objects obj = World.getObjet(couple.first);
				if((obj.getQuantity() - couple.second) <1)//S'il ne reste plus d'item apres l'échange
				{
					perso1.removeItem(couple.first);
					couple.second = obj.getQuantity();
					SocketManager.GAME_SEND_REMOVE_ITEM_PACKET(perso1, couple.first);
					if(!perso2.addObjet(obj, true))//Si le joueur avait un item similaire
						World.removeItem(couple.first);//On supprime l'item inutile
				}else
				{
					obj.setQuantity(obj.getQuantity()-couple.second);
					SocketManager.GAME_SEND_OBJECT_QUANTITY_PACKET(perso1, obj);
					Objects newObj = Objects.getCloneObjet(obj, couple.second);
					if(perso2.addObjet(newObj, true))//Si le joueur n'avait pas d'item similaire
						World.addObjet(newObj,true);//On ajoute l'item au World
				}
			}
			for(Couple<Integer, Integer> couple : items2)
			{
				if(couple.second == 0)continue;
				if(!perso2.hasItemGuid(couple.first))//Si le perso n'a pas l'item (Ne devrait pas arriver)
				{
					couple.second = 0;//On met la quantité a 0 pour éviter les problemes
					continue;
				}	
				Objects obj = World.getObjet(couple.first);
				if((obj.getQuantity() - couple.second) <1)//S'il ne reste plus d'item apres l'échange
				{
					perso2.removeItem(couple.first);
					couple.second = obj.getQuantity();
					SocketManager.GAME_SEND_REMOVE_ITEM_PACKET(perso2, couple.first);
					if(!perso1.addObjet(obj, true))//Si le joueur avait un item similaire
						World.removeItem(couple.first);//On supprime l'item inutile
				}else
				{
					obj.setQuantity(obj.getQuantity()-couple.second);
					SocketManager.GAME_SEND_OBJECT_QUANTITY_PACKET(perso2, obj);
					Objects newObj = Objects.getCloneObjet(obj, couple.second);
					if(perso1.addObjet(newObj, true))//Si le joueur n'avait pas d'item similaire
						World.addObjet(newObj,true);//On ajoute l'item au World
				}
			}
			//Fin
			perso1.set_isTradingWith(0);
			perso2.set_isTradingWith(0);
			perso1.setCurExchange(null);
			perso2.setCurExchange(null);
			SocketManager.GAME_SEND_Ow_PACKET(perso1);
			SocketManager.GAME_SEND_Ow_PACKET(perso2);
			SocketManager.GAME_SEND_STATS_PACKET(perso1);
			SocketManager.GAME_SEND_STATS_PACKET(perso2);
			SocketManager.GAME_SEND_EXCHANGE_VALID(perso1.get_compte().getGameThread().get_out(),'a');
			SocketManager.GAME_SEND_EXCHANGE_VALID(perso2.get_compte().getGameThread().get_out(),'a');	
			SQLManager.SAVE_PERSONNAGE(perso1,true);
			SQLManager.SAVE_PERSONNAGE(perso2,true);
		}

		synchronized public void addItem(int guid, int qua, int pguid)
		{
			ok1 = false;
			ok2 = false;
			
			Objects obj = World.getObjet(guid);
			int i = 0;
			
			if(perso1.get_GUID() == pguid) i = 1;
			if(perso2.get_GUID() == pguid) i = 2;
			
			if(qua == 1) qua = 1;
			String str = guid+"|"+qua;
			if(obj == null)return;
			String add = "|"+obj.getTemplate().getID()+"|"+obj.parseStatsString();
			SocketManager.GAME_SEND_EXCHANGE_OK(perso1.get_compte().getGameThread().get_out(),ok1,perso1.get_GUID());
			SocketManager.GAME_SEND_EXCHANGE_OK(perso2.get_compte().getGameThread().get_out(),ok1,perso1.get_GUID());
			SocketManager.GAME_SEND_EXCHANGE_OK(perso1.get_compte().getGameThread().get_out(),ok2,perso2.get_GUID());
			SocketManager.GAME_SEND_EXCHANGE_OK(perso2.get_compte().getGameThread().get_out(),ok2,perso2.get_GUID());
			if(i == 1)
			{
				Couple<Integer,Integer> couple = getCoupleInList(items1,guid);
				if(couple != null)
				{
					couple.second += qua;
					SocketManager.GAME_SEND_EXCHANGE_MOVE_OK(perso1, 'O', "+", ""+guid+"|"+couple.second);
					SocketManager.GAME_SEND_EXCHANGE_OTHER_MOVE_OK(perso2.get_compte().getGameThread().get_out(), 'O', "+", ""+guid+"|"+couple.second+add);
					return;
				}
				SocketManager.GAME_SEND_EXCHANGE_MOVE_OK(perso1, 'O', "+", str);
				SocketManager.GAME_SEND_EXCHANGE_OTHER_MOVE_OK(perso2.get_compte().getGameThread().get_out(), 'O', "+", str+add);	
				items1.add(new Couple<Integer,Integer>(guid,qua));
			}else if(i == 2)
			{
				Couple<Integer,Integer> couple = getCoupleInList(items2,guid);
				if(couple != null)
				{
					couple.second += qua;
					SocketManager.GAME_SEND_EXCHANGE_MOVE_OK(perso2, 'O', "+", ""+guid+"|"+couple.second);
					SocketManager.GAME_SEND_EXCHANGE_OTHER_MOVE_OK(perso1.get_compte().getGameThread().get_out(), 'O', "+", ""+guid+"|"+couple.second+add);
					return;
				}
				SocketManager.GAME_SEND_EXCHANGE_MOVE_OK(perso2, 'O', "+", str);
				SocketManager.GAME_SEND_EXCHANGE_OTHER_MOVE_OK(perso1.get_compte().getGameThread().get_out(), 'O', "+", str+add);
				items2.add(new Couple<Integer,Integer>(guid,qua));
			}
		}

		
		synchronized public void removeItem(int guid, int qua, int pguid)
		{
			int i = 0;
			if(perso1.get_GUID() == pguid)
				i = 1;
			else if(perso2.get_GUID() == pguid)
				i = 2;
			ok1 = false;
			ok2 = false;
			
			SocketManager.GAME_SEND_EXCHANGE_OK(perso1.get_compte().getGameThread().get_out(),ok1,perso1.get_GUID());
			SocketManager.GAME_SEND_EXCHANGE_OK(perso2.get_compte().getGameThread().get_out(),ok1,perso1.get_GUID());
			SocketManager.GAME_SEND_EXCHANGE_OK(perso1.get_compte().getGameThread().get_out(),ok2,perso2.get_GUID());
			SocketManager.GAME_SEND_EXCHANGE_OK(perso2.get_compte().getGameThread().get_out(),ok2,perso2.get_GUID());
			
			Objects obj = World.getObjet(guid);
			if(obj == null)return;
			String add = "|"+obj.getTemplate().getID()+"|"+obj.parseStatsString();
			if(i == 1)
			{
				Couple<Integer,Integer> couple = getCoupleInList(items1,guid);
				int newQua = couple.second - qua;
				if(newQua <1)//Si il n'y a pu d'item
				{
					items1.remove(couple);
					SocketManager.GAME_SEND_EXCHANGE_MOVE_OK(perso1, 'O', "-", ""+guid);
					SocketManager.GAME_SEND_EXCHANGE_OTHER_MOVE_OK(perso2.get_compte().getGameThread().get_out(), 'O', "-", ""+guid);
				}else
				{
					couple.second = newQua;
					SocketManager.GAME_SEND_EXCHANGE_MOVE_OK(perso1, 'O', "+", ""+guid+"|"+newQua);
					SocketManager.GAME_SEND_EXCHANGE_OTHER_MOVE_OK(perso2.get_compte().getGameThread().get_out(), 'O', "+", ""+guid+"|"+newQua+add);
				}
			}else if(i ==2)
			{
				Couple<Integer,Integer> couple = getCoupleInList(items2,guid);
				int newQua = couple.second - qua;
				
				if(newQua <1)//Si il n'y a pu d'item
				{
					items2.remove(couple);
					SocketManager.GAME_SEND_EXCHANGE_OTHER_MOVE_OK(perso1.get_compte().getGameThread().get_out(), 'O', "-", ""+guid);
					SocketManager.GAME_SEND_EXCHANGE_MOVE_OK(perso2, 'O', "-", ""+guid);
				}else
				{
					couple.second = newQua;
					SocketManager.GAME_SEND_EXCHANGE_OTHER_MOVE_OK(perso1.get_compte().getGameThread().get_out(), 'O', "+", ""+guid+"|"+newQua+add);
					SocketManager.GAME_SEND_EXCHANGE_MOVE_OK(perso2, 'O', "+", ""+guid+"|"+newQua);
				}
			}
		}

		synchronized private Couple<Integer, Integer> getCoupleInList(ArrayList<Couple<Integer, Integer>> items,int guid)
		{
			for(Couple<Integer, Integer> couple : items)
			{
				if(couple.first == guid)
					return couple;
			}
			return null;
		}
		
		public synchronized int getQuaItem(int itemID, int playerGuid)
		{
			ArrayList<Couple<Integer, Integer>> items;
			if(perso1.get_GUID() == playerGuid)
				items = items1;
			else
				items = items2;
			
			for(Couple<Integer, Integer> curCoupl : items)
			{
				if(curCoupl.first == itemID)
				{
					return curCoupl.second;
				}
			}
			
			return 0;
		}
		
	}

	public static class ExpLevel
	{
		public long perso;
		public int metier;
		public int dinde;
		public int pvp;
		public long guilde;
		
		public ExpLevel(long c, int m, int d, int p)
		{
			perso = c;
			metier = m;
			dinde = d;
			pvp = p;
			guilde = perso*10;
		}
		
	}
	
	public static void createWorld()
	{
		Cmd.println(">Static datas");
		Main.printDebug("Loading levels: Successfully !");
		if (!Config.SMALL_DEBUG)
			Main.startedHeader(3);
		SQLManager.LOAD_EXP();
		Main.printDebug("Loading spells: Successfully !");
		if (!Config.SMALL_DEBUG)
			Main.startedHeader(6);
		SQLManager.LOAD_SORTS();
		Main.printDebug("Loading monsters: Successfully !");
		if (!Config.SMALL_DEBUG)
			Main.startedHeader(9);
		SQLManager.LOAD_MOB_TEMPLATE();
		Main.printDebug("Loading template of items: Successfully !");
		if (!Config.SMALL_DEBUG)
			Main.startedHeader(12);
		SQLManager.LOAD_OBJ_TEMPLATE();
		Main.printDebug("Loading NPC: Successfully !");
		if (!Config.SMALL_DEBUG)
			Main.startedHeader(15);
		SQLManager.LOAD_NPC_TEMPLATE();
		Main.printDebug("Loading NPC questions: Successfully !");
		if (!Config.SMALL_DEBUG)
			Main.startedHeader(18);
		SQLManager.LOAD_NPC_QUESTIONS();
		Main.printDebug("Loading NPC answer: Successfully !");
		if (!Config.SMALL_DEBUG)
			Main.startedHeader(21);
		SQLManager.LOAD_NPC_ANSWERS();
		Main.printDebug("Loading areas: Successfully !");
		if (!Config.SMALL_DEBUG)
			Main.startedHeader(24);
		SQLManager.LOAD_AREA();
		Main.printDebug("Loading sub-Areas: Successfully !");
		if (!Config.SMALL_DEBUG)
			Main.startedHeader(27);
		SQLManager.LOAD_SUBAREA();
		Main.printDebug("Loading ateractive Objects: Successfully !");
		if (!Config.SMALL_DEBUG)
			Main.startedHeader(30);
		SQLManager.LOAD_IOTEMPLATE();
		Main.printDebug("Loading recipes: Successfully !");
		if (!Config.SMALL_DEBUG)
			Main.startedHeader(33);
		SQLManager.LOAD_ITEMSETS();
		Main.printDebug("Loading maps...");
		if (!Config.SMALL_DEBUG)
			Main.startedHeader(70);
		SQLManager.LOAD_MAPS();
		SQLManager.LOAD_PRISMES();
		SQLManager.LOAD_COMMANDS();
		SQLManager.LOAD_GMCOMMANDS();
		Main.printDebug("Loading Triggers: Successfully !");
		if (!Config.SMALL_DEBUG)
			Main.startedHeader(73);
		SQLManager.LOAD_CRAFTS();
		Main.printDebug("Loading jobs: Successfully !");
		if (!Config.SMALL_DEBUG)
			Main.startedHeader(76);
		SQLManager.LOAD_JOBS();
		Main.printDebug("Loading panoply: Successfully !");
		if (!Config.SMALL_DEBUG)
			Main.startedHeader(79);
		SQLManager.LOAD_TRIGGERS();
		Main.printDebug("Loading endFights: Successfully !");
		if (!Config.SMALL_DEBUG)
			Main.startedHeader(80);
		SQLManager.LOAD_ENDFIGHT_ACTIONS();
		Main.printDebug("Loading NPC created: Successfully !");
		if (!Config.SMALL_DEBUG)
			Main.startedHeader(82);
		SQLManager.LOAD_NPCS();
		Main.printDebug("Loading action Objects: Successfully !");
		if (!Config.SMALL_DEBUG)
			Main.startedHeader(83);
		SQLManager.LOAD_ITEM_ACTIONS();
		Main.printDebug("Loading Drops:  Successfully !");
		if (!Config.SMALL_DEBUG)
			Main.startedHeader(85);
		SQLManager.LOAD_DROPS();
		Main.printDebug("Loading animations:  Successfully !");
		if (!Config.SMALL_DEBUG)
			Main.startedHeader(86);
		SQLManager.LOAD_ANIMATIONS();
		
		Cmd.println(">Dynamic datas");
		Main.printDebug("Logged 0 for All:  Successfully !\n");
		if (!Config.SMALL_DEBUG)
			Main.startedHeader(87);
		SQLManager.LOGGED_ZERO();
		Main.printDebug("Loading items:  Successfully !\n");
		if (!Config.SMALL_DEBUG)
			Main.startedHeader(88);
		SQLManager.LOAD_ITEMS_FULL();
		Main.printDebug("Loading accounts:  Successfully !\n");
		if (!Config.SMALL_DEBUG)
			Main.startedHeader(89);
		SQLManager.LOAD_COMPTES();
		Main.printDebug("Loading characters:  Successfully !\n");
		if (!Config.SMALL_DEBUG)
			Main.startedHeader(90);
		SQLManager.LOAD_PERSOS();
	    Main.printDebug("Loading guilds:  Successfully !\n");
	    if (!Config.SMALL_DEBUG)
			Main.startedHeader(91);
		SQLManager.LOAD_GUILDS();
		Main.printDebug("Loading mounts:  Successfully !\n");
		if (!Config.SMALL_DEBUG)
			Main.startedHeader(92);
		SQLManager.LOAD_MOUNTS();
		Main.printDebug("Loading challenges:  Successfully !\n");
		if (!Config.SMALL_DEBUG)
			Main.startedHeader(93);
		SQLManager.LOAD_CHALLENGES();
		Main.printDebug("Loading guild members:  Successfully !\n");
		if (!Config.SMALL_DEBUG)
			Main.startedHeader(94);
		SQLManager.LOAD_GUILD_MEMBERS();
		Main.printDebug("Loading enclosure:  Successfully !\n");
		if (!Config.SMALL_DEBUG)
			Main.startedHeader(95);
		SQLManager.LOAD_MOUNTPARKS();
		Main.printDebug("Loading collectors:  Successfully !\n");
		if (!Config.SMALL_DEBUG)
			Main.startedHeader(96);
		SQLManager.LOAD_PERCEPTEURS();
		Main.printDebug("Loading houses:  Successfully !\n");
		if (!Config.SMALL_DEBUG)
			Main.startedHeader(97);
		SQLManager.LOAD_HOUSES();
		Main.printDebug("Loading safes:  Successfully !\n");
		if (!Config.SMALL_DEBUG)
			Main.startedHeader(98);
		SQLManager.LOAD_TRUNK();
		Main.printDebug("Loading zaaps:  Successfully !\n");
		if (!Config.SMALL_DEBUG)
			Main.startedHeader(99);
		SQLManager.LOAD_ZAAPS();
		Main.printDebug("Loading zaapis:  Successfully !\n");
		if (!Config.SMALL_DEBUG)
			Main.startedHeader(100);
		Team.loadTeams();
		SQLManager.LOAD_RAPIDSTUFFS();
		SQLManager.LOAD_ZAAPIS();
		Main.printDebug("Loading BAN_IP:  Successfully !\n");
		SQLManager.LOAD_BANIP();
		Main.printDebug("Loading HDV:  Successfully !\n");
		SQLManager.LOAD_HDVS();
		SQLManager.LOAD_HDVS_ITEMS();
		Main.printDebug("Deleting mounts on map 8747 :  Successfully !\n");
        SQLManager.RESET_MOUNTPARKS();
		nextObjetID = SQLManager.getNextObjetID();
	}
	
	public static Area getArea(int areaID)
	{
		return Areas.get(areaID);
	}

	public static SuperArea getSuperArea(int areaID)
	{
		return SuperAreas.get(areaID);
	}
	
	public static SubArea getSubArea(int areaID)
	{
		return SubAreas.get(areaID);
	}
	
	public static void addArea(Area area)
	{
		Areas.put(area.getID(), area);
	}
	
	public static void addSuperArea(SuperArea SA)
	{
		SuperAreas.put(SA.getID(), SA);
	}
	
	public static void addSubArea(SubArea SA)
	{
		SubAreas.put(SA.getID(), SA);
	}
	
	public static void addNPCreponse(NPC_reponse rep)
	{
		NPCReponses.put(rep.get_id(), rep);
	}
	
	public static NPC_reponse getNPCreponse(int guid)
	{
		return NPCReponses.get(guid);
	}
	
	public static int getExpLevelSize()
	{
		return ExpLevels.size();
	}
	
	public static void addExpLevel(int lvl,ExpLevel exp)
	{
		ExpLevels.put(lvl, exp);
	}
	
	public static Account getCompte(int guid)
	{
		return Comptes.get(guid);
	}
	
	public static void addNPCQuestion(NPC_question quest)
	{
		NPCQuestions.put(quest.get_id(), quest);
	}
	
	public static NPC_question getNPCQuestion(int guid)
	{
		return NPCQuestions.get(guid);
	}
	public static NpcTemplates getNPCTemplate(int guid)
	{
		return NPCTemplates.get(guid);
	}
	
	public static void addNpcTemplate(NpcTemplates temp)
	{
		NPCTemplates.put(temp.get_id(), temp);
	}
	
	public static Gmap getCarte(short id)
	{
		return Cartes.get(id);
	}
	
	public static void addCarte(Gmap map)
	  {
	    if (!Cartes.containsKey(Short.valueOf(map.get_id())))
	      Cartes.put(Short.valueOf(map.get_id()), map);
	    cartesByPos.put(map.getX() + "," + map.getY() + "," + map.getSubArea().getArea().getSuperArea().getID(), map);
	  }
	
	public static void delCarte(Gmap map) 
	{
		  if (Cartes.containsKey(map.get_id()))
			  Cartes.remove(map.get_id());
	}
	
	public static Account getCompteByName(String name)
	{
		return (ComptebyName.get(name.toLowerCase())!=null?Comptes.get(ComptebyName.get(name.toLowerCase())):null);
	}
	
	public static Player getPersonnage(int guid)
	{
		return Persos.get(guid);
	}
	
	public static void addAccount(Account compte)
	{
		Comptes.put(compte.get_GUID(), compte);
		ComptebyName.put(compte.get_name().toLowerCase(), compte.get_GUID());
	}
	
	public static void addChallenge(String chal)
	{	
		//ChalID,gainXP,gainDrop,gainParMob,Conditions;...
		if(!Challenges.toString().isEmpty())
			Challenges.append(";");
		Challenges.append(chal);
	}
	
	public static String getChallengeFromConditions(boolean sevEnn, boolean sevAll, boolean bothSex, boolean EvenEnn,boolean MoreEnn,boolean hasCaw,boolean hasChaf,boolean hasRoul,boolean hasArak, boolean isBoss)
	{
		String noBossChals = ";2;5;9;17;19;24;38;47;50;"; // ceux impossibles contre boss
		StringBuilder toReturn = new StringBuilder();
		boolean isFirst = true, isGood = false;
		int cond = 0;
		for(String chal : Challenges.toString().split(";"))
		{
			if(!isFirst && isGood)
				toReturn.append(";");
			isGood = true;
			cond = Integer.parseInt(chal.split(",")[4]);
			//Nécessite plusieurs ennemis
			if(((cond & 1) == 1) && !sevEnn)
				isGood = false;
			//Nécessite plusieurs alliés
			if((((cond>>1) & 1) == 1) && !sevAll)
				isGood = false;
			//Nécessite les deux sexes
			if((((cond>>2) & 1) == 1) && !sevAll)
				isGood = false;
			// Nécessite un nombre pair d'ennemis
			if((((cond>>3) & 1) == 1) && !sevAll)
				isGood = false;
			// Nécessite plus d'ennemis que d'alliés
			if((((cond>>4) & 1) == 1) && !sevAll)
				isGood = false;
			// Jardinier
			if(!hasCaw && (Integer.parseInt(chal.split(",")[0]) == 7))
				isGood = false;
			// Fossoyeur
			if(!hasChaf && (Integer.parseInt(chal.split(",")[0]) == 12))
				isGood = false;
			// Casino Royal
			if(!hasRoul && (Integer.parseInt(chal.split(",")[0]) == 14))
				isGood = false;
			// Araknophile
			if(!hasArak && (Integer.parseInt(chal.split(",")[0]) == 15))
				isGood = false;
			// Contre un boss de donjon
			if(noBossChals.contains(";"+chal.split(",")[0]+";"))
				isGood = false;
			if(isGood)
				toReturn.append(chal);
			isFirst = false;
		}
		return toReturn.toString();
	}
	
	public static ArrayList<String> getRandomChallenge(int nombreChal, String challenges)
	{
		String MovingChals = ";1;2;8;36;37;39;40;"; // Challenges de déplacements incompatibles
		boolean hasMovingChal = false;
		String TargetChals = ";3;4;10;25;31;32;34;35;38;42;"; // ceux qui ciblent
		boolean hasTargetChal = false;
		String SpellChals = ";5;6;9;11;19;20;24;41;"; // ceux qui obligent à caster spécialement
		boolean hasSpellChal = false;
		String KillerChals = ";28;29;30;44;45;46;48;"; // ceux qui disent qui doit tuer
		boolean hasKillerChal = false;
		String HealChals = ";18;43;"; // ceux qui empêchent de soigner
		boolean hasHealChal = false;
		
		int compteur = 0, i = 0;
		ArrayList<String> toReturn = new ArrayList<String>();
		String chal = new String();
		while(compteur < 100 && toReturn.size() < nombreChal) {
			
			compteur++;
			i = Formulas.getRandomValue(1, challenges.split(";").length);
			chal = challenges.split(";")[i-1]; // challenge au hasard dans la liste
			
			if(!toReturn.contains(chal)) {// si le challenge n'y était pas encore
				if(MovingChals.contains(";"+chal.split(",")[0]+";")) // s'il appartient à une liste 
					if(!hasMovingChal) { // et qu'aucun de la liste n'a été choisi déjà
						hasMovingChal = true;
						toReturn.add(chal);
						continue;
					} else continue;
				if(TargetChals.contains(";"+chal.split(",")[0]+";")) 
					if(!hasTargetChal) {
						hasTargetChal = true;
						toReturn.add(chal);
						continue;
					} else continue;
				if(SpellChals.contains(";"+chal.split(",")[0]+";")) 
					if(!hasSpellChal) {
						hasSpellChal = true;
						toReturn.add(chal);
						continue;
					} else continue;
				if(KillerChals.contains(";"+chal.split(",")[0]+";"))
					if(!hasKillerChal) {
						hasKillerChal = true;
						toReturn.add(chal);
						continue;
					} else continue;
				if(HealChals.contains(";"+chal.split(",")[0]+";"))
					if(!hasHealChal) {
						hasHealChal = true;
						toReturn.add(chal);
						continue;
					} else continue;
				toReturn.add(chal); // s'il n'appartient à aucune liste
					
			}
			compteur++;
		}
		//Main.printDebug(toReturn.toString());
		return toReturn;
	}

	public static void addAccountbyName(Account compte)
	{
		ComptebyName.put(compte.get_name(), compte.get_GUID());
	}

	public static void addPersonnage(Player perso)
	{
		synchronized(Persos)
		{
			Persos.put(perso.get_GUID(), perso);
		}
	}

	public static Player getPersoByName(String name)
	{
		ArrayList<Player> Ps = new ArrayList<Player>();
		synchronized(Persos)
		{
			Ps.addAll(Persos.values());
		}
		for(Player P : Ps)if(P.get_name().equalsIgnoreCase(name))return P;
		return null;
	}

	public static void deletePerso(Player perso)
	{
		if(perso.get_guild() != null)
		{
			if(perso.get_guild().getMembers().size() <= 1)//Il est tout seul dans la guilde : Supression
			{
				World.removeGuild(perso.get_guild().get_id());
			}else if(perso.getGuildMember().getRank() == 1)//On passe les pouvoir a celui qui a le plus de droits si il est meneur
			{
				int curMaxRight = 0;
				Player Meneur = null;
				for(Player newMeneur : perso.get_guild().getMembers())
				{
					if(newMeneur == perso) continue;
					if(newMeneur.getGuildMember().getRights() < curMaxRight)
					{
						Meneur = newMeneur;
					}
				}
				perso.get_guild().removeMember(perso);
				Meneur.getGuildMember().setRank(1);
			}else//Supression simple
			{
				perso.get_guild().removeMember(perso);
			}
		}
		perso.remove();//Supression BDD Perso, items, monture.
		World.unloadPerso(perso.get_GUID());//UnLoad du perso+item
	}

	public static String getSousZoneStateString()
	{
		String data = "";
		/* TODO: Sous Zone Alignement */
		return data;
	}
	
	public static long getPersoXpMin(int _lvl)
	{
		if(_lvl > getExpLevelSize()) 	_lvl = getExpLevelSize();
		if(_lvl < 1) 	_lvl = 1;
		return ExpLevels.get(_lvl).perso;
	}
	
	public static long getPersoXpMax(int _lvl)
	{
		if(_lvl >= getExpLevelSize()) 	_lvl = (getExpLevelSize()-1);
		if(_lvl <= 1)	 	_lvl = 1;
		return ExpLevels.get(_lvl+1).perso;
	}
	
	public static void addSort(Spell sort)
	{
		Sorts.put(sort.getSpellID(), sort);
	}

	public static void addObjTemplate(ObjTemplate obj)
	{
		ObjTemplates.put(obj.getID(), obj);
	}
	
	public static Spell getSort(int id)
	{
		return Sorts.get(id);
	}

	public static ObjTemplate getObjTemplate(int id)
	{
		return ObjTemplates.get(id);
	}
	
	public synchronized static int getNewItemGuid()
	{
		return nextObjetID++;
	}

	public static void addMobTemplate(int id,Monster mob)
	{
		MobTemplates.put(id, mob);
	}

	public static Monster getMonstre(int id)
	{
		return MobTemplates.get(id);
	}
	public static int countPersoOnMap(short mapid)
	{
		Gmap map = getCarte(mapid);
		if(map == null) return 0;
		if(map.getPersos() == null)return 0;
		return map.getPersos().size();
	}

	public static List<Player> getOnlinePersos()
	{
		Map<Integer,Player> persos = new TreeMap<Integer, Player>();
		synchronized(Persos)
		{
			persos.putAll(Persos);
		}
		List<Player> online = new ArrayList<Player>();
		for(Entry<Integer,Player> perso : persos.entrySet())
		{
			if(perso.getValue() != null && perso.getValue().isOnline() && perso.getValue().get_compte()!=null && perso.getValue().get_compte().getGameThread() != null)
			{
				if(perso.getValue().get_compte().getGameThread().get_out() != null)
				{
					online.add(perso.getValue());
				}
				else
				{
					World.verifyClone(perso.getValue());
				}
			}
		}
		return online;
	}

	public static void addObjet(Objects item, boolean saveSQL)
	{
		Objets.put(item.getGuid(), item);
		if(saveSQL)
			SQLManager.SAVE_NEW_ITEM(item);
	}
	public static Objects getObjet(int guid)
	{
		return Objets.get(guid);
	}

	public static void removeItem(int guid)
	{
		Objets.remove(guid);
		SQLManager.DELETE_ITEM(guid);
	}

	public static void addIOTemplate(IOTemplate IOT)
	{
		IOTemplate.put(IOT.getId(), IOT);
	}
	
	public static Mount getDragoByID(int id)
	{
		return Dragodindes.get(id);
	}
	
	public static void addDragodinde(Mount DD)
	{
		Dragodindes.put(DD.get_id(), DD);
	}
	public static void removeDragodinde(int DID)
	{
		Dragodindes.remove(DID);
	}
	public static void saveAll(Player saver)
	{
		GameSendThread _out = null;
		if(saver != null)
		_out = saver.get_compte().getGameThread().get_out();
		
		set_state((short)2);

		try
		{
			Cmd.print("\nSauvegarde en cours...\n", Color.RED);
			Config.isSaving = true;
			SQLManager.commitTransacts();
			SQLManager.TIMER(false);//Arrête le timer d'enregistrement SQL
			
			//Thread.sleep(10000);
			
			for(Player perso : Persos.values())
			{
				if(!perso.isOnline())continue;
				//Thread.sleep(10);//0.1 sec. pour 1 objets
				SQLManager.SAVE_PERSONNAGE(perso,true);//sauvegarde des persos et de leurs items
			}
			
			//	Thread.sleep(250);
			
			for(Guild guilde : Guildes.values())
			{
				//Thread.sleep(10);//0.1 sec. pour 1 guilde
				SQLManager.UPDATE_GUILD(guilde);
			}
			
			//Thread.sleep(250);
			
			for(Collector perco : Percepteurs.values())
			{
				if(perco.get_inFight()>0)continue;
				//Thread.sleep(10);//0.1 sec. pour 1 percepteur
				SQLManager.UPDATE_PERCO(perco);
			}
			
			//Thread.sleep(250);
			for (Prism Prisme : Prismes.values()) {
				boolean toDelete = true;
				for (SubArea subarea: SubAreas.values()){
					if (subarea.getPrismeID() == Prisme.getID())
						toDelete = false;
				}
				if (toDelete)
					SQLManager.DELETE_PRISME(Prisme.getID());
				else
					SQLManager.SAVE_PRISME(Prisme);
			}
			for(House house : Houses.values())
			{
				if(house.get_owner_id() > 0)
				{
					//Thread.sleep(100);//0.1 sec. pour 1 maison
					SQLManager.UPDATE_HOUSE(house);
				}
			}
			
			//Thread.sleep(250);
			
			for(Trunk t : Trunks.values())
			{
				if(t.get_owner_id() > 0)
				{
					//Thread.sleep(10);//0.1 sec. pour 1 coffre
					SQLManager.UPDATE_TRUNK(t);
				}
			}
			
			//Thread.sleep(250);
			
			for(Gmap.MountPark mp : MountPark.values())
			{
				if(mp.get_owner() > 0 || mp.get_owner() == -1)
				{
					//Thread.sleep(10);//0.1 sec. pour 1 enclo
					SQLManager.UPDATE_MOUNTPARK(mp);
				}
			}
			for (Area area : Areas.values()) {
				SQLManager.UPDATE_AREA(area);
			}
			for (SubArea subarea : SubAreas.values()) {
				SQLManager.UPDATE_SUBAREA(subarea);
			}
			//Thread.sleep(250);
			
			ArrayList<HdvEntry> toSave = new ArrayList<HdvEntry>();
			for(AuctionHouse curHdv : Hdvs.values())
			{
				toSave.addAll(curHdv.getAllEntry());
			}
			SQLManager.SAVE_HDVS_ITEMS(toSave);
			
			//Thread.sleep(100);
			
			Cmd.print("Sauvegarde effectuee avec succes !\n", Color.RED);
			
			set_state((short)1);
			//TODO : Rafraichir
			
		}catch(ConcurrentModificationException e)
		{
			if(saveTry < 10)
			{
				GameServer.addToLog("Nouvelle tentative de sauvegarde");
				if(saver != null && _out != null)
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, "Erreur. Nouvelle tentative de sauvegarde");
				saveTry++;
				saveAll(saver);
			}
			else
			{
				set_state((short)1);
				//TODO : Rafraichir 
				String mess = "Echec de la sauvegarde apres " + saveTry + " tentatives";
				if(saver != null && _out != null)
					SocketManager.GAME_SEND_CONSOLE_MESSAGE_PACKET(_out, mess);
				GameServer.addToLog(mess);
			}
				
		}catch(Exception e)
		{
			GameServer.addToLog("Erreur lors de la sauvegarde : " + e.getMessage());
			e.printStackTrace();
		}
		finally
		{
			SQLManager.commitTransacts();
			SQLManager.TIMER(true); //Redémarre le timer d'enregistrement SQL
			Config.isSaving = false;
			saveTry = 1;
		}
	}
	public static void RefreshAllMob()
	{
		SocketManager.GAME_SEND_MESSAGE_TO_ALL("Recharge des Mobs en cours, des latences peuvent survenir.", Config.CONFIG_MOTD_COLOR);
		for(Gmap map : Cartes.values())
		{
			map.refreshSpawns();
		}
		SocketManager.GAME_SEND_MESSAGE_TO_ALL("Recharge des Mobs finie. La prochaine recharge aura lieu dans 5heures.", Config.CONFIG_MOTD_COLOR);
	}

	public static ExpLevel getExpLevel(int lvl)
	{
		return ExpLevels.get(lvl);
	}
	public static IOTemplate getIOTemplate(int id)
	{
		return IOTemplate.get(id);
	}
	public static Job getMetier(int id)
	{
		return Job.get(id);
	}

	public static void addJob(Job metier)
	{
		Job.put(metier.getId(), metier);
	}

	public static void addCraft(int id, ArrayList<Couple<Integer, Integer>> m)
	{
		Crafts.put(id,m);
	}
	
	public static ArrayList<Couple<Integer,Integer>> getCraft(int i)
	{
		return Crafts.get(i);
	}

	public static int getObjectByIngredientForJob( ArrayList<Integer> list, Map<Integer, Integer> ingredients)
	{
		if(list == null)return -1;
		for(int tID : list)
		{
			ArrayList<Couple<Integer,Integer>> craft = World.getCraft(tID);
			if(craft == null)
			{
				GameServer.addToLog("/!\\Recette pour l'objet "+tID+" non existante !");
				continue;
			}
			if(craft.size() != ingredients.size())continue;
			boolean ok = true;
			for(Couple<Integer,Integer> c : craft)
			{
				//si ingredient non présent ou mauvaise quantité
				if(ingredients.get(c.first) != c.second)ok = false;
			}
			if(ok)return tID;
		}
		return -1;
	}
	public static Account getCompteByPseudo(String p)
	{
		for(Account C : Comptes.values())if(C.get_pseudo().equals(p))return C;
		return null;
	}

	public static void addItemSet(ItemSet itemSet)
	{
		ItemSets.put(itemSet.getId(), itemSet);
	}

	public static ItemSet getItemSet(int tID)
	{
		return ItemSets.get(tID);
	}

	public static int getItemSetNumber()
	{
		return ItemSets.size();
	}

	public static int getNextIdForMount()
	{
		int max = 1;
		for(int a : Dragodindes.keySet())if(a > max)max = a;
		return max+1;
	}

	public static Gmap getCarteByPosAndCont(int mapX, int mapY, int contID)
	{
		for(Gmap map : Cartes.values())
		{
			if( map.getX() == mapX
			&&	map.getY() == mapY
			&&	map.getSubArea().getArea().getSuperArea().getID() == contID)
				return map;
		}
		return null;
	}
	public synchronized static int getNextIDPrisme() {
		int max = 1;
		for(int a : Prismes.keySet())if(a > max)max = a;
		return max+1;
	}
  public synchronized static void addPrisme(Prism Prisme) {
		Prismes.put(Prisme.getID(), Prisme);
	}
	
	public static Prism getPrisme(int id) {
		return Prismes.get(id);
	}
	
	public static void removePrisme(int id) {
		Prismes.remove(id);
	}
	
	public static Collection<Prism> AllPrisme() {
		if (Prismes.size() > 0)
			return Prismes.values();
		return null;
	}
	public static String PrismesGeoposition(int alignement) {
		String str = "";
		boolean first = false;
		int subareas = 0;
		for (SubArea subarea : SubAreas.values()) {
			if (!subarea.getConquistable())
				continue;
			if (first)
				str += ";";
			str += subarea.getID() + "," + (subarea.getalignement() == 0 ? -1 : subarea.getalignement()) + ",0,";
			if (World.getPrisme(subarea.getPrismeID()) == null)
				str += 0 + ",1";
			else
				str += (subarea.getPrismeID() == 0 ? 0 : World.getPrisme(subarea.getPrismeID()).getCarte()) + ",1";
			first = true;
			subareas++;
		}
		if (alignement == 1)
			str += "|" + Area._bontas;
		else if (alignement == 2)
			str += "|" + Area._brakmars;
		str += "|" + Areas.size() + "|";
		first = false;
		for (Area area : Areas.values()) {
			if (area.getalignement() == 0)
				continue;
			if (first)
				str += ";";
			str += area.getID() + "," + area.getalignement() + ",1," + (area.getPrismeID() == 0 ? 0 : 1);
			first = true;
		}
		if (alignement == 1)
			str = Area._bontas + "|" + subareas + "|" + (subareas - (SubArea._bontas + SubArea._brakmars)) + "|" + str;
		else if (alignement == 2)
			str = Area._brakmars + "|" + subareas + "|" + (subareas - (SubArea._bontas + SubArea._brakmars)) + "|" + str;
		return str;
	}
	
	public static void showPrismes(Player perso) {
		for (SubArea subarea : SubAreas.values()) {
			if (subarea.getalignement() == 0)
				continue;
			SocketManager.GAME_SEND_am_ALIGN_PACKET_TO_SUBAREA(perso, subarea.getID() + "|" + subarea.getalignement() + "|1");
		}
	}
	public static void addGuild(Guild g,boolean save)
	{
		Guildes.put(g.get_id(), g);
		if(save)SQLManager.SAVE_NEWGUILD(g);
	}
	public static int getNextHighestGuildID()
	{
		if(Guildes.isEmpty())return 1;
		int n = 0;
		for(int x : Guildes.keySet())if(n<x)n = x;
		return n+1;
	}

	public static boolean guildNameIsUsed(String name)
	{
		for(Guild g : Guildes.values())if(g.get_name().equalsIgnoreCase(name))return true;
		return false;
	}
	public static boolean guildEmblemIsUsed(String emb)
	{
		for(Guild g : Guildes.values())
		{
			if(g.get_emblem().equals(emb))return true;
		}
		return false;
	}
	public static Guild getGuild(int i)
	{
		return Guildes.get(i);
	}
	public static long getGuildXpMax(int _lvl)
	{
		if(_lvl >= 200) 	_lvl = 199;
		if(_lvl <= 1)	 	_lvl = 1;
		return ExpLevels.get(_lvl+1).guilde;
	}
	public static void ReassignAccountToChar(Account C)
	{
		C.get_persos().clear();
		SQLManager.LOAD_PERSO_BY_ACCOUNT(C.get_GUID());
		Map<Integer,Player> persos = new TreeMap<Integer, Player>();
		synchronized(Persos)
		{
			persos.putAll(Persos);
		}
		for(Player P : persos.values())
		{
			if(P.getAccID() == C.get_GUID())
			{
				C.addPerso(P);
				P.setAccount(C);
			}
		}
	}
	public static int getZaapCellIdByMapId(short i)
	{
		for(Entry<Integer, Integer> zaap : Constant.ZAAPS.entrySet())
		{
			if(zaap.getKey() == i)return zaap.getValue();
		}
		return -1;
	}
	public static int getEncloCellIdByMapId(short i)
	{
		if(World.getCarte(i).getMountPark() != null)
		{
			if(World.getCarte(i).getMountPark().get_cellid() > 0)
			{
				return World.getCarte(i).getMountPark().get_cellid();
			}
		}
		
		return -1;
	}

	public static void delDragoByID(int getId)
	{
		Dragodindes.remove(getId);
	}

	public static void removeGuild(int id)
	{
		if(World.getGuild(id) == null) return;
		//Maison de guilde+SQL
		House.removeHouseGuild(id);
		//Enclo+SQL
		Gmap.MountPark.removeMountPark(id);
		//Percepteur+SQL
		Collector.removePercepteur(id);
		//Guilde
		Guildes.remove(id);
		SQLManager.DEL_ALL_GUILDMEMBER(id);//Supprime les membres
		SQLManager.DEL_GUILD(id);//Supprime la guilde
	}

	public static boolean ipIsUsed(String ip)
	{
		for(Account c : Comptes.values())if(c.get_curIP().compareTo(ip) == 0)return true;
		return false;
	}

	public static void unloadPerso(int g)
	{
		Player toRem = null;
		synchronized(Persos)
		{
		toRem = Persos.get(g);
		}
		if(toRem == null) return;
		if(!toRem.getItems().isEmpty())
		{
			for(Entry<Integer,Objects> curObj : toRem.getItems().entrySet())
			{
				Objets.remove(curObj.getKey());
			}
		}
		toRem = null;
		//Persos.remove(g);
	}
	
	public static boolean isArenaMap(int mapID)
	{
		for(int curID : Config.arenaMap)
		{
			if(curID == mapID)
				return true;
		}
		return false;
	}
	public static Objects newObjet(int Guid, int template,int qua, int pos, String strStats)
	{
		if(World.getObjTemplate(template) == null) 
		{ 
			Main.printDebug("ItemTemplate "+template+" inexistant, GUID dans la table `items`:"+Guid);
			Main.closeServers(); 
		} 
		
		if(World.getObjTemplate(template).getType() == 85)
			return new SoulStone(Guid, qua, template, pos, strStats);
		else
			return new Objects(Guid, template, qua, pos, strStats);
	}
	
	
	public static short get_state()
	{
		return _state;
	}
	
	public static void set_state(short state)
	{
		_state = state;
		Main.refreshTitle();
	}
	
	public static byte getGmAccess()
	{
		return _GmAccess;
	}
	
	public static void setGmAccess(byte GmAccess)
	{
		_GmAccess = GmAccess;
	}

	public static AuctionHouse getHdv(int mapID)
	{
		return Hdvs.get(mapID);
	}
	
	public synchronized static int getNextHdvID()//ATTENTION A NE PAS EXECUTER POUR RIEN CETTE METHODE CHANGE LE PROCHAIN ID DE L'HDV LORS DE SON EXECUTION
	{
		nextHdvID++;
		return nextHdvID;
	}
	public synchronized static void setNextHdvID(int nextID)
	{
		nextHdvID = nextID;
	}
	public synchronized static int getNextLigneID()
	{
		nextLigneID++;
		return nextLigneID;
	}
	public synchronized static void setNextLigneID(int ligneID)
	{
		nextLigneID = ligneID;
	}
	
	public static void addHdvItem(int compteID, int hdvID, HdvEntry toAdd)
	{
		if(_hdvsItems.get(compteID) == null)	//Si le compte n'est pas dans la memoire
			_hdvsItems.put(compteID,new HashMap<Integer,ArrayList<HdvEntry>>());	//Ajout du compte clé:compteID et un nouveau map<hdvID,items<>>
			
		if(_hdvsItems.get(compteID).get(hdvID) == null)
			_hdvsItems.get(compteID).put(hdvID,new ArrayList<HdvEntry>());
			
		_hdvsItems.get(compteID).get(hdvID).add(toAdd);
	}
	
	public static void removeHdvItem(int compteID,int hdvID,HdvEntry toDel)
	{
		_hdvsItems.get(compteID).get(hdvID).remove(toDel);
	}
	
	public static int getHdvNumber()
	{
		return Hdvs.size();
	}
	public static int getHdvObjetsNumber()
	{
		int size = 0;
		
		for(Map<Integer,ArrayList<HdvEntry>> curCompte : _hdvsItems.values())
		{
			for(ArrayList<HdvEntry> curHdv : curCompte.values())
			{
				size += curHdv.size();
			}
		}
		return size;
	}
	public static void addHdv(AuctionHouse toAdd)
	{
		Hdvs.put(toAdd.getHdvID(),toAdd);
	}
	public static Map<Integer, ArrayList<HdvEntry>> getMyItems(int compteID)
	{
		if(_hdvsItems.get(compteID) == null)//Si le compte n'est pas dans la memoire
			_hdvsItems.put(compteID,new HashMap<Integer,ArrayList<HdvEntry>>());//Ajout du compte clé:compteID et un nouveau map<hdvID,items
			
		return _hdvsItems.get(compteID);
	}
	public static Collection<ObjTemplate> getObjTemplates()
	{
		return ObjTemplates.values();
	}
	
	public static boolean mariageok(){ // Le mariage est-il ok ?
		boolean a = false;
		boolean b = false;
		try{
			if(Married.get(1) != null) a = true;
			if(Married.get(2) != null) b = true;
		}catch(Exception e){
			
		}
		if(a == true && b == true)return true;
		return false;
	}
	
	public static Player getMarried(int ordre)
	{
		return Married.get(ordre);
	}
	
	public static void AddMarried(int ordre,Player perso)
	{
		Player Perso = Married.get(ordre);
		if(Perso != null)
		{
			if(perso.get_GUID() == Perso.get_GUID()) // Si c'est le meme joueur...
				return;
			if(Perso.isOnline())// Si perso en ligne...
			{
				Married.remove(ordre);
				Married.put(ordre, perso);
				return;
			}
			
			return;
		}else
		{
			Married.put(ordre, perso);
			return;
		}
	}
	
	public static void PriestRequest(Player perso, Gmap carte, int IdPretre)
	{
		Player Homme = Married.get(0);
		Player Femme = Married.get(1);
		if(Homme.getWife() != 0){
			SocketManager.GAME_SEND_MESSAGE_TO_MAP(carte, Homme.get_name()+" est deja marier!", Config.CONFIG_MOTD_COLOR);
			return;
		}
		if(Femme.getWife() != 0){
			SocketManager.GAME_SEND_MESSAGE_TO_MAP(carte, Femme.get_name()+" est deja marier!", Config.CONFIG_MOTD_COLOR);
			return;
		}
		SocketManager.GAME_SEND_cMK_PACKET_TO_MAP(perso.get_curCarte(), "", -1, "Prêtre", perso.get_name()+" acceptez-vous d'épouser "+getMarried((perso.get_sexe()==1?0:1)).get_name()+" ?");
		SocketManager.GAME_SEND_WEDDING(carte, 617, (Homme==perso?Homme.get_GUID():Femme.get_GUID()), (Homme==perso?Femme.get_GUID():Homme.get_GUID()), IdPretre);
	}
	
	public static void Wedding(Player Homme, Player Femme, int isOK)
	{
		if(isOK > 0)
		{
			SocketManager.GAME_SEND_cMK_PACKET_TO_MAP(Homme.get_curCarte(), "", -1, "Prêtre", "Je déclare "+Homme.get_name()+" et "+Femme.get_name()+" unis par les liens sacrés du mariage.");
			Homme.MarryTo(Femme);
			Femme.MarryTo(Homme);
		}else
		{
			SocketManager.GAME_SEND_Im_PACKET_TO_MAP(Homme.get_curCarte(), "048;"+Homme.get_name()+"~"+Femme.get_name());
		}
		Married.get(0).setisOK(0);
		Married.get(1).setisOK(0);
		Married.clear();
	}
	
	public static Hustle getAnimation(int AnimationId)
	{
		return Animations.get(AnimationId);
	}
	
	public static void addAnimation(Hustle animation)
	{
		Animations.put(animation.getId(), animation);
	}
	
	public static void addHouse(House house)
	{
		Houses.put(house.get_id(), house);
	}
	
	public static Map<Integer, House> getHouses()
	{
		return Houses;
	}
	
	public static House getHouse(int id)
	{
		return Houses.get(id);
	}
	
	public static void addPerco(Collector perco)
	{
		Percepteurs.put(perco.getGuid(), perco);
	}
	
	public static Collector getPerco(int percoID)
	{
		return Percepteurs.get(percoID);
	}
	
	public static Map<Integer, Collector> getPercos()
	{
		return Percepteurs;
	}
	
	public static void addTrunk(Trunk trunk)
	{
		Trunks.put(trunk.get_id(), trunk);
	}
	
	public static Trunk getTrunk(int id)
	{
		return Trunks.get(id);
	}
	
	public static Map<Integer, Trunk> getTrunks()
	{
		return Trunks;
	}
	
	public static void addMountPark(Gmap.MountPark mp)
	{
		MountPark.put(mp.get_map().get_id(), mp);
	}
	
	public static Map<Short, Gmap.MountPark> getMountPark()
	{
		return MountPark;
	}
	
	public static String parseMPtoGuild(int GuildID)
	{
		Guild G = World.getGuild(GuildID);
		byte enclosMax = (byte)Math.floor(G.get_lvl()/10);
		StringBuilder packet = new StringBuilder();
		packet.append(enclosMax);
		
		for(Entry<Short, Gmap.MountPark> mp : MountPark.entrySet())
		{
			if(mp.getValue().get_guild() != null && mp.getValue().get_guild().get_id() == GuildID)
			{
				packet.append("|").append(mp.getValue().get_map().get_id()).append(";").append(mp.getValue().get_size()).append(";").append(mp.getValue().getObjectNumb());// Nombre d'objets pour le dernier
			}else
			{
				continue;
			}
		}
		return packet.toString();
	}
	
	public static int totalMPGuild(int GuildID)
	{
		int i = 0;
		for(Entry<Short, Gmap.MountPark> mp : MountPark.entrySet())
		{
			if(mp.getValue().get_guild().get_id() == GuildID)
			{
				i++;
			}else
			{
				continue;
			}
		}
		return i;
	}
	
	public static void addSeller(Player p)
	{
		if(Seller.get(p.get_curCarte().get_id()) == null)
		{
			ArrayList<Integer> PersoID = new ArrayList<Integer>();
			PersoID.add(p.get_GUID());
			Seller.put(p.get_curCarte().get_id(), PersoID);
		}else
		{
			ArrayList<Integer> PersoID = new ArrayList<Integer>();
			PersoID.addAll(Seller.get(p.get_curCarte().get_id()));
			PersoID.add(p.get_GUID());
			Seller.remove(p.get_curCarte().get_id());
			Seller.put(p.get_curCarte().get_id(), PersoID);
		}
	}
	
	public static Collection<Integer> getSeller(short mapID)
	{
		return Seller.get(mapID);
	}
	
	public static void removeSeller(int pID, short mapID)
	{
		Seller.get(mapID).remove(pID);
	}
	public static boolean isRestrictedMap(short mapid)
	{
		if(restrictedMaps == null)
		{
			restrictedMaps = new ArrayList<Short>();
			for(String map : Config.RESTRICTED_MAPS.split(","))
			{
				if(map.isEmpty()) continue;
				restrictedMaps.add(Short.parseShort(map));
			}
		}
		return restrictedMaps.contains(mapid);
	}
	public static void verifyClone(Player p)
	{
		if(p.get_curCell() != null && p.get_fight() == null)
		{
			if(p.get_curCell().getPersos().containsKey(p.get_GUID()))
			{
				p.set_Online(false);
				Main.addToDebug(p.get_name()+" avait un clone.");
				p.get_curCell().removePlayer(p.get_GUID());
				SQLManager.SAVE_PERSONNAGE(p, true);
			}
		}
		if(p.isOnline())
		{
			p.set_Online(false);
			SQLManager.SAVE_PERSONNAGE(p, true);
		}
	}
	public static void Banip(Account c, int nb_heures)
	{
		//Action de bannir une ip
		if(nb_heures < 0) return;
		if(nb_heures == 0) nb_heures = -1;
		else nb_heures = nb_heures*3600;
		String ip = c.get_curIP();
		if(ip.equals("")) ip = c.get_lastIP();
		if(ip.equals("")) return;
		SQLManager.LOAD_ACCOUNT_BY_IP(ip);
		BanIp ban;
		if(nb_heures == -1) ban = new BanIp(ip, nb_heures);
		else ban = new BanIp(ip, (long) (System.currentTimeMillis()/1000 + nb_heures));
		Banips.add(ban);
		SQLManager.ADD_BANIP(ip, ban.getTime());
		for(Account compte : Comptes.values())
		{
			if((compte.get_lastIP().equals(ip) || compte.get_curIP().equals(ip)) && compte.get_gmLvl() < 4)
			{
				compte.ban(ban.getTime(), true);
				if(compte.getGameThread() != null) compte.getGameThread().kick();
			}
		}
	}
	public static void unBanip(Account c)
	{
		String ip = c.get_lastIP();
		if(ip.equals("")) return;
		c.unBan();
		SQLManager.LOAD_ACCOUNT_BY_IP(ip);
		removeBanip(ip);
		SQLManager.REMOVE_BANIP(ip);
		for(Account compte : Comptes.values())
		{
			if(compte.get_lastIP().equals(ip) || compte.get_curIP().equals(ip))
			{
				compte.unBan();
			}
		}
	}
	public static void addBanip(String ip, long time)
	{
		if(time < System.currentTimeMillis()/1000 && time != -1)
		{
			SQLManager.REMOVE_BANIP(ip);
			return;
		}
		Banips.add(new BanIp(ip, time));
	}
	public static void removeBanip(String ip)
	{
		ArrayList<BanIp> bans = new ArrayList<BanIp>();
		for(BanIp ban : Banips)
		{
			if(!ban.isBanned())
			{
				SQLManager.REMOVE_BANIP(ban.getIp());
				continue;
			}
			if(ban.getIp().equalsIgnoreCase(ip)) continue;
			bans.add(ban);
		}
		Banips.clear();
		Banips.addAll(bans);
	}
	public static boolean isIpBanned(String ip, Account c)
	{
		boolean isIpBanned = false;
		ArrayList<BanIp> bans = new ArrayList<BanIp>();
		for(BanIp ban : Banips)
		{
			if(!ban.isBanned())
			{
				SQLManager.REMOVE_BANIP(ban.getIp());
				continue;
			}
			if(ban.getIp().equalsIgnoreCase(ip))
			{
				if(!c.isBanned()) c.ban(ban.getTime(), true);
				isIpBanned = true;
			}
			bans.add(ban);
		}
		Banips.clear();
		Banips.addAll(bans);
		return isIpBanned;
	}
	public static class BanIp
	{
		private String _ip;
		private long _time;
		public BanIp(String ip, long time)
		{
			_ip = ip;
			_time = time;
		}
		public String getIp()
		{
			return _ip;
		}
		public long getTime()
		{
			return _time;
		}
		public boolean isBanned()
		{
			if(_time == -1) return true;
			if(_time < System.currentTimeMillis()/1000) return false;
			return true;
		}
	}
	public static double getBalanceArea(Area area, int alignement) {
		int cant = 0;
		for (SubArea subarea : SubAreas.values()) {
			if (subarea.getArea() == area && subarea.getalignement() == alignement)
				cant++;
		}
		if (cant == 0)
			return 0;
		return Math.rint( (1000 * cant / (area.getSubAreas().size())) / 10);
	}
	
	public static double getRate(int alignement) {
		int cant = 0;
		for (SubArea subarea : SubAreas.values()) {
			if (subarea.getalignement() == alignement)
				cant++;
		}
		if (cant == 0)
			return 0;
		return Math.rint( (10 * cant / 4) / 10);
	}
}
