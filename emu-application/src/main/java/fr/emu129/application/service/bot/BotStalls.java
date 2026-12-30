package fr.emu129.application.service.bot;

import java.time.Instant;

import fr.emu129.domain.character.CharacterId;

/** Les étals des bots en mode marchand. */
public interface BotStalls {

    /** A-t-il de quoi garnir un étal ? */
    boolean hasGoods(CharacterId bot);

    /** Reste-t-il de la place sur cette carte, sans gêner les vrais marchands ? */
    boolean hasRoomOn(int mapId);

    /** Il s'installe là où il est. Faux si la place n'est pas libre, ou s'il ne peut pas payer la taxe. */
    boolean open(CharacterId bot, Instant now);

    /** Il a quitté la carte : son étal y apparaît. */
    void show(CharacterId bot);

    /** Faux dès qu'un vrai joueur a pris la place, ou que tout est vendu. */
    boolean isOpen(CharacterId bot);

    void close(CharacterId bot);
}
