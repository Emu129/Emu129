package fr.emu129.domain.item;

import java.util.List;
import java.util.Objects;
import java.util.random.RandomGenerator;

import fr.emu129.domain.character.Characteristic;
import fr.emu129.domain.guild.GuildEstate;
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

    /** Emmène sur une carte (potions de cité, de village…). */
    record Teleport(int mapId, int cellId) implements UseAction {
        public Teleport {
            if (mapId < 0 || cellId < 0) {
                throw new IllegalArgumentException("Invalid destination " + mapId + ", " + cellId);
            }
        }
    }

    /** Transforme celui qui la boit, jusqu'à sa déconnexion (potion de transformation). */
    record ChangeLook(int gfxId) implements UseAction {
        public ChangeLook {
            if (gfxId <= 0) {
                throw new IllegalArgumentException("Invalid look: " + gfxId);
            }
        }
    }

    /** Ramène dans sa maison (Potion de Foyer). */
    record ReturnHome() implements UseAction {
    }

    /** Apprend un sort au niveau 1 (parchemins de sort). */
    record LearnSpell(int spellId) implements UseAction {
        public LearnSpell {
            if (spellId <= 0) {
                throw new IllegalArgumentException("Invalid spell " + spellId);
            }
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
