package fr.emu129.temporis.parchomancy;

import java.util.List;
import java.util.stream.Stream;

import fr.emu129.plugin.api.PluginContext;
import fr.emu129.temporis.common.SeasonTable;

/** Les règles de la saison qui ne sont pas de simples multiplicateurs, d'après le devblog officiel. */
final class SeasonRules {

    /** Joueurs dans un combat contre des monstres. */
    static final int TEAM = 4;
    /** Le message de passage de niveau de la saison, vu en vidéo, annonce 10 pods. */
    static final int PODS_PER_LEVEL = 10;

    private SeasonRules() {
    }

    static void install(PluginContext context) {
        context.rules().removeCharacteristicTiers();
        context.rules().limitMonsterFightTeams(TEAM);
        context.rules().addPodsPerLevel(context.settings().integer("pods-per-level", PODS_PER_LEVEL));
        context.monsters().removeDrops(classSets());
    }

    /** Les pièces des panoplies de classe, seuls équipements que les monstres ne laissent pas. */
    static List<Integer> classSets() {
        return SeasonTable.read(SeasonRules.class, "class_sets.csv").stream()
                .flatMap(row -> Stream.of(row.get("items").split(" "))).map(Integer::valueOf).toList();
    }
}
