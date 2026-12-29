package fr.emu129.application.port.in.encyclopedia;

import java.util.List;
import java.util.Optional;

/**
 * L'encyclopédie du site : monstres, objets, panoplies et donjons du serveur, à chercher et à consulter. Lecture seule,
 * ouverte à tous. Les champs image donnent le dessin du client (« items/16/41 », « artworks/1566 »), vide s'il n'en
 * a pas : le site les sert à partir des fichiers du client.
 */
public interface BrowseEncyclopediaUseCase {

    int PAGE_SIZE = 50;

    /** Familles de monstres et types d'objets, pour les filtres des listes. */
    Filters filters();

    /** Monstres dont le nom contient query (sans tenir compte des majuscules ni des accents), d'une famille. */
    Page<MonsterSummary> monsters(String query, String family, int page);

    Optional<MonsterSheet> monster(int id);

    /** Objets dont le nom contient query, d'un type (null pour tous), entre deux niveaux. */
    Page<ItemSummary> items(String query, Integer typeId, int minLevel, int maxLevel, int page);

    Optional<ItemSheet> item(int id);

    Page<ItemSetSummary> sets(String query, int page);

    Optional<ItemSetSheet> set(int id);

    /** Donjons dont le nom ou celui d'un boss contient query, du plus facile au plus dur. */
    Page<DungeonSummary> dungeons(String query, int page);

    Optional<DungeonSheet> dungeon(int id);

    /** Une page de résultats ; page commence à 1. */
    record Page<T>(List<T> results, int page, int pageCount, int total) {

        public Page {
            results = List.copyOf(results);
        }
    }

    record Filters(List<String> monsterFamilies, List<ItemTypeView> itemTypes) {

        public Filters {
            monsterFamilies = List.copyOf(monsterFamilies);
            itemTypes = List.copyOf(itemTypes);
        }
    }

    /** Type d'objet ; category regroupe les types dans les menus (Équipements, Armes, Ressources…). */
    record ItemTypeView(int id, String name, String category, int count) {
    }

    record MonsterSummary(int id, String name, String family, int minLevel, int maxLevel, String image) {
    }

    record ItemSummary(int id, String name, String type, int level, String image) {
    }

    record ItemSetSummary(int id, String name, int itemCount, int level, List<String> images) {

        public ItemSetSummary {
            images = List.copyOf(images);
        }
    }

    /** Lien vers une autre fiche ; image vide pour une panoplie. */
    record Link(int id, String name, String image) {
    }

    /** bossOf : les donjons dont c'est le boss. */
    record MonsterSheet(int id, String name, String image, String family, int minKamas, int maxKamas,
                        List<Grade> grades, List<Drop> drops, List<String> areas, List<Link> bossOf) {

        public MonsterSheet {
            bossOf = List.copyOf(bossOf);
            grades = List.copyOf(grades);
            drops = List.copyOf(drops);
            areas = List.copyOf(areas);
        }
    }

    /** resistances : neutre, terre, feu, eau, air, en pourcentage. */
    record Grade(int grade, int level, int life, int actionPoints, int movementPoints, int initiative,
                 int experience, List<Integer> resistances, int dodgeActionPoints, int dodgeMovementPoints) {

        public Grade {
            resistances = List.copyOf(resistances);
        }
    }

    /** Ce qu'un monstre laisse : percent à 100 de prospection, à partir de threshold de prospection d'équipe. */
    record Drop(int itemId, String itemName, String itemImage, int monsterId, String monsterName,
                String monsterImage, double percent, int threshold, int maxPerFight) {
    }

    /** opens : les donjons dont c'est la clef. */
    record ItemSheet(int id, String name, String image, String type, int level, int weight, int price,
                     String description, List<String> effects, List<String> conditions, Link set, Recipe recipe,
                     List<Link> usedIn, List<Drop> droppedBy, List<Link> opens) {

        public ItemSheet {
            opens = List.copyOf(opens);
            effects = List.copyOf(effects);
            conditions = List.copyOf(conditions);
            usedIn = List.copyOf(usedIn);
            droppedBy = List.copyOf(droppedBy);
        }
    }

    /** Recette d'un objet fabricable ; job peut être vide. */
    record Recipe(String job, List<Ingredient> ingredients) {

        public Recipe {
            ingredients = List.copyOf(ingredients);
        }
    }

    record Ingredient(int id, String name, String image, int quantity) {
    }

    record ItemSetSheet(int id, String name, int level, List<ItemSummary> items, List<SetBonus> bonuses) {

        public ItemSetSheet {
            items = List.copyOf(items);
            bonuses = List.copyOf(bonuses);
        }
    }

    /** level : 0 si le client n'en conseille pas. */
    record DungeonSummary(int id, String name, int level, List<DungeonMonster> bosses) {

        public DungeonSummary {
            bosses = List.copyOf(bosses);
        }
    }

    /**
     * @param freeOrder labyrinthe ou salles au choix : seule la dernière salle a sa place
     * @param key       clef que demande le gardien, ou null si l'entrée est libre
     * @param keyRecipe recette de cette clef, ou null
     * @param rooms     les salles où l'on se bat ; la dernière est celle du boss
     * @param drops     ce que laissent ses boss
     */
    record DungeonSheet(int id, String name, int level, boolean freeOrder, Link key, Recipe keyRecipe,
                        Place entrance, List<DungeonMonster> bosses, List<List<DungeonMonster>> rooms,
                        List<Drop> drops) {

        public DungeonSheet {
            bosses = List.copyOf(bosses);
            rooms = rooms.stream().map(List::copyOf).toList();
            drops = List.copyOf(drops);
        }
    }

    record DungeonMonster(int id, String name, String image, int minLevel, int maxLevel) {
    }

    record Place(int x, int y, String area) {
    }

    record SetBonus(int itemCount, List<String> effects) {

        public SetBonus {
            effects = List.copyOf(effects);
        }
    }
}
