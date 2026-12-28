package fr.emu129.domain.prison;

import java.util.Objects;

import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.character.MapPosition;

/**
 * La prison d'une cité, où elle enferme ses ennemis.
 *
 * @param cell               où se retrouve un nouveau prisonnier
 * @param guardNpcId         modèle du gardien, à qui l'on demande sa sortie
 * @param hopelessQuestionId ce que dit le gardien à celui que seul un compatriote peut délivrer
 */
public record Prison(Alignment city, MapPosition cell, int guardNpcId, int hopelessQuestionId) {

    public Prison {
        Objects.requireNonNull(city, "city");
        Objects.requireNonNull(cell, "cell");
        if (!city.isCity()) {
            throw new IllegalArgumentException("No prison for " + city);
        }
    }

    public boolean isOn(int mapId) {
        return cell.mapId() == mapId;
    }
}
