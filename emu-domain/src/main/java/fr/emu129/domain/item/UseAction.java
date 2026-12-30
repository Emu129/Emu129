package fr.emu129.domain.item;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.random.RandomGenerator;

import fr.emu129.domain.character.Breed;
import fr.emu129.domain.character.Characteristic;
import fr.emu129.domain.guild.GuildEstate;
import fr.emu129.domain.spell.Spell;
import fr.emu129.domain.world.Appearance;
import fr.emu129.domain.world.ReadableDocument;

/**
 * Ce que fait un objet à usage unique quand on l'utilise. Les valeurs en fourchette sont tirées à l'usage.
 */
public sealed interface UseAction {

    /** Rend des points de vie (pains, potions de soin, poissons, viandes…). */
    record RestoreLife(int min, int max) implements UseAction, Ranged {
        public RestoreLife {
            Ranged.check(min, max);
        }
    }

    /** Rend des points d'énergie. */
    record RestoreEnergy(int min, int max) implements UseAction, Ranged {
        public RestoreEnergy {
            Ranged.check(min, max);
        }
    }

    /** Donne de l'expérience (parchemins d'expérience). */
    record GainExperience(int min, int max) implements UseAction, Ranged {
        public GainExperience {
            Ranged.check(min, max);
        }
    }

    /** Ajoute des points de base, de manière définitive, à une caractéristique (parchemins, poissons ****…). */
    record GainCharacteristic(Characteristic characteristic, int min, int max) implements UseAction, Ranged {
        public GainCharacteristic {
            Objects.requireNonNull(characteristic, "characteristic");
            Ranged.check(min, max);
        }
    }

    /** Donne des points de caractéristiques à investir. */
    record GainCharacteristicPoints(int min, int max) implements UseAction, Ranged {
        public GainCharacteristicPoints {
            Ranged.check(min, max);
        }
    }

    /** Donne des points de sorts. */
    record GainSpellPoints(int min, int max) implements UseAction, Ranged {
        public GainSpellPoints {
            Ranged.check(min, max);
        }
    }

    /** Donne des kamas (bourses). */
    record GainKamas(int min, int max) implements UseAction, Ranged {
        public GainKamas {
            Ranged.check(min, max);
        }
    }

    /** Ramène au point de sauvegarde (potion de rappel). */
    record ReturnToSavePoint() implements UseAction {
    }

    /**
     * Emmène sur une carte (potions de cité, de village…).
     *
     * @param kept l'objet reste dans le sac et peut resservir ; il part même d'Incarnam, qui interdit les autres
     */
    record Teleport(int mapId, int cellId, boolean kept) implements UseAction {
        public Teleport {
            if (mapId < 0 || cellId < 0) {
                throw new IllegalArgumentException("Invalid destination " + mapId + ", " + cellId);
            }
        }

        /** Objet détruit par son usage. */
        public Teleport(int mapId, int cellId) {
            this(mapId, cellId, false);
        }
    }

    /** Transforme celui qui la boit, jusqu'à son prochain combat ou sa déconnexion (potion de transformation). */
    record ChangeLook(int gfxId) implements UseAction {
        public ChangeLook {
            if (gfxId <= 0) {
                throw new IllegalArgumentException("Invalid look: " + gfxId);
            }
        }
    }

    /**
     * Cache celui qui la boit, ou le fait passer pour un objet (potions de camouflage, de Pouflage…).
     *
     * @param end ce qui met fin au camouflage
     */
    record Camouflage(int gfxId, Appearance.End end) implements UseAction {
        public Camouflage {
            checkPositive(gfxId);
            Objects.requireNonNull(end, "end");
        }
    }

    /** Révèle les personnages camouflés de la carte (Potion de remouflage). */
    record RevealCamouflaged() implements UseAction {
    }

    /** Fait attaquer de lui-même les ennemis qui s'approchent à moins de tant de cases (potions d'agression). */
    record StandGuard(int distance) implements UseAction {
        public StandGuard {
            checkPositive(distance);
        }
    }

    /** Donne aux clients la position de l'artisan de ce métier, où qu'il soit (runes de métier). */
    record ShareCraftPosition(int jobId) implements UseAction {
        public ShareCraftPosition {
            checkPositive(jobId);
        }
    }

    /** Ramène dans sa maison (Potion de Foyer). */
    record ReturnHome() implements UseAction {
    }

    /**
     * Apprend un sort au niveau 1 (parchemins de sort), ou monte d'un niveau celui qu'il connaît déjà.
     *
     * @param maxLevel niveau que ces parchemins ne dépassent pas : 1 s'ils n'apprennent le sort qu'une fois
     */
    record LearnSpell(int spellId, int maxLevel) implements UseAction {
        public LearnSpell {
            if (spellId <= 0 || maxLevel < 1 || maxLevel > Spell.MAX_LEVEL) {
                throw new IllegalArgumentException("Invalid spell " + spellId + " up to level " + maxLevel);
            }
        }

