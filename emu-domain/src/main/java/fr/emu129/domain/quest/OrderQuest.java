package fr.emu129.domain.quest;

/**
 * L'épreuve d'un ordre : la terminer y fait entrer, ou monter d'un rang.
 *
 * @param specialization place gagnée, telle que le client la numérote
 */
public record OrderQuest(int questId, int specialization) {
}
