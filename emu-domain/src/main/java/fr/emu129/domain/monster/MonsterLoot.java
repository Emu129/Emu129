package fr.emu129.domain.monster;

import java.util.List;

/**
 * Ce qu'un monstre laisse quand il est vaincu.
 *
 * @param drops objets qu'il peut laisser
 */
public record MonsterLoot(int monsterId, long minKamas, long maxKamas, List<Drop> drops) {

    public static MonsterLoot none(int monsterId) {
        return new MonsterLoot(monsterId, 0, 0, List.of());
    }

    public MonsterLoot {
        drops = List.copyOf(drops);
        if (minKamas < 0 || maxKamas < 0) {
            throw new IllegalArgumentException("Negative kamas for monster " + monsterId);
        }
    }

    /**
     * Un objet que le monstre peut laisser.
     *
     * @param percent   chance de base, en pourcentage, pour une équipe à 100 de prospection
     * @param threshold prospection d'équipe à atteindre pour qu'il puisse tomber
     * @param max       exemplaires au plus par combat, 0 sans limite
     */
    public record Drop(int itemTemplateId, double percent, int threshold, int max) {
        public Drop {
            if (percent < 0 || threshold < 0 || max < 0) {
                throw new IllegalArgumentException("Invalid drop of item " + itemTemplateId);
            }
        }
    }
}
