package org.icore.game.parse;

import java.util.Map;

import org.icore.client.Account;
import org.icore.client.Player;
import org.icore.common.SQLManager;
import org.icore.common.SocketManager;
import org.icore.common.World;
import org.icore.game.GameThread;
import org.icore.kernel.Config;
import org.icore.object.Objects;

public class ParseAccount {

	public static void parseAccountPacket(String packet, GameThread gt)
	{
		
		switch(packet.charAt(1))
		{
			case 'A':
				String[] infos = packet.substring(2).split("\\|");
				if(SQLManager.persoExist(infos[0]))
				{
					SocketManager.GAME_SEND_NAME_ALREADY_EXIST(gt.get_out());
					return;
				}
				//Validation du nom du personnage
				boolean isValid = true;
				String name = infos[0].toLowerCase();
				//Vérifie d'abord si il contient des termes définit
				if(name.length() > 20
						|| name.contains("mj")
						|| name.contains("modo")
						|| name.contains("admin"))
				{
					isValid = false;
				}
				
				//Si le nom passe le test, on vérifie que les caractère entré sont correct.
				if(isValid)
				{
					int tiretCount = 0;
					char exLetterA = ' ';
					char exLetterB = ' ';
					for(char curLetter : name.toCharArray())
					{
						if(!((curLetter >= 'a' && curLetter <= 'z') || curLetter == '-'))
						{
							isValid = false;
							break;
						}
						if(curLetter == exLetterA && curLetter == exLetterB)
						{
							isValid = false;
							break;
						}
						if(curLetter >= 'a' && curLetter <= 'z')
						{
							exLetterA = exLetterB;
							exLetterB = curLetter;
						}
						if(curLetter == '-')
						{
							if(tiretCount >= 1)
							{
								isValid = false;
								break;
							}
							else
							{
								tiretCount++;
							}
						}
					}
				}
				//Si le nom est invalide
				if(!isValid)
				{
					SocketManager.GAME_SEND_NAME_ALREADY_EXIST(gt.get_out());
					return;
				}
				if(gt.get_compte().GET_PERSO_NUMBER() >= Config.CONFIG_MAX_PERSOS)
				{
					SocketManager.GAME_SEND_CREATE_PERSO_FULL(gt.get_out());
					return;
				}
				if(gt.get_compte().createPerso(infos[0], Integer.parseInt(infos[2]), Integer.parseInt(infos[1]), Integer.parseInt(infos[3]),Integer.parseInt(infos[4]), Integer.parseInt(infos[5])))
				{
					SocketManager.GAME_SEND_CREATE_OK(gt.get_out());
					SocketManager.GAME_SEND_PERSO_LIST(gt.get_out(), gt.get_compte().get_persos());
				}else
				{
					SocketManager.GAME_SEND_CREATE_FAILED(gt.get_out());
				}
				
				
			break;
			
			case 'B':
                //Characteristics 2.0 améliorés by Return
                if (Config.ALLOW_DISANKALIKE_STATS)
                {
                        int stat = -1;
                 try
                 {
                         stat = Integer.parseInt(packet.substring(2).split("/u000A")[0]); gt.getPerso().set_savestat(stat);
                         SocketManager.GAME_SEND_KODE(gt.getPerso(), "CK0|5");
                 }
                 catch(Exception  e)
                 {
                        
                         return;
                 }
                }
                else
                {
                        int stat = -1;
                        try
                        {
                                stat = Integer.parseInt(packet.substring(2).split("/u000A")[0]);
                                gt.getPerso().boostStat(stat);
                        }catch(NumberFormatException e){return;};
                break;
                }
         break;
			case 'g'://Cadeaux à la connexion
				int presents = gt.get_compte().getCadeau();
				if (presents != 0) {
					String idPresent = Integer.toString(presents, 16);
					String effect = World.getObjTemplate(presents).getStrTemplate();
					SocketManager.GAME_SEND_Ag_PACKET(gt.get_out(), presents, "1~" + idPresent + "~1~~" + effect);
				}
				break;
			case 'G':
				sendAccountPresent(packet.substring(2), gt.getPerso());
				break;
			case 'D':
				String[] split = packet.substring(2).split("\\|");
				int GUID = Integer.parseInt(split[0]);
				String reponse = split.length>1?split[1]:"";
				
				if(gt.get_compte().get_persos().containsKey(GUID))
				{
					if(gt.get_compte().get_persos().get(GUID).get_lvl() <20 ||(gt.get_compte().get_persos().get(GUID).get_lvl() >=20 && reponse.equals(gt.get_compte().get_reponse())))
					{
						gt.get_compte().deletePerso(GUID);
						SocketManager.GAME_SEND_PERSO_LIST(gt.get_out(), gt.get_compte().get_persos());
					}
					else
						SocketManager.GAME_SEND_DELETE_PERSO_FAILED(gt.get_out());
				}else
					SocketManager.GAME_SEND_DELETE_PERSO_FAILED(gt.get_out());
			break;
			
			case 'f':
				int queueID = 1;
				int position = 1;
				SocketManager.MULTI_SEND_Af_PACKET(gt.get_out(),position,1,1,""+1,queueID);
			break;
			
			case 'i':
				gt.get_compte().setClientKey(packet.substring(2));
			break;
			
			case 'L':
				Map<Integer, Player> persos = gt.get_compte().get_persos();
				for(Player p : persos.values())
				{
					if(p.get_fight() != null && p.get_fight().getFighterByPerso(p) != null)
					{
						gt.get_compte().setGameThread(p.get_compte().getGameThread());
						gt.setPerso(p);
						if(gt.getPerso() != null)
						{
							gt.getPerso().OnJoinGame();
							return;
						}
					}
				}
				
				SocketManager.GAME_SEND_PERSO_LIST(gt.get_out(), persos);
				if (World.getCompte(-1) == null) {
					Account C = new Account(
							-1,
							"SR",
							"RS",
							"",
							"",
							"",
							1000,
							1,
							false,
							-1,
							"",
							"",
							"",
							0,
							"",
							"",
							0,
							0,
							"",
							""
							);
					World.addAccount(C);
					World.addAccountbyName(C);
				}
				//SocketManager.GAME_SEND_HIDE_GENERATE_NAME(gt.get_out());
			break;
			
			case 'S':
				int charID = Integer.parseInt(packet.substring(2));
				if(gt.get_compte().get_persos().get(charID) != null)
				{
					gt.get_compte().setGameThread(gt);
					gt.setPerso(gt.get_compte().get_persos().get(charID));
					if(gt.getPerso() != null)
					{
						gt.getPerso().OnJoinGame();
						return;
					}
				}
				SocketManager.GAME_SEND_PERSO_SELECTION_FAILED(gt.get_out());
			break;
				
			case 'T':
				int guid = Integer.parseInt(packet.substring(2));
				gt.set_compte(Config.gameServer.getWaitingCompte(guid));
				if(gt.get_compte() != null)
				{
					String ip = gt.get_s().getInetAddress().getHostAddress();

					gt.get_compte().setGameThread(gt);
					gt.get_compte().setCurIP(ip);
					Config.gameServer.delWaitingCompte(gt.get_compte());
					SocketManager.GAME_SEND_ATTRIBUTE_SUCCESS(gt.get_out());
				}else
				{
					SocketManager.GAME_SEND_ATTRIBUTE_FAILED(gt.get_out());
				}
			break;
			
			case 'V':
				SocketManager.GAME_SEND_AV0(gt.get_out());
			break;
			
			case 'P':
				SocketManager.REALM_SEND_REQUIRED_APK(gt.get_out());
				break;
		}
	}
	
	public static void sendAccountPresent(String packet, Player _perso) {
		String[] infos = packet.split("\\|");
		int objectID = Integer.parseInt(infos[0]);
		int guidPlayer = Integer.parseInt(infos[1]);
		Player player = null;
		Objects object = null;
		
		try {
			player = World.getPersonnage(guidPlayer);
			object = World.getObjTemplate(objectID).createNewItem(1, true, -1);
		} catch (Exception e) {}
		if (player == null || object == null) {
			return;
		}
		player.addObjet(object, false);
		World.addObjet(object, true);
		_perso.get_compte().setCadeau();
		SQLManager.UPDATE_PRESENTS(_perso.get_compte());
		SocketManager.GAME_SEND_AGK_PACKET(_perso.get_compte().getGameThread().get_out());
	}

	
}
