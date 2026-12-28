package fr.emu129.application.port.in.conquest;

import java.util.List;

import fr.emu129.domain.alignment.Alignment;

/**
 * L'état de la conquête, tel que le voit un joueur.
 *
 * @param owned    zones de son camp, villages compris
 * @param possible zones que son camp peut tenir, avec les villages qu'il a
 */
public record WorldSheet(int owned, int possible, int ownedVillages, List<Zone> zones, List<VillageSheet> villages) {

    /**
     * @param prismMapId carte de son prisme ; 0 sans prisme
     * @param attackable son camp peut la prendre : elle est à l'ennemi et touche une zone à lui, ou est libre
     */
    public record Zone(int subAreaId, Alignment owner, boolean fighting, int prismMapId, boolean attackable) {
    }

    /**
     * @param areaId    zone du village, dont le client affiche le nom
     * @param doorOpen  la porte du village est ouverte
     * @param prismOpen la salle de son prisme est ouverte
     */
    public record VillageSheet(int areaId, Alignment owner, boolean doorOpen, boolean prismOpen) {
    }

    public WorldSheet {
        zones = List.copyOf(zones);
        villages = List.copyOf(villages);
    }
}
