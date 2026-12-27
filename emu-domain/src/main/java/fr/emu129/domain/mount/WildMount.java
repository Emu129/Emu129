package fr.emu129.domain.mount;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

/** Les dragodindes sauvages, qu'on combat puis qu'on capture. */
public enum WildMount {
    ALMOND(171, 1, 15),
    GINGER(200, 6, 15),
    GOLDEN(666, 74, 5);

    private final int monsterId;
    private final int modelId;
    private final int captureChance;

    /** @param captureChance chances de la capturer, en pour cent, avant celles du filet et du sort */
    WildMount(int monsterId, int modelId, int captureChance) {
        this.monsterId = monsterId;
        this.modelId = modelId;
        this.captureChance = captureChance;
    }

    public int modelId() {
        return modelId;
    }

    public int captureChance() {
        return captureChance;
    }

    /** Celles qu'il y a parmi ces monstres. */
    public static List<WildMount> among(Set<Integer> monsterIds) {
        return Arrays.stream(values()).filter(wild -> monsterIds.contains(wild.monsterId)).toList();
    }

    static boolean isWild(int modelId) {
        return Arrays.stream(values()).anyMatch(wild -> wild.modelId == modelId);
    }
}
