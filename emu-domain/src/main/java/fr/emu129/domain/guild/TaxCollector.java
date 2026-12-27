package fr.emu129.domain.guild;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.MapPosition;

/**
 * Un percepteur posé sur une carte. Ses objets sont gardés à part.
 *
 * @param ownerId    le membre qui l'a posé
 * @param ownerName  son nom ce jour-là : il peut avoir disparu depuis
 * @param experience expérience récoltée, pour la guilde
 * @param kamas      kamas récoltés
 */
public record TaxCollector(TaxCollectorId id, GuildId guildId, TaxCollectorName name, CharacterId ownerId,
                           String ownerName, MapPosition position, Instant hiredAt, long experience, long kamas) {

    public static final int GFX = 6000;
    /** Un percepteur a cent points de vie par niveau de la guilde. */
    public static final int LIFE_PER_LEVEL = 100;
    /** Il ne garde qu'une part de l'expérience que rapporterait le combat. */
    private static final int EXPERIENCE_DIVISOR = 10;
    private static final Duration REST_PER_LEVEL = Duration.ofMinutes(10);

    public TaxCollector {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(guildId, "guildId");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(ownerId, "ownerId");
        Objects.requireNonNull(ownerName, "ownerName");
        Objects.requireNonNull(position, "position");
        Objects.requireNonNull(hiredAt, "hiredAt");
        if (experience < 0 || kamas < 0) {
            throw new IllegalArgumentException("Invalid gains of tax collector " + id);
        }
    }

    /** Ce qu'il retient de l'expérience d'un combat. */
    public static long experienceKeptOf(long experience) {
        return experience / EXPERIENCE_DIVISOR;
    }

    /** Temps sans percepteur sur une carte après le départ de celui d'une guilde de ce niveau. */
    public static Duration restAfter(int guildLevel) {
        return REST_PER_LEVEL.multipliedBy(guildLevel);
    }

    /** Ce membre a le droit de relever sa collecte. */
    public boolean canBeCollectedBy(GuildMember member) {
        return member.can(GuildRight.COLLECT)
                || member.id().equals(ownerId) && member.can(GuildRight.COLLECT_OWN);
    }
}
