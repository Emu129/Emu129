package fr.emu129.application.service.bot;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.UnaryOperator;

import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.domain.account.AccountId;
import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.alignment.Allegiance;
import fr.emu129.domain.character.CharacterDraft;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.CharacterName;
import fr.emu129.domain.character.Energy;
import fr.emu129.domain.character.Kamas;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.world.MapPosition;

/**
 * Les personnages, bots compris : un bot se lit et se modifie en mémoire, la base ne connaît que les vrais joueurs.
 */
public final class BotAwareCharacterRepository implements CharacterRepository {

    private final CharacterRepository players;
    private final BotRoster bots;

    public BotAwareCharacterRepository(CharacterRepository players, BotRoster bots) {
        this.players = Objects.requireNonNull(players, "players");
        this.bots = Objects.requireNonNull(bots, "bots");
    }

    private void update(CharacterId id, UnaryOperator<PlayerCharacter> change) {
        bots.update(id, profile -> profile.with(change.apply(profile.character())));
    }

    /** Un bot n'a pas de compte : aucun client ne peut le choisir. */
    @Override
    public List<PlayerCharacter> findByAccount(AccountId accountId) {
        return players.findByAccount(accountId);
    }

    @Override
    public Optional<PlayerCharacter> findById(CharacterId id) {
        return id.isBot() ? bots.find(id).map(BotProfile::character) : players.findById(id);
    }

    @Override
    public boolean existsByName(CharacterName name) {
        return players.existsByName(name) || bots.findByName(name.value()).isPresent();
    }

    @Override
    public Optional<PlayerCharacter> findByName(String name) {
        return players.findByName(name).or(() -> bots.findByName(name).map(BotProfile::character));
    }

    @Override
    public int countByAccount(AccountId accountId) {
        return players.countByAccount(accountId);
    }

    @Override
    public Map<AccountId, Integer> countByAccounts() {
        return players.countByAccounts();
    }

    @Override
    public PlayerCharacter add(CharacterDraft draft) {
        return players.add(draft);
    }

    @Override
    public void remove(CharacterId id) {
        if (!id.isBot()) {
            players.remove(id);
        }
    }

    @Override
    public void updatePosition(CharacterId id, MapPosition position) {
        if (id.isBot()) {
            update(id, character -> character.movedTo(position));
        } else {
            players.updatePosition(id, position);
        }
    }

    @Override
    public void updateName(CharacterId id, CharacterName name) {
        if (id.isBot()) {
            update(id, character -> character.renamed(name));
        } else {
            players.updateName(id, name);
        }
    }

    @Override
    public void updateKamas(CharacterId id, Kamas kamas) {
        if (id.isBot()) {
            update(id, character -> character.withKamas(kamas));
        } else {
            players.updateKamas(id, kamas);
        }
    }

    @Override
    public void updateProgression(PlayerCharacter character) {
        if (character.id().isBot()) {
            update(character.id(), saved -> character);
        } else {
            players.updateProgression(character);
        }
    }

    @Override
    public void updateLifeLost(CharacterId id, int lifeLost) {
        if (id.isBot()) {
            update(id, character -> character.withLifeLost(lifeLost));
        } else {
            players.updateLifeLost(id, lifeLost);
        }
    }

    @Override
    public void updateEnergy(CharacterId id, Energy energy) {
        if (id.isBot()) {
            update(id, character -> character.withEnergy(energy));
        } else {
            players.updateEnergy(id, energy);
        }
    }

    /** Un bot reste neutre : ni guerre, ni classement d'alignement. */
    @Override
    public void updateAllegiance(CharacterId id, Allegiance allegiance) {
        if (!id.isBot()) {
            players.updateAllegiance(id, allegiance);
        }
    }

    @Override
    public Optional<Instant> findAlignmentChange(CharacterId id) {
        return id.isBot() ? Optional.empty() : players.findAlignmentChange(id);
    }

    @Override
    public void updateAlignmentChange(CharacterId id, Instant when) {
        if (!id.isBot()) {
            players.updateAlignmentChange(id, when);
        }
    }

    @Override
    public int countByAlignment(Alignment alignment) {
        return players.countByAlignment(alignment);
    }

    @Override
    public Optional<Instant> findRestStart(CharacterId id) {
        return id.isBot() ? Optional.empty() : players.findRestStart(id);
    }

    @Override
    public void updateRestStart(CharacterId id, Optional<Instant> since) {
        if (!id.isBot()) {
            players.updateRestStart(id, since);
        }
    }

    @Override
    public Optional<MapPosition> findSavePoint(CharacterId id) {
        return id.isBot() ? Optional.empty() : players.findSavePoint(id);
    }

    @Override
    public void updateSavePoint(CharacterId id, MapPosition position) {
        if (!id.isBot()) {
            players.updateSavePoint(id, position);
        }
    }

    /** Il garde le niveau qu'on lui a donné. */
    @Override
    public boolean isExperienceLocked(CharacterId id) {
        return id.isBot() || players.isExperienceLocked(id);
    }

    @Override
    public void updateExperienceLock(CharacterId id, boolean locked) {
        if (!id.isBot()) {
            players.updateExperienceLock(id, locked);
        }
    }
}
