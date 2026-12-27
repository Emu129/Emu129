package fr.emu129.application.port.in.conquest;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import fr.emu129.application.port.in.game.TeleportResult;
import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.conquest.Prism;

/** La conquête de territoire : les prismes, leurs combats, et ce que les zones rapportent à leur camp. */
public interface ConquestUseCase {

    /**
     * Ce que les zones valent à un joueur, en pour cent.
     *
     * @param base       bonus dans les zones de son camp, avant son grade
     * @param multiplier ce par quoi son grade le multiplie ; 0 s'il n'en profite pas, ailes rangées
     * @param malus      ce qu'il perd dans les zones de l'ennemi
     */
    record Bonuses(int base, int multiplier, int malus) {
    }

    /** Part de son camp parmi les joueurs aux ailes déployées, en pour cent. */
    record Balance(int world, int area) {
    }

    /**
     * Où il peut aller depuis ce prisme.
     *
     * @param costs    prix en kamas, par carte
     * @param attacked cartes dont le prisme est attaqué
     */
    record PrismMenu(int currentMapId, Map<Integer, Integer> costs, List<Integer> attacked) {
        public PrismMenu {
            costs = Map.copyOf(costs);
            attacked = List.copyOf(attacked);
        }
    }

    /** Il entre en jeu. Le camp de chaque sous-zone qui en a un. */
    Map<Integer, Alignment> enterGame(CharacterId characterId);

    /** Il quitte le jeu : il ne défend plus rien, et ses fenêtres se ferment. */
    void leaveGame(CharacterId characterId);

    /** Les prismes visibles sur sa carte. */
    List<Prism> prismsAround(CharacterId characterId);

    Bonuses bonusesOf(CharacterId characterId);

    Balance balanceOf(CharacterId characterId);

    /** L'état de toutes les zones, tenu à jour jusqu'à {@link #stopWatchingWorld}. */
    WorldSheet watchWorld(CharacterId characterId);

    void stopWatchingWorld(CharacterId characterId);

    /** Le combat du prisme de sa zone, tenu à jour jusqu'à {@link #stopWatchingPrism}. */
    void watchPrism(CharacterId characterId);

    void stopWatchingPrism(CharacterId characterId);

    /** Il s'inscrit pour défendre le prisme de sa zone. */
    void defend(CharacterId characterId);

    void stopDefending(CharacterId characterId);

    /** Il échange sa place avec cet autre défenseur : un combattant la cède, un réserviste de plus haut grade la prend. */
    void exchangePlaces(CharacterId characterId, CharacterId otherId);

    /** @return faux si le combat ne commence pas ; le joueur sait alors pourquoi */
    boolean attack(CharacterId characterId, long actorId);

    /** Utilise ce prisme pour voyager ; vide s'il le lui refuse. */
    Optional<PrismMenu> openTravel(CharacterId characterId, long actorId);

    Optional<TeleportResult.Teleported> travel(CharacterId characterId, int destinationMapId);
}
