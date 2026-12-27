package fr.emu129.application.service.fight;

import java.util.List;
import java.util.OptionalInt;
import java.util.random.RandomGenerator;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.item.SoulStone;

/** La capture des âmes d'un groupe à la fin d'un combat gagné. */
@FunctionalInterface
public interface SoulHunt {

    /** Personne ne capture rien. */
    SoulHunt NONE = (hunter, bonus, mapId, souls, random) -> OptionalInt.empty();

    /**
     * @param hunter un vainqueur dont le sort de capture dure encore à la fin du combat
     * @param bonus  ce que ce sort ajoute à ses chances, en pour cent
     * @param souls  les monstres vaincus
     * @return modèle de la pierre pleine qu'il vient de recevoir ; vide sans pierre assez puissante ou sans réussite
     */
    OptionalInt tryCapture(CharacterId hunter, int bonus, int mapId, List<SoulStone.Soul> souls, RandomGenerator random);
}
