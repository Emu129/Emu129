package org.icore.game.exchange;

import org.icore.client.Player;
import org.icore.common.Constant;
import org.icore.common.SQLManager;
import org.icore.common.SocketManager;
import org.icore.common.World;
import org.icore.object.Mount;
import org.icore.object.Objects;
import org.icore.object.Gmap.MountPark;
import org.icore.object.Objects.ObjTemplate;

public class ExchangeMount {

	public static void Exchange_mountPark(String packet, Player _perso)
	{
		//Si dans un enclos
		if(_perso.getInMountPark() != null)
		{
			MountPark MP = _perso.getInMountPark();
			if(_perso.get_isTradingWith() > 0 || _perso.get_fight() != null)return;
			char c = packet.charAt(2);
			packet = packet.substring(3);
			int guid = -1;
			try
			{
				guid = Integer.parseInt(packet);
			}catch(Exception e){};
			switch(c)
			{
				case 'C'://Parcho => Etable (Stocker)
					if(guid == -1 || !_perso.hasItemGuid(guid))return;
					if(MP.get_size() <= MP.MountParkDATASize())
					{
						SocketManager.GAME_SEND_Im_PACKET(_perso, "1145");
						return;
					}
					Objects obj = World.getObjet(guid);
					//on prend la DD demandée
					int DDid = obj.getStats().getEffect(995);
					Mount DD = World.getDragoByID(DDid);
					//FIXME mettre return au if pour ne pas créer des nouvelles dindes
					if(DD == null)
					{
						int color = Constant.getMountColorByParchoTemplate(obj.getTemplate().getID());
						if(color <1)return;
						DD = new Mount(color);
					}
					//On enleve l'objet du Monde et du Perso
					_perso.removeItem(guid);
					World.removeItem(guid);
					//on ajoute la dinde a l'étable
					MP.addData(DD.get_id(), _perso.get_GUID());
					SQLManager.UPDATE_MOUNTPARK(MP);
					//On envoie les packet
					SocketManager.GAME_SEND_REMOVE_ITEM_PACKET(_perso,obj.getGuid());
					SocketManager.GAME_SEND_Ee_PACKET(_perso, '+', DD.parse());
				break;
				case 'c'://Etable => Parcho(Echanger)
					Mount DD1 = World.getDragoByID(guid);
					//S'il n'a pas la dinde
					if(DD1 == null || !MP.getData().containsKey(DD1.get_id()))return;
					if(MP.getData().get(DD1.get_id()) != _perso.get_GUID() && 
						World.getPersonnage(MP.getData().get(DD1.get_id())).get_guild() != _perso.get_guild())
					{
						//Pas la même guilde, pas le même perso
						return;
					}
					if(MP.getData().get(DD1.get_id()) != _perso.get_GUID() && 
							World.getPersonnage(MP.getData().get(DD1.get_id())).get_guild() == _perso.get_guild() &&
							!_perso.getGuildMember().canDo(Constant.G_OTHDINDE))
					{
						//Même guilde, pas le droit
						SocketManager.GAME_SEND_Im_PACKET(_perso, "1101");
						return;
					}
					//on retire la dinde de l'étable
					MP.removeData(DD1.get_id());
					SQLManager.UPDATE_MOUNTPARK(MP);
					//On créer le parcho
					ObjTemplate T = Constant.getParchoTemplateByMountColor(DD1.get_color());
					Objects obj1 = T.createNewItem(1, false, -1);
					//On efface les stats
					obj1.clearStats();
					//on ajoute la possibilité de voir la dinde
					obj1.getStats().addOneStat(995, DD1.get_id());
					obj1.addTxtStat(996, _perso.get_name());
					obj1.addTxtStat(997, DD1.get_nom());
					
					//On ajoute l'objet au joueur
					World.addObjet(obj1, true);
					_perso.addObjet(obj1, false);//Ne seras jamais identique de toute
					
					//Packets
					SocketManager.GAME_SEND_Ow_PACKET(_perso);
					SocketManager.GAME_SEND_Ee_PACKET(_perso,'-',DD1.get_id()+"");
				break;
				case 'g'://Equiper
					Mount DD3 = World.getDragoByID(guid);
					//S'il n'a pas la dinde
					if(DD3 == null || !MP.getData().containsKey(DD3.get_id()) || _perso.getMount() != null)return;
					
					if(World.getPersonnage(MP.getData().get(DD3.get_id())) == null) return;
					if(MP.getData().get(DD3.get_id()) != _perso.get_GUID() && 
							World.getPersonnage(MP.getData().get(DD3.get_id())).get_guild() != _perso.get_guild())
					{
						//Pas la même guilde, pas le même perso
						return;
					}
					if(MP.getData().get(DD3.get_id()) != _perso.get_GUID() && 
							World.getPersonnage(MP.getData().get(DD3.get_id())).get_guild() == _perso.get_guild() &&
							!_perso.getGuildMember().canDo(Constant.G_OTHDINDE))
					{
						//Même guilde, pas le droit
						SocketManager.GAME_SEND_Im_PACKET(_perso, "1101");
						return;
					}
					
					MP.removeData(DD3.get_id());
					SQLManager.UPDATE_MOUNTPARK(MP);
					_perso.setMount(DD3);
					
					//Packets
					SocketManager.GAME_SEND_Re_PACKET(_perso, "+", DD3);
					SocketManager.GAME_SEND_Ee_PACKET(_perso,'-',DD3.get_id()+"");
					SocketManager.GAME_SEND_Rx_PACKET(_perso);
				break;
				case 'p'://Equipé => Stocker
					//Si c'est la dinde équipé
					if(_perso.getMount()!=null?_perso.getMount().get_id() == guid:false)
					{
						//Si le perso est sur la monture on le fait descendre
						if(_perso.isOnMount())_perso.toogleOnMount();
						//Si ca n'a pas réussie, on s'arrete là (Items dans le sac ?)
						if(_perso.isOnMount())return;
						
						Mount DD2 = _perso.getMount();
						MP.addData(DD2.get_id(), _perso.get_GUID());
						SQLManager.UPDATE_MOUNTPARK(MP);
						_perso.setMount(null);
						
						//Packets
						SocketManager.GAME_SEND_Ee_PACKET(_perso,'+',DD2.parse());
						SocketManager.GAME_SEND_Re_PACKET(_perso, "-", null);
						SocketManager.GAME_SEND_Rx_PACKET(_perso);
					}else//Sinon...
					{
						
					}
				break;
			}
		}
	}
	
}
