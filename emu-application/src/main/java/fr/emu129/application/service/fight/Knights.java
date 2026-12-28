package fr.emu129.application.service.fight;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.MonsterRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.domain.fight.FightTeam;
import fr.emu129.domain.fight.Fighter;
import fr.emu129.domain.monster.MonsterGroup;
import fr.emu129.domain.monster.MonsterTemplate;

/**
 * Les Chevaliers : l'un d'eux vole au secours du joueur neutre que l'on agresse, partout sauf sur les terres de Bonta
 * et de Brâkmar. Il est à la mesure de l'agresseur.
 */
final class Knights {

    static final int KNIGHT = 394;
    /** Zones de Bonta et de Brâkmar. */
    private static final Set<Integer> CITY_AREAS = Set.of(7, 11);
    /** L'agresseur et sa victime portent le numéro de leur personnage : les négatifs sont libres. */
    private static final int FIGHTER_ID = -1;

    private final MapRepository maps;
    private final MonsterRepository monsters;
    private final FighterFactory fighters;

    Knights(MapRepository maps, MonsterRepository monsters, FighterFactory fighters) {
        this.maps = Objects.requireNonNull(maps, "maps");
        this.monsters = Objects.requireNonNull(monsters, "monsters");
        this.fighters = Objects.requireNonNull(fighters, "fighters");
    }

    /**
     * @param cells places libres du côté de la victime
     * @return vide si personne ne vient
     */
    Optional<Fighter> rescue(OnlinePlayer attacker, List<Integer> cells) {
        OptionalInt area = maps.findAreaId(attacker.mapId());
        if (cells.isEmpty() || area.isEmpty() || CITY_AREAS.contains(area.getAsInt())) {
            return Optional.empty();
        }
        return Optional.ofNullable(monsters.findMonsters(List.of(KNIGHT)).get(KNIGHT))
                .filter(knight -> !knight.levels().isEmpty())
                .map(knight -> new MonsterGroup.Member(knight,
                        levelAgainst(attacker.character().level().value(), knight)))
                .map(member -> fighters.monsterFighter(FIGHTER_ID, member, cells.getFirst())
                        .inTeam(FightTeam.DEFENDERS));
    }

    /** Le premier grade au moins aussi fort que l'agresseur, sinon le plus fort de tous. */
    private static int levelAgainst(int attackerLevel, MonsterTemplate knight) {
        List<Integer> levels = knight.levels().stream().sorted().toList();
        return levels.stream().filter(level -> level >= attackerLevel).findFirst().orElse(levels.getLast());
    }
}
