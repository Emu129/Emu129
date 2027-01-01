package fr.emu129.application.service.bot;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

import fr.emu129.application.port.out.CharacterRepository;
import fr.emu129.application.port.out.DungeonRepository;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.port.out.TeleporterRepository;
import fr.emu129.application.port.out.ZaapRepository;
import fr.emu129.application.service.game.MapPopulations;
import fr.emu129.domain.bot.BotTower;

/**
 * Le monde où vivent les bots : ses cartes, leurs passages, et ceux qui s'y trouvent.
 *
 * @param tower celle que le module de gameplay leur ouvre ; vide s'il n'y en a pas
 */
public record BotWorld(PresenceRegistry presence, MapRepository maps, TeleporterRepository teleporters,
                       ZaapRepository zaaps, DungeonRepository dungeons, MapPopulations populations,
                       CharacterRepository characters, Supplier<Optional<BotTower>> tower) {

    public BotWorld {
        Objects.requireNonNull(presence, "presence");
        Objects.requireNonNull(maps, "maps");
        Objects.requireNonNull(teleporters, "teleporters");
        Objects.requireNonNull(zaaps, "zaaps");
        Objects.requireNonNull(dungeons, "dungeons");
        Objects.requireNonNull(populations, "populations");
        Objects.requireNonNull(characters, "characters");
        Objects.requireNonNull(tower, "tower");
    }
}
