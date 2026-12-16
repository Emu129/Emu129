package org.icore.game.parse;

import org.icore.client.Player;
import org.icore.common.CryptManager;
import org.icore.common.SocketManager;
import org.icore.game.GameServer;
import org.icore.kernel.Config;
import org.icore.object.spell.Spell.SortStats;

public class ParseSpell {

	public static void parseSpellPacket(String packet, Player _perso)
	{
		switch(packet.charAt(1))
		{
			case 'B': //Booster une sort
				boostSort(packet, _perso);
			break;
			case 'F'://Oublie de sort
				forgetSpell(packet, _perso);
			break;
			case'M': //Ajouter au livre des sorts
				addToSpellBook(packet, _perso);
			break;
		}
	}

	public static void addToSpellBook(String packet, Player _perso)
	{
		try
		{
			int SpellID = Integer.parseInt(packet.substring(2).split("\\|")[0]);
			int Position = Integer.parseInt(packet.substring(2).split("\\|")[1]);
			SortStats Spell = _perso.getSortStatBySortIfHas(SpellID);
			
			if(Spell != null)
			{
				_perso.set_SpellPlace(SpellID, CryptManager.getHashedValueByInt(Position));
			}
				
			SocketManager.GAME_SEND_BN(_perso.get_compte().getGameThread().get_out());
		}catch(Exception e){};
	}

	public static void boostSort(String packet, Player _perso)
	{
		try
		{
			int id = Integer.parseInt(packet.substring(2));
			GameServer.addToLog("Info: "+_perso.get_name()+": Tente BOOST sort id="+id);
			if(_perso.boostSpell(id))
			{
				GameServer.addToLog("Info: "+_perso.get_name()+": OK pour BOOST sort id="+id);
				SocketManager.GAME_SEND_SPELL_UPGRADE_SUCCED(_perso.get_compte().getGameThread().get_out(), id, _perso.getSortStatBySortIfHas(id).getLevel());
				SocketManager.GAME_SEND_STATS_PACKET(_perso);
			}else
			{
				GameServer.addToLog("Info: "+_perso.get_name()+": Echec BOOST sort id="+id);
				SocketManager.GAME_SEND_SPELL_UPGRADE_FAILED(_perso.get_compte().getGameThread().get_out());
				return;
			}
		}catch(NumberFormatException e){SocketManager.GAME_SEND_SPELL_UPGRADE_FAILED(_perso.get_compte().getGameThread().get_out());return;};
	}

	public static void forgetSpell(String packet, Player _perso)
	{
		if(!_perso.isForgetingSpell())return;
		
		int id = Integer.parseInt(packet.substring(2));
		
		if(Config.CONFIG_DEBUG) GameServer.addToLog("Info: "+_perso.get_name()+": Tente Oublie sort id="+id);
		
		if(_perso.forgetSpell(id))
		{
			if(Config.CONFIG_DEBUG) GameServer.addToLog("Info: "+_perso.get_name()+": OK pour Oublie sort id="+id);
			SocketManager.GAME_SEND_SPELL_UPGRADE_SUCCED(_perso.get_compte().getGameThread().get_out(), id, _perso.getSortStatBySortIfHas(id).getLevel());
			SocketManager.GAME_SEND_STATS_PACKET(_perso);
			_perso.setisForgetingSpell(false);
		}
	}
	
}
