package fr.emu129.network.game;

import java.util.Objects;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import fr.emu129.application.port.in.character.SpellBoostResult;
import fr.emu129.network.transport.MessageSink;
import fr.emu129.protocol.incoming.GameRequest;
import fr.emu129.protocol.outgoing.CharacterResponse;

/** Les caractéristiques, l'expérience et les sorts du personnage. */
final class ProgressionHandler implements RequestHandler {

    private static final Logger LOGGER = LoggerFactory.getLogger(ProgressionHandler.class);

    private final MessageSink sink;
    private final GameUseCases useCases;
    private final ActivePlayer player;

    ProgressionHandler(MessageSink sink, GameUseCases useCases, ActivePlayer player) {
        this.sink = Objects.requireNonNull(sink, "sink");
        this.useCases = Objects.requireNonNull(useCases, "useCases");
        this.player = Objects.requireNonNull(player, "player");
    }

    @Override
    public boolean handle(GameRequest request) {
        switch (request) {
            case GameRequest.CharacteristicBoost boost -> boostCharacteristic(boost);
            case GameRequest.ExperienceLock lock -> lockExperience(lock.locked());
            case GameRequest.SpellBoost boost -> boostSpell(boost.spellId());
            case GameRequest.SpellMove move -> {
                if (player.inGame()) {
                    useCases.progressCharacter().moveSpell(player.id(), move.spellId(), move.position());
                }
            }
            case GameRequest.SpellRemoval removal -> {
                if (player.inGame() && useCases.progressCharacter().removeSpellFromBar(player.id(), removal.position())) {
                    sink.send(new CharacterResponse.SpellRemoved(removal.position()));
                }
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    private void boostCharacteristic(GameRequest.CharacteristicBoost boost) {
        if (!player.inGame()) {
            return;
        }
        InGameMapper.characteristic(boost.characteristicId()).ifPresentOrElse(
                characteristic -> {
                    if (boost.times().isPresent()) {
                        useCases.progressCharacter().boostCharacteristic(player.id(), characteristic,
                                boost.times().getAsInt());
                    } else {
                        useCases.progressCharacter().boostCharacteristic(player.id(), characteristic);
                    }
                },
                () -> LOGGER.debug("Unknown characteristic {} boosted by {}", boost.characteristicId(),
                        player.name().value()));
    }

    private void lockExperience(boolean locked) {
        if (!player.inGame()) {
            return;
        }
        useCases.progressCharacter().lockExperience(player.id(), locked);
        sink.send(new CharacterResponse.ExperienceLock(locked));
    }

    private void boostSpell(int spellId) {
        if (!player.inGame()) {
            return;
        }
        switch (useCases.progressCharacter().boostSpell(player.id(), spellId)) {
            case SpellBoostResult.Boosted boosted ->
                    sink.send(new CharacterResponse.SpellBoosted(boosted.spellId(), boosted.level()));
            case SpellBoostResult.Refused refused -> {
                LOGGER.debug("Spell boost of {} refused: {}", player.name().value(), refused.reason());
                sink.send(new CharacterResponse.SpellBoostRefused());
            }
        }
    }
}
