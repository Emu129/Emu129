package fr.emu129.server.game;

import java.util.List;

import fr.emu129.core.character.GameCharacter;

/** Mise en forme des personnages pour les paquets ALK et ASK. */
final class CharacterPackets {

    private CharacterPackets() {
    }

    /** ALK durée|nombre|id;nom;niveau;gfx;c1;c2;c3;équipement;marchand;serveur;morts;niveauMax; */
    static String list(long subscriptionMillis, int serverId, List<GameCharacter> characters) {
        StringBuilder sb = new StringBuilder("ALK").append(subscriptionMillis).append('|').append(characters.size());
        for (GameCharacter c : characters) {
            sb.append('|')
                    .append(c.id()).append(';')
                    .append(c.name()).append(';')
                    .append(c.level()).append(';')
                    .append(c.gfxId()).append(';')
                    .append(color(c.color1())).append(';')
                    .append(color(c.color2())).append(';')
                    .append(color(c.color3())).append(';')
                    .append(accessories(c)).append(';')
                    .append(0).append(';')          // pas en mode marchand
                    .append(serverId).append(';')
                    .append(';')                    // nombre de morts (mode héroïque)
                    .append(';');                   // niveau maximum atteint (mode héroïque)
        }
        return sb.toString();
    }

    /** ASK|id|nom|niveau|classe|sexe|gfx|c1|c2|c3|objets */
    static String selected(GameCharacter c) {
        return "ASK|" + c.id() + '|' + c.name() + '|' + c.level() + '|' + c.breed().id() + '|' + c.sex()
                + '|' + c.gfxId() + '|' + color(c.color1()) + '|' + color(c.color2()) + '|' + color(c.color3())
                + '|';                                 // inventaire vide à cette étape
    }

    /** Arme, coiffe, cape, familier, bouclier en hexadécimal ; vides tant qu'il n'y a pas d'objets. */
    private static String accessories(GameCharacter c) {
        return ",,,,";
    }

    static String color(int color) {
        return color < 0 ? "-1" : Integer.toHexString(color);
    }
}
