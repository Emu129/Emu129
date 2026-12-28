package fr.emu129.application.port.in.mount;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.out.ParkSign;
import fr.emu129.application.port.out.ParkedMount;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.mount.MountPark;

/**
 * Les enclos que possèdent les guildes : les acheter, les vendre, les rejoindre. Ce qui change est envoyé par la
 * connexion de chacun, y compris à celui qui a agi.
 */
public interface GuildParkUseCase {

    /** Il entre en jeu : on lui apprend si un enclos de sa guilde a été vendu pendant son absence. */
    void welcome(CharacterId characterId);

    /** Ce qu'on lit à la barrière de l'enclos de sa carte ; vide sans enclos. */
    Optional<ParkSign> signHere(CharacterId characterId);

    /** Vrai si cette compétence de la barrière achète, vend ou change le prix de l'enclos. */
    boolean handles(int skillId);

    /** Se sert de la barrière de l'enclos de sa carte. */
    void use(CharacterId characterId, int skillId);

    /** Achète pour sa guilde l'enclos dont la fenêtre de vente est ouverte, au prix qu'il a lu. */
    void buy(CharacterId characterId, long price);

    /** Met en vente l'enclos dont la fenêtre est ouverte, ou change son prix ; 0 le retire de la vente. */
    void setPrice(CharacterId characterId, long price);

    void closeSaleWindow(CharacterId characterId);

    /** Les enclos de sa guilde, pour la fenêtre de guilde. */
    List<GuildPark> parksOf(CharacterId characterId);

    /** Rejoint un enclos de sa guilde en buvant une Potion d'enclos de Guilde. */
    void travel(CharacterId characterId, int mapId);

    void leaveGame(CharacterId characterId);

    /**
     * Un enclos de sa guilde.
     *
     * @param mounts      les dragodindes qui y sont en liberté
     * @param laidObjects nombre d'objets d'élevage posés
     */
    record GuildPark(MountPark park, List<ParkedMount> mounts, int laidObjects) {
        public GuildPark {
            Objects.requireNonNull(park, "park");
            mounts = List.copyOf(mounts);
        }
    }
}
