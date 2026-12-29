package fr.emu129.domain.calendar;

/** Pendant un événement, un monstre d'une sous-zone laisse la place à un autre, qui a les mêmes niveaux. */
public record MonsterReplacement(int subAreaId, int monsterId, int replacementId) {
}
