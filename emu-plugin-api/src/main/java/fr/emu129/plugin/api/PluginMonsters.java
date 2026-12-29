package fr.emu129.plugin.api;

import java.util.List;

import fr.emu129.domain.monster.MonsterGradeStats;
import fr.emu129.domain.monster.MonsterLoot;
import fr.emu129.domain.monster.MonsterTemplate;

/**
 * Les monstres qu'un plugin ajoute au jeu, pour que ses sorts les invoquent, et le butin qu'il ajoute à tous. Le plugin en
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

    /** Tous les monstres peuvent laisser cet objet, en plus de leur butin. Les règles de butin du serveur s'y appliquent. */
    void addDropToAll(MonsterLoot.Drop drop);
}
