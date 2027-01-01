package fr.emu129.application.service.bot;

import java.util.List;
import java.util.Optional;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.fight.ArrangedFight;
import fr.emu129.domain.monster.MonsterGroup;

/** Les combats des bots, par les mêmes voies que ceux des joueurs. */
public interface BotCombats {

    /** Attaque le groupe qu'il a rejoint. Faux s'il n'y est plus. */
    boolean engage(CharacterId bot);

    /** Lance ce combat là où il se tient. Faux s'il n'a pas pu commencer. */
    boolean challenge(CharacterId bot, ArrangedFight fight);

    /** La somme des niveaux de ses monstres. */
    int levelOf(ArrangedFight fight);

    void ready(CharacterId bot);

    /** Il s'en va au milieu du combat, comme un joueur qui abandonne. */
    void abandon(CharacterId bot);

    /** Les combats, de joueurs ou de bots, qu'un bot peut encore rejoindre sur cette carte. */
    List<Call> callsOn(int mapId);

    /** Partout, les joueurs qui demandent de l'aide. */
    List<Plea> pleas();

    /** Faux si le combat a commencé, ou s'il est complet. */
    boolean join(CharacterId bot, Call call);

    /** Le combat contre des monstres où ce joueur se place, s'il y reste une place. */
    Optional<Call> callOf(CharacterId player);

    /** Il entre dans le combat du joueur qui l'a appelé, quel que soit le nombre de bots qui y sont. */
    boolean accompany(CharacterId bot, Call call);

    /** Ce qui lui reste de vie, en pour cent. */
    int healthOf(CharacterId bot);

    /** Il s'est reposé et a mangé : toute sa vie lui revient. */
    void recover(CharacterId bot);

    /** Un groupe que les joueurs cherchent, comme celui d'un archimonstre : il leur est laissé. */
    boolean isCoveted(int mapId, MonsterGroup group);

    /**
     * @param level  celui du personnage qui a lancé ce combat
     * @param urgent il demande de l'aide
     */
    record Call(int fightId, long leaderId, int level, boolean urgent) {

        boolean isFromBot() {
            return leaderId >= CharacterId.FIRST_BOT;
        }
    }

    /** @param room combien de bots peuvent encore venir */
    record Plea(int mapId, Call call, int room) {
    }
}
