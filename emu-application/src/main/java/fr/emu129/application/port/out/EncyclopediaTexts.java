package fr.emu129.application.port.out;

import java.util.Optional;

/** Textes du client dont l'encyclopédie a besoin : effets, descriptions des objets, familles de monstres. */
public interface EncyclopediaTexts {

    /** Texte d'un effet tel que le client l'affiche (« +5 à 10 en force »), vide s'il n'en a pas. */
    Optional<String> effect(int effectId, int min, int max);

    /** Description d'un objet par le client. */
    Optional<String> itemDescription(int itemId);

    /** Famille d'un monstre (« Bouftous », « Larves »…). */
    Optional<String> monsterFamily(int monsterId);
}
