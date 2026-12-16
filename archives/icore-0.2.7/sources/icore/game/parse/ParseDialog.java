package org.icore.game.parse;

import org.icore.client.Player;
import org.icore.common.SocketManager;
import org.icore.common.World;
import org.icore.object.NpcTemplates.NPC;
import org.icore.object.NpcTemplates.NPC_question;
import org.icore.object.NpcTemplates.NPC_reponse;

public class ParseDialog {

	public static void parseDialogPacket(String packet, Player _perso)
	{
		switch(packet.charAt(1))
		{
			case 'C'://Demande de l'initQuestion
				Dialog_start(packet, _perso);
			break;
			
			case 'R'://Réponse du joueur
				Dialog_response(packet, _perso);
			break;
			
			case 'V'://Fin du dialog
				Dialog_end(_perso);
			break;
		}
	}

	public static void Dialog_response(String packet, Player _perso)
	{
		String[] infos = packet.substring(2).split("\\|");
		try
		{
			int qID = Integer.parseInt(infos[0]);
			int rID = Integer.parseInt(infos[1]);
			NPC_question quest = World.getNPCQuestion(qID);
			NPC_reponse rep = World.getNPCreponse(rID);
			if(quest == null || rep == null || !rep.isAnotherDialog())
			{
				SocketManager.GAME_SEND_END_DIALOG_PACKET(_perso.get_compte().getGameThread().get_out());
				_perso.set_isTalkingWith(0);
			}
			rep.apply(_perso);
		}catch(Exception e)
		{
			SocketManager.GAME_SEND_END_DIALOG_PACKET(_perso.get_compte().getGameThread().get_out());
		}
	}

	public static void Dialog_end(Player _perso)
	{
		SocketManager.GAME_SEND_END_DIALOG_PACKET(_perso.get_compte().getGameThread().get_out());
		if(_perso.get_isTalkingWith() != 0)
			_perso.set_isTalkingWith(0);
	}

	public static void Dialog_start(String packet, Player _perso)
	{
		try
		{
			int npcID = Integer.parseInt(packet.substring(2).split((char)0x0A+"")[0]);
			NPC npc = _perso.get_curCarte().getNPC(npcID);
			if( npc == null)return;
			SocketManager.GAME_SEND_DCK_PACKET(_perso.get_compte().getGameThread().get_out(),npcID);
			int qID = npc.get_template().get_initQuestionID();
			NPC_question quest = World.getNPCQuestion(qID);
			if(quest == null)
			{
				SocketManager.GAME_SEND_END_DIALOG_PACKET(_perso.get_compte().getGameThread().get_out());
				return;
			}
			SocketManager.GAME_SEND_QUESTION_PACKET(_perso.get_compte().getGameThread().get_out(),quest.parseToDQPacket(_perso));
			_perso.set_isTalkingWith(npcID);
		}catch(NumberFormatException e){};
	}

	
}
