package fr.emu129.plugin.api;

/** Les règles du jeu qu'un plugin change sur ce serveur. */
public interface PluginRules {

    /** Des pods en plus pour chaque niveau du personnage ; ceux de plusieurs plugins s'ajoutent. */
    void addPodsPerLevel(int pods);

    /** Pas plus de tant de joueurs dans un combat contre des monstres ; entre plusieurs plugins, le plus strict l'emporte. */
    void limitMonsterFightTeams(int players);

    /** Une caractéristique garde son premier prix, si haut qu'elle monte. */
    void removeCharacteristicTiers();

    /** Cette carte du Duty Free reste ouverte, même si le serveur ferme les autres ({@code emu.duty-free.enabled}). */
    void openDutyFreeMap(int mapId);
}
