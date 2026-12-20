package fr.emu129.application.port.out;

import java.util.List;
import java.util.Optional;

import fr.emu129.domain.item.WeaponStats;
import fr.emu129.domain.monster.MonsterGradeStats;
import fr.emu129.domain.monster.MonsterLoot;
import fr.emu129.domain.spell.Spell;

/** Données de combat de la base monde : les sorts niveau par niveau, et ce que vaut chaque grade de monstre. */
public interface CombatDataRepository {

    Optional<Spell> findSpell(int spellId);

    /** Grades du monstre, du plus faible au plus fort ; vide s'il n'existe pas. */
    List<MonsterGradeStats> findMonsterGrades(int monsterId);

    /** Kamas et objets que laisse le monstre ; rien s'il n'existe pas. */
    MonsterLoot findMonsterLoot(int monsterId);

    /** Coût, portée et taux de l'arme de ce modèle ; vide si l'objet n'est pas une arme. */
    Optional<WeaponStats> findWeapon(int templateId);
}
