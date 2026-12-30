package fr.emu129.application.port.out;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;

import fr.emu129.domain.job.ForgePotion;
import fr.emu129.domain.job.ForgeRune;
import fr.emu129.domain.job.Job;
import fr.emu129.domain.job.JobExperienceTable;
import fr.emu129.domain.job.JobSkill;
import fr.emu129.domain.job.Recipe;

/** Les métiers du jeu, leurs compétences, leurs outils et leur table d'expérience (base monde). */
public interface JobCatalog {

    List<Job> jobs();

    Optional<Job> job(int jobId);

    /** Compétences du métier, récoltes par niveau requis puis ateliers. */
    List<JobSkill> skillsOf(int jobId);

    /** La compétence de métier, quel que soit le métier qui la donne. */
    Optional<JobSkill> skill(int skillId);

    /** Ce que peut rapporter une compétence de récolte (modèles d'objet) : une ressource, ou l'un de ces poissons. */
    List<Integer> resourcesOf(int skillId);

    /** Le monstre qui protège cette ressource (modèle d'objet). */
    OptionalInt protectorOf(int resourceId);

    /**
     * L'objet que fabrique cette compétence d'atelier avec exactement ces ingrédients.
     *
     * @param ingredients quantité de chaque modèle d'objet posé
     */
    OptionalInt recipe(int skillId, Map<Integer, Integer> ingredients);

    /** Tout ce que fabrique cette compétence d'atelier, par numéro d'objet. */
    List<Recipe> recipesOf(int skillId);

    /** Vrai pour un atelier où n'importe qui travaille, sans métier ni outil : éplucher, concasser des ressources. */
    boolean isOpenToAll(int skillId);

    /** Le type d'objet qu'améliore cet atelier de forgemagie ; vide pour un autre atelier. */
    OptionalInt forgedItemType(int skillId);

    /** Toutes les runes de forgemagie. */
    List<ForgeRune> runes();

    /** La rune de forgemagie de ce modèle d'objet. */
    Optional<ForgeRune> rune(int templateId);

    /** La potion de forgemagie de ce modèle d'objet. */
    Optional<ForgePotion> potion(int templateId);

    JobExperienceTable experience();

    /** Les outils du métier (modèles d'objet), par numéro. */
    List<Integer> toolsOf(int jobId);

    /** Vrai si cette arme est un outil du métier. */
    boolean isTool(int jobId, int itemTemplateId);
}
