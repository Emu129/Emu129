package fr.emu129.infrastructure.persistence;

import java.util.List;
import java.util.Objects;

import org.springframework.jdbc.core.simple.JdbcClient;

import fr.emu129.application.port.out.CharacterJobRepository;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.job.CharacterJob;
import fr.emu129.domain.job.JobOptions;

/** Métiers des personnages, dans la sauvegarde. SQL identique sur SQLite et PostgreSQL. */
public final class JdbcCharacterJobRepository implements CharacterJobRepository {

    private final JdbcClient jdbc;

    public JdbcCharacterJobRepository(JdbcClient jdbc) {
        this.jdbc = Objects.requireNonNull(jdbc, "jdbc");
    }

    @Override
    public List<CharacterJob> load(CharacterId characterId) {
        return jdbc.sql("""
                        SELECT job_id, level, experience, options, min_slots FROM character_jobs
                        WHERE character_id = ? ORDER BY position""")
                .param(characterId.value())
                .query((row, rowNumber) -> new CharacterJob(row.getInt("job_id"), row.getInt("level"),
                        row.getLong("experience"), new JobOptions(row.getInt("options"), row.getInt("min_slots"))))
                .list();
    }

    @Override
    public void save(CharacterId characterId, CharacterJob job) {
        int updated = jdbc.sql("""
                        UPDATE character_jobs SET level = ?, experience = ?, options = ?, min_slots = ?
                        WHERE character_id = ? AND job_id = ?""")
                .params(job.level(), job.experience(), job.options().conditions(), job.options().minSlots(),
                        characterId.value(), job.jobId())
                .update();
        if (updated == 0) {
            jdbc.sql("""
                            INSERT INTO character_jobs (character_id, job_id, position, level, experience, options,
                                min_slots)
                            SELECT ?, ?, COALESCE(MAX(position) + 1, 0), ?, ?, ?, ?
                            FROM character_jobs WHERE character_id = ?""")
                    .params(characterId.value(), job.jobId(), job.level(), job.experience(),
                            job.options().conditions(), job.options().minSlots(), characterId.value())
                    .update();
        }
    }

    @Override
    public boolean forget(CharacterId characterId, int jobId) {
        return jdbc.sql("DELETE FROM character_jobs WHERE character_id = ? AND job_id = ?")
                .params(characterId.value(), jobId)
                .update() > 0;
    }
}
