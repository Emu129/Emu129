package fr.emu129.infrastructure.persistence;

import java.util.Collection;
import java.util.Collections;

/** Petits utilitaires SQL communs aux dépôts. */
final class SqlLists {

    private SqlLists() {
    }

    /** « ?, ?, ? » : autant de paramètres que de valeurs, pour une clause IN. */
    static String placeholders(Collection<?> values) {
        return String.join(", ", Collections.nCopies(values.size(), "?"));
    }
}
