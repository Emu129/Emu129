package fr.emu129.application.port.out;

import java.util.List;
import java.util.Map;

/**
 * Le contenu de la base monde que montre l'encyclopédie du site : monstres, objets, panoplies, butins, recettes,
 * zones et donjons, lus d'un bloc. Rien ici ne change en cours de route.
 */
public interface EncyclopediaSource {

    Snapshot load();

    record Snapshot(List<MonsterRow> monsters, List<ItemTypeRow> itemTypes, List<ItemRow> items, List<SetRow> sets,
                    List<DropRow> drops, List<IngredientRow> ingredients, Map<Integer, String> recipeJobs,
                    List<SpawnRow> spawns, List<DungeonRow> dungeons) {

        public Snapshot {
            monsters = List.copyOf(monsters);
            itemTypes = List.copyOf(itemTypes);
            items = List.copyOf(items);
            sets = List.copyOf(sets);
            drops = List.copyOf(drops);
            ingredients = List.copyOf(ingredients);
            recipeJobs = Map.copyOf(recipeJobs);
            spawns = List.copyOf(spawns);
            dungeons = List.copyOf(dungeons);
        }
    }

    /**
     * Espèce de monstre et ses grades, du plus faible au plus fort.
     *
     * @param gfxId son dessin dans le client, 0 s'il n'en a pas
     */
    record MonsterRow(int id, String name, int gfxId, int minKamas, int maxKamas, List<GradeRow> grades) {

        public MonsterRow {
            grades = List.copyOf(grades);
        }
    }

    /** Résistances en pourcentage : neutre, terre, feu, eau, air. */
    record GradeRow(int grade, int level, int life, int actionPoints, int movementPoints, int initiative,
                    int experience, int strength, int wisdom, int intelligence, int chance, int agility,
                    int resistNeutral, int resistEarth, int resistFire, int resistWater, int resistAir,
                    int dodgeActionPoints, int dodgeMovementPoints) {
    }

    record ItemTypeRow(int id, int superTypeId, String name) {
    }

    /** condition : expression du client (CS>30&PL>59…), vide sans condition. */
    record ItemRow(int id, String name, int typeId, int level, int weight, int price, String condition,
                   List<EffectRow> effects) {

        public ItemRow {
            effects = List.copyOf(effects);
        }
    }

    /** Effet du client : fourchette tirée à la création de l'objet, ou valeur fixe (max = min). */
    record EffectRow(int effectId, int min, int max) {
    }

    /** Panoplie : ses objets, et ses bonus selon le nombre d'objets portés. */
    record SetRow(int id, String name, List<Integer> itemIds, Map<Integer, List<EffectRow>> bonuses) {

        public SetRow {
            itemIds = List.copyOf(itemIds);
            bonuses = Map.copyOf(bonuses);
        }
    }

    /** percent : chance de base à 100 de prospection ; threshold : prospection d'équipe à atteindre. */
    record DropRow(int monsterId, int itemId, double percent, int threshold, int maxPerFight) {
    }

    record IngredientRow(int itemId, int ingredientId, int quantity) {
    }

    /**
     * Donjon.
     *
     * @param level      niveau conseillé par le client, 0 s'il n'en donne pas
     * @param freeOrder  labyrinthe ou salles au choix : seule la dernière salle a sa place
     * @param keyItemId  clef que demande le gardien, 0 si l'entrée est libre
     * @param entrance   où se tient le gardien
     * @param bosses     monstres à vaincre à la fin
     * @param rooms      monstres de chaque salle où l'on se bat, dans l'ordre
     */
    record DungeonRow(int id, String name, int level, boolean freeOrder, int keyItemId, PlaceRow entrance,
                      List<Integer> bosses, List<List<Integer>> rooms) {

        public DungeonRow {
            bosses = List.copyOf(bosses);
            rooms = rooms.stream().map(List::copyOf).toList();
        }
    }

    /** Une carte du monde : ses coordonnées et la zone que le client affiche. */
    record PlaceRow(int x, int y, String area) {
    }

    /** Sous-zone où le monstre apparaît (groupe aléatoire ou fixe). */
    record SpawnRow(int monsterId, int subAreaId, String subAreaName) {
    }
}
