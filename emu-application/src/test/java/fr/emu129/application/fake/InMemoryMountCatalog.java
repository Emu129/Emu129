package fr.emu129.application.fake;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import fr.emu129.application.port.out.MountCatalog;
import fr.emu129.domain.character.ExperienceTable;
import fr.emu129.domain.mount.BreedingItem;
import fr.emu129.domain.mount.MountCrossings;
import fr.emu129.domain.mount.MountModel;
import fr.emu129.domain.mount.MountPark;

public final class InMemoryMountCatalog implements MountCatalog {

    private final Map<Integer, MountModel> models = new HashMap<>();
    private final Map<Integer, MountPark> parks = new HashMap<>();
    private final Map<Integer, BreedingItem> breedingItems = new HashMap<>();
    private final ExperienceTable experience;
    private MountCrossings crossings = MountCrossings.NONE;

    /** Expérience des montures : 100 par niveau. */
    public InMemoryMountCatalog() {
        Map<Integer, Long> floors = new HashMap<>();
        for (int level = 1; level <= 100; level++) {
            floors.put(level, (level - 1) * 100L);
        }
        experience = ExperienceTable.of(floors);
    }

    public InMemoryMountCatalog with(MountModel model) {
        models.put(model.id(), model);
        return this;
    }

    public InMemoryMountCatalog with(MountPark park) {
        parks.put(park.mapId(), park);
        return this;
    }

    public InMemoryMountCatalog with(BreedingItem item) {
        breedingItems.put(item.templateId(), item);
        return this;
    }

    @Override
    public Optional<MountModel> findModel(int modelId) {
        return Optional.ofNullable(models.get(modelId));
    }

    @Override
    public Optional<MountModel> findModelByCertificate(int templateId) {
        return models.values().stream().filter(model -> model.certificateTemplateId() == templateId).findFirst();
    }

    @Override
    public Optional<MountPark> findPark(int mapId) {
        return Optional.ofNullable(parks.get(mapId));
    }

    @Override
    public Collection<MountPark> parks() {
        return List.copyOf(parks.values());
    }

    @Override
    public Optional<BreedingItem> findBreedingItem(int templateId) {
        return Optional.ofNullable(breedingItems.get(templateId));
    }

    public InMemoryMountCatalog with(MountCrossings crossed) {
        crossings = crossed;
        return this;
    }

    @Override
    public MountCrossings crossings() {
        return crossings;
    }

    @Override
    public ExperienceTable experience() {
        return experience;
    }
}
