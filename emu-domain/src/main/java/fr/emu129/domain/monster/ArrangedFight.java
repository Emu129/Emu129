package fr.emu129.domain.monster;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.domain.world.MapPosition;

/**
 * Un combat que lance un habitant ou un objet : ses monstres ne viennent pas de la carte, et n'y reviennent pas.
 *
 * @param allies   ceux qui se battent aux côtés du joueur
 * @param scene    là où il se joue, s'il faut y emmener le joueur
 * @param rewarded faux si les monstres ne rapportent ni expérience ni kamas ; leur butin reste
 */
public record ArrangedFight(List<SummonedMonster> monsters, List<SummonedMonster> allies, Optional<Scene> scene,
                            boolean rewarded) {

    public ArrangedFight {
        monsters = List.copyOf(monsters);
        allies = List.copyOf(allies);
        Objects.requireNonNull(scene, "scene");
        if (monsters.isEmpty()) {
            throw new IllegalArgumentException("A fight needs at least one monster");
        }
    }

    public ArrangedFight(List<SummonedMonster> monsters) {
        this(monsters, List.of(), Optional.empty(), true);
    }

    /**
     * Une scène où le joueur tient le rôle d'un autre : son allure, sa vie et ses forces, le temps du combat.
     *
     * @param place où l'on emmène le joueur avant le combat
     * @param role  monstre dont il tient le rôle
     * @param back  où il revient s'il a gagné
     */
    public record Scene(MapPosition place, SummonedMonster role, MapPosition back) {
        public Scene {
            Objects.requireNonNull(place, "place");
            Objects.requireNonNull(role, "role");
            Objects.requireNonNull(back, "back");
        }
    }
}
