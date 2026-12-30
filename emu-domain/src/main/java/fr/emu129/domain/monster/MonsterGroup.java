package fr.emu129.domain.monster;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

import fr.emu129.domain.world.Orientation;

/**
 * Groupe de monstres posé sur une carte.
 *
 * @param actorId   identifiant négatif, propre à la carte
 * @param temporary posé par un maître du jeu : il ne vit que jusqu'au prochain rechargement de la carte (ou
 *                  redémarrage) et ne doit jamais réapparaître une fois vaincu
 * @param spawnedAt depuis quand il attend sur la carte : ses étoiles (bonus d'expérience et de butin) en
 *                  dépendent ; {@link #UNDATED} pour un groupe qui n'en gagne jamais
 * @param motionless il ne se promène jamais (épouvantail)
 */
public record MonsterGroup(int actorId, int cellId, Orientation orientation, List<Member> members,
                           boolean temporary, Instant spawnedAt, boolean motionless) {

    /** Groupe sans date d'apparition : il ne gagne jamais d'étoiles. */
    public static final Instant UNDATED = Instant.MAX;

    public MonsterGroup {
        Objects.requireNonNull(orientation, "orientation");
        Objects.requireNonNull(spawnedAt, "spawnedAt");
        members = List.copyOf(members);
        if (members.isEmpty()) {
            throw new IllegalArgumentException("A group has at least one monster");
        }
        if (actorId >= 0) {
            throw new IllegalArgumentException("Non-player actors have negative ids");
        }
    }

    /** Le total des niveaux de ses monstres, comme l'affiche le client. */
    public int level() {
        return members.stream().mapToInt(Member::level).sum();
    }

    /** Groupe libre de se promener sur la carte. */
    public MonsterGroup(int actorId, int cellId, Orientation orientation, List<Member> members, boolean temporary,
                        Instant spawnedAt) {
        this(actorId, cellId, orientation, members, temporary, spawnedAt, false);
    }

    /** Groupe sans date d'apparition (voir {@link #UNDATED}). */
    public MonsterGroup(int actorId, int cellId, Orientation orientation, List<Member> members, boolean temporary) {
        this(actorId, cellId, orientation, members, temporary, UNDATED);
    }

    /** Groupe ordinaire, issu des règles de la carte, sans date d'apparition. */
    public MonsterGroup(int actorId, int cellId, Orientation orientation, List<Member> members) {
        this(actorId, cellId, orientation, members, false);
    }

    /** Le même groupe, ailleurs sur la carte : il garde son âge, donc ses étoiles. */
    public MonsterGroup movedTo(int newCellId, Orientation newOrientation) {
        return new MonsterGroup(actorId, newCellId, newOrientation, members, temporary, spawnedAt, motionless);
    }

    /** Le même groupe sous un autre identifiant, avec son âge. */
    public MonsterGroup withActorId(int newActorId) {
        return new MonsterGroup(newActorId, cellId, orientation, members, temporary, spawnedAt, motionless);
    }

    /** Bonus en pour cent de ses étoiles à cet instant, selon {@link GroupStars#DEFAULT}. */
    public int starBonus(Instant now) {
        return GroupStars.DEFAULT.bonusOf(this, now);
    }

    /** Le même groupe, avec d'autres monstres. */
    public MonsterGroup withMembers(List<Member> newMembers) {
        return new MonsterGroup(actorId, cellId, orientation, newMembers, temporary, spawnedAt, motionless);
    }

    /** Le même groupe, apparu à ce moment-là. */
    public MonsterGroup withSpawnedAt(Instant instant) {
        return new MonsterGroup(actorId, cellId, orientation, members, temporary, instant, motionless);
    }

    /** Le même groupe, qui ne quitte plus sa cellule. */
    public MonsterGroup withoutWandering() {
        return new MonsterGroup(actorId, cellId, orientation, members, temporary, spawnedAt, true);
    }

    public record Member(MonsterTemplate monster, int level) {

        public Member {
            Objects.requireNonNull(monster, "monster");
        }
    }
}
