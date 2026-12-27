package fr.emu129.domain.fight.challenge;

import java.util.Map;
import java.util.Optional;

/** Les challenges de succès du client Retro : les mêmes règles que les challenges ordinaires, sous un autre numéro. */
final class Trials {

    private static final Map<Integer, ChallengeType> TYPES = Map.ofEntries(
            Map.entry(88, ChallengeType.NOMAD),
            Map.entry(89, ChallengeType.MYSTIC),
            Map.entry(90, ChallengeType.STICKY),
            Map.entry(91, ChallengeType.SURVIVOR),
            Map.entry(92, ChallengeType.BOLD),
            Map.entry(93, ChallengeType.FOCUS),
            Map.entry(94, ChallengeType.SHARING),
            Map.entry(95, ChallengeType.PETULANT),
            Map.entry(96, ChallengeType.ZOMBIE),
            Map.entry(97, ChallengeType.TWO_FOR_ONE),
            Map.entry(98, ChallengeType.UNTOUCHABLE),
            Map.entry(99, ChallengeType.STATUE),
            Map.entry(100, ChallengeType.VERSATILE),
            Map.entry(101, ChallengeType.BARBARIAN),
            Map.entry(102, ChallengeType.DUEL),
            Map.entry(103, ChallengeType.MOVE_ALONG),
            Map.entry(104, ChallengeType.UNPREDICTABLE),
            Map.entry(105, ChallengeType.CLEAN_HANDS),
            Map.entry(106, ChallengeType.HERMIT),
            Map.entry(107, ChallengeType.BLITZKRIEG),
            Map.entry(108, ChallengeType.FAINTHEARTED),
            Map.entry(109, ChallengeType.RUNNING_TIME),
            Map.entry(110, ChallengeType.OUT_OF_SIGHT),
            Map.entry(111, ChallengeType.REPRIEVE),
            Map.entry(112, ChallengeType.DESIGNATED_VOLUNTEER),
            Map.entry(113, ChallengeType.DUO),
            Map.entry(114, ChallengeType.TRIO));

    private Trials() {
    }

    static Optional<ChallengeType> typeOf(int number) {
        return Optional.ofNullable(TYPES.get(number));
    }
}
