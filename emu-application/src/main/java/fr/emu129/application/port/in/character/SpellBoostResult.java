package fr.emu129.application.port.in.character;

import java.util.Objects;

/** Résultat d'une montée de sort. */
public sealed interface SpellBoostResult {

    record Boosted(int spellId, int level) implements SpellBoostResult {
    }

    record Refused(String reason) implements SpellBoostResult {
        public Refused {
            Objects.requireNonNull(reason, "reason");
        }
    }
}
