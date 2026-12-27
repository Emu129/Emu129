package fr.emu129.domain.mount;

/**
 * Ce que contiennent les lieux de l'étable d'un personnage.
 *
 * @param stabled  ses dragodindes à l'étable de cet enclos
 * @param parkSize nombre de dragodindes que l'enclos peut accueillir en liberté
 * @param inBag    ses certificats dans son sac
 * @param inBank   ses certificats en banque
 * @param onSale   ses certificats en hôtel de vente
 */
public record MountStorageCounts(int stabled, int parkSize, int inBag, int inBank, int onSale) {
}
