package fr.emu129.application.service.bot;

import java.util.Objects;

import fr.emu129.application.port.out.SpellbookRepository;
import fr.emu129.domain.bot.BotProfile;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.Spellbook;

/** Les sorts connus, bots compris. */
public final class BotAwareSpellbookRepository implements SpellbookRepository {

    private final SpellbookRepository players;
    private final BotRoster bots;

    public BotAwareSpellbookRepository(SpellbookRepository players, BotRoster bots) {
        this.players = Objects.requireNonNull(players, "players");
        this.bots = Objects.requireNonNull(bots, "bots");
    }

    @Override
    public Spellbook load(CharacterId owner) {
        return owner.isBot() ? bots.find(owner).map(BotProfile::spellbook).orElse(Spellbook.EMPTY)
                : players.load(owner);
    }

    @Override
    public void save(CharacterId owner, Spellbook spellbook) {
        if (owner.isBot()) {
            bots.teach(owner, spellbook);
        } else {
            players.save(owner, spellbook);
        }
    }
}
