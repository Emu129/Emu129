package fr.emu129.application.service.world;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import fr.emu129.application.port.in.world.ImportWorldResult;
import fr.emu129.application.port.in.world.ImportWorldUseCase;
import fr.emu129.application.port.out.ExperienceRepository;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.WorldArchive;
import fr.emu129.domain.character.ExperienceTable;
import fr.emu129.domain.world.GameMap;

public final class ImportWorldService implements ImportWorldUseCase {

    /** Cartes enregistrées par lot, pour ne pas tout garder en mémoire. */
    static final int BATCH_SIZE = 500;

    private final WorldArchive archive;
    private final MapRepository maps;
    private final ExperienceRepository experience;

    public ImportWorldService(WorldArchive archive, MapRepository maps, ExperienceRepository experience) {
        this.archive = Objects.requireNonNull(archive, "archive");
        this.maps = Objects.requireNonNull(maps, "maps");
        this.experience = Objects.requireNonNull(experience, "experience");
    }

    @Override
    public ImportWorldResult importIfEmpty() {
        int existing = maps.count();
        if (existing > 0) {
            return new ImportWorldResult.AlreadyImported(existing);
        }
        if (!archive.isAvailable()) {
            return new ImportWorldResult.SourceUnavailable(archive.description());
        }
        ExperienceTable table = archive.readExperience();
        experience.save(table);

        List<GameMap> batch = new ArrayList<>(BATCH_SIZE);
        archive.readMaps(map -> {
            batch.add(map);
            if (batch.size() == BATCH_SIZE) {
                maps.saveAll(batch);
                batch.clear();
            }
        });
        maps.saveAll(batch);
        return new ImportWorldResult.Imported(maps.count(), table.size(), archive.description());
    }
}
