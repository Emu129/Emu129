package fr.emu129.application.service.bot;

import java.util.List;
import java.util.Objects;

import fr.emu129.application.port.out.CharacterQuestRepository;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.quest.QuestProgress;

/** Les quêtes de chacun, celles des bots à part. */
public final class BotAwareCharacterQuestRepository implements CharacterQuestRepository {

    private final CharacterQuestRepository players;
    private final CharacterQuestRepository bots;

    public BotAwareCharacterQuestRepository(CharacterQuestRepository players, CharacterQuestRepository bots) {
        this.players = Objects.requireNonNull(players, "players");
        this.bots = Objects.requireNonNull(bots, "bots");
    }

    @Override
    public List<QuestProgress> load(CharacterId characterId) {
        return of(characterId).load(characterId);
    }

    @Override
    public void save(CharacterId characterId, QuestProgress progress) {
        of(characterId).save(characterId, progress);
    }

    @Override
    public boolean forget(CharacterId characterId, int questId) {
        return of(characterId).forget(characterId, questId);
    }

    private CharacterQuestRepository of(CharacterId characterId) {
        return characterId.isBot() ? bots : players;
    }
}