        /** Un parchemin du jeu : il apprend le sort une seule fois. */
        public LearnSpell(int spellId) {
            this(spellId, 1);
        }
    }

    /** Apprend une attitude (parchemins « Vent de panique » et « Pointer du doigt »). */
    record LearnEmote(int emoteId) implements UseAction {
        public LearnEmote {
            checkPositive(emoteId);
        }
    }

    /** Fait oublier un niveau d'un sort et rend les points de sorts qu'il avait coûtés (potions d'oubli). */
    record ForgetSpellLevel(int spellId) implements UseAction {
        public ForgetSpellLevel {
            if (spellId <= 0) {
                throw new IllegalArgumentException("Invalid spell " + spellId);
            }
        }
    }

    /** Fait oublier un métier (potions d'oubli de métier). */
    record ForgetJob(int jobId) implements UseAction {
        public ForgetJob {
            if (jobId <= 0) {
                throw new IllegalArgumentException("Invalid job " + jobId);
            }
        }
    }

    /** Donne des bonus pour quelques combats (friandises), écrits dans les effets de l'objet. */
    record StartBoost(ItemTemplate template, List<ItemEffect> effects) implements UseAction {
        public StartBoost {
            Objects.requireNonNull(template, "template");
            effects = List.copyOf(effects);
        }
    }

    /** Relâche les monstres d'une pierre d'âme, dans une arène seulement. */
    record ReleaseSouls(List<SoulStone.Soul> souls) implements UseAction {
        public ReleaseSouls {
            souls = List.copyOf(souls);
        }
    }

    /** Donne de l'expérience dans un métier exercé (parchemins de métier). */
    record GainJobExperience(int jobId, int points) implements UseAction {
        public GainJobExperience {
            if (jobId <= 0 || points <= 0) {
                throw new IllegalArgumentException("Invalid job experience " + jobId + ", " + points);
            }
        }
    }

    /** Fait dépasser ses maximums au familier porté, s'il est de cette espèce (potions Eupéoh). */
    record EnhancePet(int petTemplateId) implements UseAction {
        public EnhancePet {
            if (petTemplateId <= 0) {
                throw new IllegalArgumentException("Invalid pet " + petTemplateId);
            }
        }
    }

    /** Apprend un métier (manuels). */
    record LearnJob(int jobId) implements UseAction {
        public LearnJob {
            if (jobId <= 0) {
                throw new IllegalArgumentException("Invalid job " + jobId);
            }
        }
    }

    /** Prend l'allure d'une classe, dans son propre sexe (potions de déguisement). */
    record Disguise(Breed breed) implements UseAction {
        public Disguise {
            Objects.requireNonNull(breed, "breed");
        }
    }

    /** Éclot : un monstre sauvage apparaît là où se tient le personnage (œufs de Bwak). */
    record HatchMonster(int monsterId, int level) implements UseAction {
        public HatchMonster {
            if (monsterId <= 0 || level <= 0) {
                throw new IllegalArgumentException("Invalid monster " + monsterId + ", " + level);
            }
        }
    }

    /** Appelle sa monture, ou la renvoie : l'objet reste dans le sac (Saut Sifflard). */
    record CallMount() implements UseAction {
    }

    /**
     * Fait venir sur sa carte les membres de son groupe.
     *
     * @param distance ceux qui sont à ce nombre de cartes, ou plus, restent où ils sont
     * @param delay    secondes à attendre entre deux appels du même joueur
     */
    record RallyParty(int distance, int delay) implements UseAction {
        public RallyParty {
            if (distance <= 0 || delay < 0) {
                throw new IllegalArgumentException("Invalid rally: " + distance + " maps, " + delay + " s");
            }
        }
    }

    /** Ce familier rend les ressources qui l'ont fait grandir, et perd les bonus qu'elles lui ont donnés. */
    record GiveBackMeals() implements UseAction {
    }

    /** Donne à la monture équipée le gène Caméléon : elle prend les couleurs de son cavalier. */
    record MakeMountChameleon() implements UseAction {
    }

    /** Inscrit la cible sur ce nombre de parchemins liés (parchemins de recherche et de mercenariat vierges). */
    record MarkTarget(int boundTemplateId, int quantity) implements UseAction {
        public MarkTarget {
            if (boundTemplateId <= 0 || quantity <= 0) {
                throw new IllegalArgumentException("Invalid scrolls " + boundTemplateId + ", " + quantity);
            }
        }
    }

    /** Dit où se trouve ce joueur (parchemin lié, ordre d'exécution). */
    record LocateTarget(String name) implements UseAction {
        public LocateTarget {
            Objects.requireNonNull(name, "name");
        }
    }

