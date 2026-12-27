package fr.emu129.application.service.world;

import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.out.InteractiveObjectRepository;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.world.MapCell;
import fr.emu129.domain.world.MapLayout;
import fr.emu129.domain.world.Skill;

/** Ce que le décor des cartes permet de faire. */
public final class Scenery {

    private final MapRepository maps;
    private final InteractiveObjectRepository objects;

    public Scenery(MapRepository maps, InteractiveObjectRepository objects) {
        this.maps = Objects.requireNonNull(maps, "maps");
        this.objects = Objects.requireNonNull(objects, "objects");
    }

    /** La compétence, si elle s'exerce sur l'objet posé à cet endroit. */
    public Optional<Skill> skillOn(MapPosition position, int skillId) {
        Optional<Integer> type = maps.findById(position.mapId())
                .flatMap(map -> MapLayout.of(map).cell(position.cellId()))
                .filter(MapCell::hasInteractiveObject)
                .flatMap(cell -> objects.findTypeOfGraphic(cell.interactiveObject()));
        return objects.findSkill(skillId)
                .filter(skill -> type.filter(found -> found == skill.objectTypeId()).isPresent());
    }
}
