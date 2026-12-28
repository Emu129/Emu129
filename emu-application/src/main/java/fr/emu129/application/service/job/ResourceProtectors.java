package fr.emu129.application.service.job;

import java.util.Objects;
import java.util.OptionalInt;
import java.util.function.BiConsumer;
import java.util.random.RandomGenerator;

import fr.emu129.application.port.out.JobCatalog;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.monster.SummonedMonster;

/**
 * Les protecteurs de ressources : une récolte réveille parfois celui de la ressource, qui attaque le récolteur.
 *
 * <p>Il laisse tranquilles les métiers de moins de trente niveaux, et son niveau suit celui du personnage : 10 avant
 * le niveau 40, puis dix de plus tous les quarante niveaux, jusqu'à 50.
 */
public final class ResourceProtectors {

    /** Niveau de métier à partir duquel les protecteurs s'en prennent au récolteur. */
    static final int MIN_JOB_LEVEL = 30;
    private static final int LEVELS_PER_GRADE = 40;
    private static final int STRONGEST_GRADE = 5;
    private static final double PERCENT = 100;

    private final JobCatalog catalog;
    private final BiConsumer<CharacterId, SummonedMonster> ambush;
    private final RandomGenerator random;
    private final double chance;

    /**
     * @param ambush lance le combat du monstre contre le joueur
     * @param chance chances sur cent qu'une récolte réveille un protecteur ; 0 : jamais
     */
    public ResourceProtectors(JobCatalog catalog, BiConsumer<CharacterId, SummonedMonster> ambush,
                              RandomGenerator random, double chance) {
        this.catalog = Objects.requireNonNull(catalog, "catalog");
        this.ambush = Objects.requireNonNull(ambush, "ambush");
        this.random = Objects.requireNonNull(random, "random");
        this.chance = chance;
    }

    /** Le joueur vient de récolter cette ressource : son protecteur l'attaque peut-être. */
    public void harvested(OnlinePlayer player, int resourceId, int jobLevel) {
        OptionalInt protector = catalog.protectorOf(resourceId);
        if (protector.isEmpty() || jobLevel < MIN_JOB_LEVEL || random.nextDouble() * PERCENT >= chance) {
            return;
        }
        int grade = Math.min(STRONGEST_GRADE, player.character().level().value() / LEVELS_PER_GRADE + 1);
        ambush.accept(player.character().id(), new SummonedMonster(protector.getAsInt(), grade));
    }
}
