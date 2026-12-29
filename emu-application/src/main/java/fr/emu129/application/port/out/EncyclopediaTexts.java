package fr.emu129.application.port.out;

import java.util.Optional;

/** Textes du client dont l'encyclopédie a besoin : effets, descriptions des objets, familles de monstres, dessins. */
public interface EncyclopediaTexts {

    /** Texte d'un effet tel que le client l'affiche (« +5 à 10 en force »), vide s'il n'en a pas. */
    Optional<String> effect(int effectId, int min, int max);

    /** Description d'un objet par le client. */
    Optional<String> itemDescription(int itemId);

    /** Famille d'un monstre (« Bouftous », « Larves »…). */
    Optional<String> monsterFamily(int monsterId);

    /** Dessin d'un objet dans le client, sans extension : « items/16/41 » (dossier de son type, numéro). */
    Optional<String> itemImage(int itemId);
}
