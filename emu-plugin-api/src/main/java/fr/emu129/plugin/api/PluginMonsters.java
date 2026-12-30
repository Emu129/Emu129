package fr.emu129.plugin.api;

import java.util.Collection;
import java.util.List;

import fr.emu129.domain.fight.ArrangedFight;
import fr.emu129.domain.fight.MonsterScript;
import fr.emu129.domain.monster.MonsterGradeStats;
import fr.emu129.domain.monster.MonsterLoot;
import fr.emu129.domain.monster.MonsterTemplate;
import fr.emu129.domain.world.MapPosition;

/**
 * Les monstres qu'un plugin ajoute au jeu, pour que ses sorts les invoquent, et le butin qu'il ajoute aux monstres. Le plugin en
 * donne aussi les textes.
 */
public interface PluginMonsters {

    /**
     * Ajoute un monstre et ses grades. Un de leurs sorts peut être passif : ses effets sont donnés au monstre dès qu'il
     * entre en combat.
     *
     * @throws IllegalArgumentException si un autre plugin a déjà pris son numéro
     */
    void add(MonsterTemplate monster, List<MonsterGradeStats> grades);

    /** Ce monstre joue ses tours ainsi, au lieu de se battre comme les autres. */
    void script(int monsterId, MonsterScript script);

    /**
     * Pose sur une carte les monstres de ce combat, un groupe par carte. Qui les attaque lance ce combat, et le groupe reste là
     * pour les suivants.
     */
    void place(MapPosition position, ArrangedFight fight);

    /** Ce monstre du jeu ou d'un plugin peut laisser cet objet, en plus de son butin et aux mêmes règles. */
    void addDrop(int monsterId, MonsterLoot.Drop drop);

    /** Tous les monstres peuvent laisser cet objet, en plus de leur butin. Les règles de butin du serveur s'y appliquent. */
    void addDropToAll(MonsterLoot.Drop drop);

    /** Aucun monstre du jeu ne laisse plus ces objets ; les butins qu'un plugin ajoute restent. */
    void removeDrops(Collection<Integer> itemTemplateIds);
}
