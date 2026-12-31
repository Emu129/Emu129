package fr.emu129.domain.account.ogrine;

import java.util.List;

/** La roue du site : ses lots, dans l'ordre où elle les montre. */
public record OgrineWheel(List<Prize> prizes) {

    /** Somme des chances de tous les lots. */
    public static final int TOTAL_CHANCE = 100;

    /** @param chance en pour cent */
    public record Prize(long ogrines, int chance) {

        public Prize {
            if (ogrines <= 0 || chance <= 0) {
                throw new IllegalArgumentException("A wheel prize needs ogrines and a chance: " + ogrines + ", " + chance);
            }
        }
    }

    public OgrineWheel {
        prizes = List.copyOf(prizes);
        int total = prizes.stream().mapToInt(Prize::chance).sum();
        if (total != TOTAL_CHANCE) {
            throw new IllegalArgumentException("The chances of the wheel add up to " + total + " instead of "
                    + TOTAL_CHANCE);
        }
    }

    /** @param roll de 0 à {@link #TOTAL_CHANCE} exclu */
    public Prize prizeAt(int roll) {
        int left = roll;
        for (Prize prize : prizes) {
            left -= prize.chance();
            if (left < 0) {
                return prize;
            }
        }
        throw new IllegalArgumentException("Roll out of the wheel: " + roll);
    }
}
