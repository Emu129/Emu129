package fr.emu129.application.service.world;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

import fr.emu129.application.port.in.world.ImportWorldResult;
import fr.emu129.application.port.in.world.ImportWorldUseCase;
import fr.emu129.application.port.out.ExperienceRepository;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.MonsterRepository;
import fr.emu129.application.port.out.NpcRepository;
import fr.emu129.application.port.out.TeleporterRepository;
import fr.emu129.application.port.out.WorldArchive;
import fr.emu129.application.port.out.ZaapRepository;
import fr.emu129.domain.character.ExperienceTable;

public final class ImportWorldService implements ImportWorldUseCase {

    /** Cartes enregistrées par lot, pour ne pas tout garder en mémoire. */
    static final int BATCH_SIZE = 500;

    private final WorldArchive archive;
    private final MapRepository maps;
    private final ExperienceRepository experience;
    private final TeleporterRepository teleporters;
    private final NpcRepository npcs;
    private final MonsterRepository monsters;
    private final ZaapRepository zaaps;

    public ImportWorldService(WorldArchive archive, MapRepository maps, ExperienceRepository experience,
                              TeleporterRepository teleporters, NpcRepository npcs, MonsterRepository monsters,
                              ZaapRepository zaaps) {
        this.archive = Objects.requireNonNull(archive, "archive");
        this.maps = Objects.requireNonNull(maps, "maps");
        this.experience = Objects.requireNonNull(experience, "experience");
        this.teleporters = Objects.requireNonNull(teleporters, "teleporters");
        this.npcs = Objects.requireNonNull(npcs, "npcs");
        this.monsters = Objects.requireNonNull(monsters, "monsters");
        this.zaaps = Objects.requireNonNull(zaaps, "zaaps");
    }

    /** Chaque partie du monde est importée séparément : une nouvelle version peut compléter une base existante. */
    @Override
    public ImportWorldResult importIfEmpty() {
        boolean mapsMissing = maps.count() == 0;
        boolean experienceMissing = experience.load().isEmpty();
        boolean teleportersMissing = teleporters.count() == 0;
        boolean npcsMissing = npcs.countSpawns() == 0;
        boolean monstersMissing = monsters.countMonsters() == 0;
        boolean zaapsMissing = zaaps.count() == 0;
        if (!mapsMissing && !experienceMissing && !teleportersMissing && !npcsMissing && !monstersMissing
                && !zaapsMissing) {
            return new ImportWorldResult.AlreadyImported(maps.count());
        }
        if (!archive.isAvailable()) {
            return new ImportWorldResult.SourceUnavailable(archive.description());
        }
        int levels = 0;
        if (experienceMissing) {
            ExperienceTable table = archive.readExperience();
            experience.save(table);
            levels = table.size();
        }
        int importedMaps = mapsMissing ? importInBatches(archive::readMaps, maps::saveAll) : 0;
        int importedTeleporters = teleportersMissing
                ? importInBatches(archive::readTeleporters, teleporters::saveAll)
                : 0;
        int importedNpcs = 0;
        if (npcsMissing) {
            importInBatches(archive::readNpcTemplates, npcs::saveTemplates);
            importedNpcs = importInBatches(archive::readNpcSpawns, npcs::saveSpawns);
            importInBatches(archive::readNpcQuestions, npcs::saveQuestions);
            importInBatches(archive::readNpcAnswers, npcs::saveAnswers);
        }
        int importedZaaps = zaapsMissing ? importInBatches(archive::readZaaps, zaaps::saveAll) : 0;
        int importedMonsters = 0;
        if (monstersMissing) {
            importedMonsters = importInBatches(archive::readMonsters, monsters::saveMonsters);
            importInBatches(archive::readMonsterRules, monsters::saveRules);
            importInBatches(archive::readFixedMonsterGroups, monsters::saveFixedGroups);
        }
        return new ImportWorldResult.Imported(importedMaps, levels, importedTeleporters, importedNpcs,
                importedMonsters, importedZaaps, archive.description());
    }

    private static <T> int importInBatches(Consumer<Consumer<T>> reader, Consumer<List<T>> writer) {
        List<T> batch = new ArrayList<>(BATCH_SIZE);
        int[] total = {0};
        reader.accept(item -> {
            batch.add(item);
            total[0]++;
            if (batch.size() == BATCH_SIZE) {
                writer.accept(batch);
                batch.clear();
            }
        });
        writer.accept(batch);
        return total[0];
    }
}
