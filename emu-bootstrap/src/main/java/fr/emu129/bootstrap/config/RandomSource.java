package fr.emu129.bootstrap.config;

import java.util.random.RandomGenerator;

/** Donne à chaque service son tirage au hasard ; les tests de bout en bout y glissent des tirages prévisibles. */
@FunctionalInterface
public interface RandomSource {

    /** @param user classe qui tirera avec ce générateur */
    RandomGenerator forUser(Class<?> user);
}
