package fr.emu129.application.service.character;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

import fr.emu129.application.port.in.character.ProgressCharacterUseCase;
import fr.emu129.application.port.in.character.SpellBoostResult;
import fr.emu129.application.port.out.CharacterNotification;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.Characteristic;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.SpellTemplate;
import fr.emu129.domain.character.Spellbook;

public final class ProgressCharacterService implements ProgressCharacterUseCase {

    private final PresenceRegistry presence;
    private final Spellbooks spellbooks;
    private final Progressions progressions;

    public ProgressCharacterService(PresenceRegistry presence, Spellbooks spellbooks, Progressions progressions) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.spellbooks = Objects.requireNonNull(spellbooks, "spellbooks");
        this.progressions = Objects.requireNonNull(progressions, "progressions");
    }

    @Override
    public boolean boostCharacteristic(CharacterId characterId, Characteristic characteristic) {
        return boost(characterId, character -> character.boost(characteristic,
                spellbooks.progressionOf(character).costs()));
    }

    @Override
    public boolean boostCharacteristic(CharacterId characterId, Characteristic characteristic, int times) {
        return boost(characterId, character -> character.boost(characteristic,
                spellbooks.progressionOf(character).costs(), times));
    }

    @Override
    public boolean isExperienceLocked(CharacterId characterId) {
        return progressions.isExperienceLocked(characterId);
    }

    @Override
    public void lockExperience(CharacterId characterId, boolean locked) {
        progressions.lockExperience(characterId, locked);
    }

    private boolean boost(CharacterId characterId, Function<PlayerCharacter, Optional<PlayerCharacter>> spending) {
        Optional<PlayerCharacter> boosted = presence.find(characterId).map(OnlinePlayer::character)
                .flatMap(spending);
        boosted.ifPresent(progressions::save);
        progressions.showSheet(characterId);
        return boosted.isPresent();
    }

    @Override
    public SpellBoostResult boostSpell(CharacterId characterId, int spellId) {
        Optional<PlayerCharacter> found = presence.find(characterId).map(OnlinePlayer::character);
        if (found.isEmpty()) {
            return new SpellBoostResult.Refused("not in game");
        }
        PlayerCharacter character = found.get();
        Optional<SpellTemplate> spell = spellbooks.progressionOf(character).spell(spellId);
        if (spell.isEmpty()) {
            return new SpellBoostResult.Refused("not a spell of the breed");
        }
        return switch (spellbooks.load(characterId).boost(spell.get(), character.level(),
                character.progress().spellPoints())) {
            case Spellbook.SpellBoost.Boosted boosted -> {
                spellbooks.save(characterId, boosted.spellbook());
                progressions.save(character.spendingSpellPoints(boosted.cost()));
                progressions.showSheet(characterId);
                yield new SpellBoostResult.Boosted(spellId, boosted.slot().level());
            }
            case Spellbook.SpellBoost.Refused refused -> new SpellBoostResult.Refused(refused.reason().name());
        };
    }

    @Override
    public void moveSpell(CharacterId characterId, int spellId, int position) {
        if (presence.find(characterId).isPresent()) {
            spellbooks.load(characterId).moveTo(spellId, position)
                    .ifPresent(moved -> saveBar(characterId, moved));
        }
    }

    @Override
    public boolean removeSpellFromBar(CharacterId characterId, int position) {
        Optional<Spellbook> cleared = presence.find(characterId)
                .filter(player -> !spellbooks.isIncarnated(characterId))
                .flatMap(player -> spellbooks.load(characterId).clearPosition(position));
        cleared.ifPresent(spellbook -> saveBar(characterId, spellbook));
        return cleared.isPresent();
    }

    /** Le client a déjà changé sa barre : il ne reçoit la sienne que si elle a dû être corrigée. */
    private void saveBar(CharacterId characterId, Spellbook changed) {
        Spellbook kept = spellbooks.save(characterId, changed);
        if (!kept.equals(changed)) {
            presence.find(characterId).ifPresent(player -> player.connection()
                    .notify(new CharacterNotification.SpellsChanged(spellbooks.shown(characterId, kept))));
        }
    }
}
