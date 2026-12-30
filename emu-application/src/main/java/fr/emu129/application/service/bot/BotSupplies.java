package fr.emu129.application.service.bot;

import java.util.Map;
import java.util.Set;

import fr.emu129.domain.character.CharacterId;

/** L'atelier d'un bot : ce qu'il y fabrique, et ce qu'il lui faut pour cela. */
public interface BotSupplies {

    /** Il fabrique ce qu'il avait en tête s'il a tout réuni, puis pense à autre chose. */
    void craft(CharacterId bot);

    /** Les modèles d'objet qu'il garde pour son ouvrage. */
    Set<Integer> keptBy(CharacterId bot);

    /** Ce qu'il lui manque, par modèle d'objet. */
    Map<Integer, Integer> wantedBy(CharacterId bot);
}
