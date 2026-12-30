package fr.emu129.application.service.bot;

import java.util.List;
import java.util.Objects;

import fr.emu129.application.port.out.CharacterJobRepository;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.job.CharacterJob;

/** Les métiers exercés, bots compris. */
public final class BotAwareCharacterJobRepository implements CharacterJobRepository {

    private final CharacterJobRepository players;
    private final BotRoster bots;

    public BotAwareCharacterJobRepository(CharacterJobRepository players, BotRoster bots) {
        this.players = Objects.requireNonNull(players, "players");
        this.bots = Objects.requireNonNull(bots, "bots");
    }

    @Override
    public List<CharacterJob> load(CharacterId characterId) {
        return characterId.isBot() ? bots.find(characterId).map(bot -> bot.jobs().all()).orElse(List.of())
                : players.load(characterId);
    }

    @Override
    public void save(CharacterId characterId, CharacterJob job) {
        if (characterId.isBot()) {
            bots.practise(characterId, job);
        } else {
            players.save(characterId, job);
        }
    }

    /** Un bot garde ses métiers. */
    @Override
    public boolean forget(CharacterId characterId, int jobId) {
        return !characterId.isBot() && players.forget(characterId, jobId);
    }
}
