package fr.emu129.application.port.out;

import java.util.OptionalLong;

/** Kamas accumulés dans les cagnottes, désignées par la réponse de PNJ qui les met en jeu. */
public interface JackpotRepository {

    /** @return vide si personne n'y a encore joué */
    OptionalLong find(int answerId);

    void save(int answerId, long kamas);
}
