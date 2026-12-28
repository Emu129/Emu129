package fr.emu129.application.port.out;

import java.util.List;
import java.util.Map;

import fr.emu129.domain.social.GearEmote;

/** Ce que des objets de la base monde donnent tant qu'on les porte : une attitude, un titre. */
public interface GearExpressionRepository {

    List<GearEmote> emotes();

    /** Titre du client affiché par chaque modèle d'objet qui en donne un. */
    Map<Integer, Integer> titlesByTemplate();
}
