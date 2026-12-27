package fr.emu129.application.port.in.guild;

import java.util.List;
import java.util.Optional;

import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.guild.GuildIdentity;
import fr.emu129.domain.guild.TaxCollector;

/** Les percepteurs de guilde : les poser, relever leur collecte, les attaquer et les défendre. */
public interface TaxCollectorUseCase {

    /** @param minutes temps de repos qui reste, pour {@link Outcome#RESTING} */
    record Hiring(Outcome outcome, long minutes) {

        public enum Outcome {
            HIRED,
            /** Pas de guilde, pas le droit, ou joueur occupé. */
            NOT_ALLOWED,
            /** La guilde n'a pas assez de membres. */
            GUILD_TOO_SMALL,
            MAXIMUM_REACHED,
            /** Un percepteur, d'une guilde ou d'une autre, est déjà sur la carte. */
            MAP_TAKEN,
            /** La guilde en a déjà un dans cette zone. */
            AREA_TAKEN,
            /** Un percepteur vient de quitter la carte. */
            RESTING,
            /** On ne peut pas s'y battre. */
            FORBIDDEN_MAP,
            TOO_EXPENSIVE
        }
    }

    enum Removal {
        REMOVED,
        NOT_ALLOWED,
        /** Il est à une autre guilde. */
        NOT_YOURS,
        /** Il combat, un joueur relève sa collecte, ou il n'est plus là. */
        BUSY
    }

    enum Attack {
        STARTED,
        /** Un joueur relève sa collecte. */
        BEING_COLLECTED,
        REFUSED
    }

    enum Defence {
        ENROLLED,
        /** Le joueur combat ou défend déjà un autre percepteur. */
        BUSY,
        REFUSED
    }

    /** Les percepteurs de la guilde d'un joueur. */
    record Roster(TaxCollectorCount count, List<TaxCollectorSheet> collectors) {
        public Roster {
            collectors = List.copyOf(collectors);
        }
    }

    /** Un percepteur tel que le voient les joueurs de sa carte. */
    record Appearance(TaxCollector collector, GuildIdentity guild, int level) {
    }

    /** Ce qu'il dit à qui lui parle. */
    record Presentation(String guildName, int pods, int prospecting, int wisdom, int taxCollectors) {
    }

    /** Pose un percepteur de sa guilde là où il se trouve. */
    Hiring hire(CharacterId characterId);

    /** Retire un percepteur de sa guilde ; ce qu'il gardait va à celui qui le retire, son expérience à la guilde. */
    Removal remove(CharacterId characterId, long actorId);

    /** Ouvre l'onglet des percepteurs, tenu à jour jusqu'à {@link #stopWatching} ; vide sans guilde assez grande. */
    Optional<Roster> watch(CharacterId characterId);

    void stopWatching(CharacterId characterId);

    /** Celui de la carte du joueur, sauf s'il combat. */
    List<Appearance> collectorsAround(CharacterId characterId);

    /** Vide si cet acteur n'est pas un percepteur de sa carte. */
    Optional<Presentation> talkTo(CharacterId characterId, long actorId);

    /** Ouvre la récolte de ce percepteur ; vide s'il n'en a pas le droit ou si l'un des deux est occupé. */
    Optional<TaxCollectorGoods> collect(CharacterId characterId, long actorId);

    /** @return faux s'il ne relève pas de collecte */
    boolean withdrawItem(CharacterId characterId, long itemId, int quantity);

    /** @return faux s'il ne relève pas de collecte */
    boolean withdrawKamas(CharacterId characterId, long amount);

    /**
     * Referme la récolte. S'il a pris quelque chose, ou si elle est vide, le percepteur s'en va.
     *
     * @return faux s'il ne relevait pas de collecte
     */
    boolean closeCollection(CharacterId characterId);

    Attack attack(CharacterId characterId, long actorId);

    /** @param replaced le défenseur dont il veut la place ; vide pour une place libre */
    Defence defend(CharacterId characterId, long collectorId, Optional<CharacterId> replaced);

    /** Il ne va plus défendre de percepteur. */
    void stopDefending(CharacterId characterId);

    /** Il quitte le jeu : sa collecte se termine, il ne défendra plus personne. */
    void leaveGame(CharacterId characterId);
}
