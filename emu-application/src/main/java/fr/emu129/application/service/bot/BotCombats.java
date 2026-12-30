package fr.emu129.application.service.bot;

import java.util.List;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.monster.MonsterGroup;

/** Les combats des bots, par les mêmes voies que ceux des joueurs. */
public interface BotCombats {

    /** Attaque le groupe qu'il a rejoint. Faux s'il n'y est plus. */
    boolean engage(CharacterId bot);

    void ready(CharacterId bot);

    /** Il s'en va au milieu du combat, comme un joueur qui abandonne. */
    void abandon(CharacterId bot);

    /** Les combats de joueurs qu'un bot peut encore rejoindre sur cette carte. */
    List<Call> callsOn(int mapId);

    boolean join(CharacterId bot, Call call);

    /** Ce qui lui reste de vie, en pour cent. */
    int healthOf(CharacterId bot);

    /** Il s'est reposé et a mangé : toute sa vie lui revient. */
    void recover(CharacterId bot);

    /** Un groupe que les joueurs cherchent, comme celui d'un archimonstre : il leur est laissé. */
    boolean isCoveted(int mapId, MonsterGroup group);

    /** @param level celui du joueur qui a lancé ce combat */
    record Call(int fightId, long leaderId, int level) {
    }
}
