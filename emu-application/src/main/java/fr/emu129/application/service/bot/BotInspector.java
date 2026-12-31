package fr.emu129.application.service.bot;

import java.util.List;

import fr.emu129.domain.character.CharacterId;

/** Un bot essaie ce que sa carte propose, comme un joueur curieux, sans rien prendre ni payer. */
public interface BotInspector {

    /** Les PNJ et le zaap de la carte où il se trouve. */
    List<Finding> inspect(CharacterId bot);

    /**
     * @param subject  ce qu'il a essayé : « npc:12 », « zaap:7411 »
     * @param answered faux si rien ne s'est passé
     * @param result   ce qui s'est passé
     */
    record Finding(String subject, String name, boolean answered, String result) {
    }
}
