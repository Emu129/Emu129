package fr.emu129.domain.achievement;

import java.util.List;
import java.util.Map;
import java.util.Set;

/** Ce qu'un personnage vient de faire, ou ce qu'il est devenu : ce que les objectifs des succès regardent. */
public sealed interface Deed {

    /**
     * Un combat gagné contre des monstres.
     *
     * @param defeated   nombre de monstres vaincus de chaque espèce, sans les invocations
     * @param subareaId  sous-zone du combat
     * @param challenges nombre de challenges ordinaires réussis
     * @param trials     challenges de succès réussis, par numéro
     * @param worn       modèles des objets portés
     */
    record MonstersDefeated(Map<Integer, Integer> defeated, int subareaId, int challenges, Set<Integer> trials,
                            Set<Integer> worn) implements Deed {
        public MonstersDefeated {
            defeated = Map.copyOf(defeated);
            trials = Set.copyOf(trials);
            worn = Set.copyOf(worn);
        }

        public boolean challengeSucceeded() {
            return challenges > 0 || !trials.isEmpty();
        }

        boolean beatOneOf(Set<Integer> monsters) {
            return monsters.stream().anyMatch(defeated::containsKey);
        }
    }

    record MapDiscovered(int mapId, int subareaId) implements Deed {
    }

    record QuestFinished(int questId) implements Deed {
    }

    record LevelReached(int level) implements Deed {
    }

    /** @param levels niveau de chacun de ses métiers */
    record JobsPractised(List<Integer> levels) implements Deed {
        public JobsPractised {
            levels = List.copyOf(levels);
        }
    }

    /** Une récolte. */
    record ResourceHarvested() implements Deed {
    }

    /** @param forCustomer vrai si l'objet est allé à un autre joueur */
    record ItemCrafted(boolean forCustomer) implements Deed {
    }

    /** Un artisan a fabriqué un objet pour lui. */
    record CrafterHired() implements Deed {
    }

    /** Une rune posée sur un objet par forgemagie. */
    record RuneMerged() implements Deed {
    }

    /** Des runes tirées d'objets au concasseur. */
    record RunesCrushed(int count) implements Deed {
    }

    record ItemConsumed(int templateId) implements Deed {
    }

    record MountFreed() implements Deed {
    }

    record MountCastrated() implements Deed {
    }

    /** Une de ses dragodindes vient de s'accoupler. */
    record MountMated() implements Deed {
    }

    /** Une dragodinde sauvage de cette race vient d'être capturée. */
    record MountCaptured(int modelId) implements Deed {
    }

    /** Un petit de cette race est né d'une de ses dragodindes. */
    record MountBorn(int modelId) implements Deed {
    }

    /** Un autre succès vient d'être obtenu. */
    record AchievementEarned(int achievementId) implements Deed {
    }

    /** @param points total de ses points de succès */
    record PointsReached(int points) implements Deed {
    }
}
