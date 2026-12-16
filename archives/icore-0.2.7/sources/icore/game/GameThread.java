package org.icore.game;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.Map;
import java.util.TreeMap;

import org.icore.client.Account;
import org.icore.client.Player;
import org.icore.client.check.IpCheck;
import org.icore.command.GmCommand;
import org.icore.common.CryptManager;
import org.icore.common.SocketManager;
import org.icore.fight.arena.Arena;
import org.icore.fight.arena.Kolizeum;
import org.icore.fight.arena.Team;
import org.icore.game.tool.ParseTool;
import org.icore.kernel.Config;
import org.icore.kernel.Main;


public class GameThread implements Runnable { 
	
	private BufferedReader _in;
	private Thread _t;
	private GameSendThread _out;
	private Socket _s;
	private Account _compte;
	private Player _perso;
	private Map<Integer,GameAction> _actions = new TreeMap<Integer,GameAction>();
	private long _timeLastTradeMsg = 0, _timeLastRecrutmentMsg = 0, _timeLastsave = 0, _timeLastAlignMsg = 0;
	private long _timeLastIncarnamMsg = 0;
	private GmCommand command;
	
	public static class GameAction {
		public int _id;
		public int _actionID;
		public String _packet;
		public String _args;
		
		public GameAction(int aId, int aActionId,String aPacket) {
			_id = aId;
			_actionID = aActionId;
			_packet = aPacket;
		}
	}
	
	public Player getPerso()
	{
		return _perso;
	}
	public void setPerso(Player perso) {
		this._perso = perso;
	}
	public Map<Integer, GameAction> get_actions() {
		return _actions;
	}
	public Socket get_s() {
		return _s;
	}
	
	public void closeSocket()
	{
		try {
			this._s.close();
		} catch (IOException e) {}
	}
	
	public GameThread(Socket sock) {
		try {
			_s = sock;
			_in = new BufferedReader(new InputStreamReader(_s.getInputStream()));
			
			try {
				_out = new GameSendThread(this, _s, new PrintWriter(_s.getOutputStream()));
			} catch(Exception e) {
				e.printStackTrace();
			}
			_t = new Thread(Config.THREAD_GAME, this);
			_t.setDaemon(true);
			try {
				_t.start();
			} catch(OutOfMemoryError e) {
				Main.addToDebug("OutOfMemory dans le Game");
				e.printStackTrace();
				Main.listThreads(true);
				try {
					_t.start();
				} catch(OutOfMemoryError e1){}
			}
		}
		
		catch(IOException e) {
			try {
				GameServer.addToLog(e.getMessage());
				if(!_s.isClosed())_s.close();
			} catch (IOException e1) {e1.printStackTrace();}
		}
	}
	
	public void run() {
		try {
			String packet = "";
			char charCur[] = new char[1];
			SocketManager.GAME_SEND_HELLOGAME_PACKET(_out);
			int result;
			
			synchronized(_in) {
				result = _in.read(charCur, 0, 1);
			}
			
	    	while(result!=-1 && Config.isRunning) {
	    		if(Thread.interrupted()){
	    			try { throw new InterruptedException();
	    			} catch(InterruptedException ie) { 
	    				Main.addToDebug("GameThread interrompu ");
	    			}
	    		}
	    		
	    		if (charCur[0] != '\u0000' && charCur[0] != '\n' && charCur[0] != '\r')
	    			packet += charCur[0];
	    		else if(!packet.isEmpty()) {
	    			packet = CryptManager.toUnicode(packet);
	    			GameServer.addToSockLog("Game: Recv << "+packet);
	    			//Protection anti flood packet
	    			if(!IpCheck.onGamePacket(_s.getInetAddress().getHostAddress(), packet))
	    				_s.close();
	    			ParsePacket.parsePacket(packet, this);
	    			ParseTool.parsePacket(packet, _perso);
	    			//Main.printDebug(packet);
	    			packet = "";
	    		}
	    		
				synchronized(_in) {
					result = _in.read(charCur, 0, 1);
				}
	    	}
		} catch(IOException e) {
			try {
				GameServer.addToLog(e.getMessage());
				_in.close();
	    		_out.close();
	    		_out=null;
	    		_in=null;
	    		
	    		if(_compte != null) {
	    			_compte.setCurPerso(null);
	    			_compte.setGameThread(null);
	    			_compte.setRealmThread(null);
	    		}
	    		if(!_s.isClosed())_s.close();
			} catch(IOException e1) { e1.printStackTrace(); };
		} catch(Exception e) {
			e.printStackTrace();
			GameServer.addToLog(e.getMessage());
		} finally {
			try {
				if(_out != null) _out.close();
				if(_s != null && !_s.isClosed()) _s.close();
				_in = null;
				_out = null;
			} catch(Exception e) {
				e.printStackTrace();
			}
			kick();
		}
	}