    /** Défait le mariage de la cible (La Force Divorce). */
    record Divorce() implements UseAction {
    }

    /** Agit sur la vie ou l'âme d'autres joueurs de la carte (objets de dons). */
    sealed interface SpiritAction extends UseAction permits Revive, HealAllies, ReviveAllies, FreeSoul, FreeSouls {
    }

    /** Ramène un fantôme à la vie avec ces points d'énergie (Sang de Phénix). */
    record Revive(int energy) implements SpiritAction {
        public Revive {
            checkPositive(energy);
        }
    }

    /** Rend ce pourcentage de leur vie à tous les alliés présents sur la carte. */
    record HealAllies(int percent) implements SpiritAction {
        public HealAllies {
            checkPositive(percent);
        }
    }

    /** Ramène à la vie tous les alliés présents sur la carte. */
    record ReviveAllies(int energy) implements SpiritAction {
        public ReviveAllies {
            checkPositive(energy);
        }
    }

    /** Envoie l'âme d'un ennemi mort au cimetière. */
    record FreeSoul() implements SpiritAction {
    }

    /** Envoie au cimetière les âmes de tous les ennemis morts sur la carte. */
    record FreeSouls() implements SpiritAction {
    }

    private static void checkPositive(int value) {
        if (value <= 0) {
            throw new IllegalArgumentException("Positive value expected: " + value);
        }
    }

    /**
     * Donne un seul de ces objets, tiré au sort (sacs surprises, cadeaux de Nowel).
     *
     * @param weights chances relatives de chaque modèle
     */
    record GiveOneOf(Map<Integer, Integer> weights) implements UseAction {
        public GiveOneOf {
            weights = Map.copyOf(weights);
            if (weights.isEmpty() || weights.values().stream().anyMatch(weight -> weight <= 0)) {
                throw new IllegalArgumentException("Invalid surprise " + weights);
            }
        }

        public int draw(RandomGenerator random) {
            int left = random.nextInt(weights.values().stream().mapToInt(Integer::intValue).sum());
            for (Map.Entry<Integer, Integer> gift : new TreeMap<>(weights).entrySet()) {
                left -= gift.getValue();
                if (left < 0) {
                    return gift.getKey();
                }
            }
            throw new IllegalStateException("No gift drawn from " + weights);
        }
    }

    /** Donne des objets (cadeaux, sacs…). */
    record GiveItem(int templateId, int quantity) implements UseAction {
        public GiveItem {
            if (templateId <= 0 || quantity <= 0) {
                throw new IllegalArgumentException("Invalid gift " + templateId + " x" + quantity);
            }
        }
    }

    /**
     * Lance une fée d'artifice sur la cellule visée.
     *
     * @param gfx  fichier de l'effet dans clips/spells du client
     * @param size taille de l'effet (petite, moyenne, grande…)
     */
    record LaunchFirework(int gfx, int size) implements UseAction {
        public LaunchFirework {
            if (gfx <= 0 || size <= 0) {
                throw new IllegalArgumentException("Invalid firework " + gfx + ", " + size);
            }
        }
    }

    /** Ouvre la guilde aux enclos ou aux maisons, d'où l'on se téléporte : l'objet reste dans le sac jusque-là. */
    record OpenGuildEstates(GuildEstate estate) implements UseAction {
        public OpenGuildEstates {
            Objects.requireNonNull(estate, "estate");
        }
    }

    /** Ouvre un livre : l'objet reste dans le sac. */
    record ReadDocument(ReadableDocument document) implements UseAction {
        public ReadDocument {
            Objects.requireNonNull(document, "document");
        }
    }

    /** Pose un prisme là où se tient le joueur : son camp prend la zone. */
    record PlacePrism() implements UseAction {
    }

    /** Emmène au prisme de son camp le plus proche (Potion de rappel prismatique). */
    record ReturnToPrism() implements UseAction {
    }

    /** Emmène dans un village de conquête, si son camp le tient. */
    record GoToVillage(int subAreaId) implements UseAction {
        public GoToVillage {
            if (subAreaId <= 0) {
                throw new IllegalArgumentException("Invalid village " + subAreaId);
            }
        }
    }

    /** Une action dont la valeur est tirée dans une fourchette. */
    sealed interface Ranged permits RestoreLife, RestoreEnergy, GainExperience, GainCharacteristic,
            GainCharacteristicPoints, GainSpellPoints, GainKamas {

        int min();

        int max();

        default int roll(RandomGenerator random) {
            return min() == max() ? min() : random.nextInt(min(), max() + 1);
        }

        static void check(int min, int max) {
            if (min < 0 || min > max) {
                throw new IllegalArgumentException("Invalid range " + min + ".." + max);
            }
        }
    }
}