	public GameSendThread get_out() {
		return _out;
	}
	
	public void kick()
	{
		try
		{
			try{
				if (_perso != null){
					if (_perso.getArena() != -1){
						 Arena.delTeam(Team.getTeamByID(_perso.getTeamID()));
					 }
					if (_perso.getKolizeum() != -1){
						Kolizeum.delPlayer(_perso);
					}
				}
			} catch (Exception e) {Main.printDebug("Une erreur vient de se produire lors de la déconnexion du compteID:"+_compte.get_GUID());}
			
		
				Config.gameServer.delClient(this);
			synchronized(_compte)
			{
	    		if(_compte != null)
	    		{
	    			_compte.deconnexion(_compte);
	    		}
			}
    		if(_s != null) {
    			if(!_s.isClosed()) _s.close();
    		}
    		if(_in != null) _in.close();
    		if(_out != null) _out.close();
		}catch(IOException e1){e1.printStackTrace();};
	}

	
	public Thread getThread()
	{
		return _t;
	}

	public void removeAction(GameAction GA)
	{
		//* DEBUG
		Main.printDebug("Supression de la GameAction id = "+GA._id);
		//*/
		_actions.remove(GA._id);
	}
	
	public void addAction(GameAction GA)
	{
		_actions.put(GA._id, GA);
		//* DEBUG
		Main.printDebug("Ajout de la GameAction id = "+GA._id);
		Main.printDebug("Packet: "+GA._packet);
		//*/
	}

	public long get_timeLastRecrutmentMsg() {
		return _timeLastRecrutmentMsg;
	}

	public void set_timeLastRecrutmentMsg(long _timeLastRecrutmentMsg) {
		this._timeLastRecrutmentMsg = _timeLastRecrutmentMsg;
	}

	public long get_timeLastsave() {
		return _timeLastsave;
	}

	public void set_timeLastsave(long _timeLastsave) {
		this._timeLastsave = _timeLastsave;
	}

	public long get_timeLastAlignMsg() {
		return _timeLastAlignMsg;
	}

	public void set_timeLastAlignMsg(long _timeLastAlignMsg) {
		this._timeLastAlignMsg = _timeLastAlignMsg;
	}

	public long get_timeLastIncarnamMsg() {
		return _timeLastIncarnamMsg;
	}

	public void set_timeLastIncarnamMsg(long _timeLastIncarnamMsg) {
		this._timeLastIncarnamMsg = _timeLastIncarnamMsg;
	}

	public long get_timeLastTradeMsg() {
		return _timeLastTradeMsg;
	}

	public void set_timeLastTradeMsg(long _timeLastTradeMsg) {
		this._timeLastTradeMsg = _timeLastTradeMsg;
	}

	public GmCommand getCommand() {
		return command;
	}

	public void setCommand(GmCommand command) {
		this.command = command;
	}	
	public Account get_compte() {
		return _compte;
	}
	public void set_compte(Account compte) {
		this._compte = compte;
	}
}
	