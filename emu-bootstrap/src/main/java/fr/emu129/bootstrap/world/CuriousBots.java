package fr.emu129.bootstrap.world;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.in.npc.DialogStep;
import fr.emu129.application.port.in.npc.TalkToNpcUseCase;
import fr.emu129.application.port.in.world.UseZaapUseCase;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.port.out.ZaapRepository;
import fr.emu129.application.service.bot.BotInspector;
import fr.emu129.application.service.game.MapPopulations;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.npc.Npc;

/** Les bots parlent aux PNJ et ouvrent les zaaps par les services des joueurs, puis s'en vont sans rien choisir. */
public final class CuriousBots implements BotInspector {

    private final PresenceRegistry presence;
    private final MapRepository maps;
    private final MapPopulations populations;
    private final ZaapRepository zaaps;
    private final TalkToNpcUseCase dialogs;
    private final UseZaapUseCase travels;

    public CuriousBots(PresenceRegistry presence, MapRepository maps, MapPopulations populations, ZaapRepository zaaps,
                       TalkToNpcUseCase dialogs, UseZaapUseCase travels) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.maps = Objects.requireNonNull(maps, "maps");
        this.populations = Objects.requireNonNull(populations, "populations");
        this.zaaps = Objects.requireNonNull(zaaps, "zaaps");
        this.dialogs = Objects.requireNonNull(dialogs, "dialogs");
        this.travels = Objects.requireNonNull(travels, "travels");
    }

    @Override
    public List<Finding> inspect(CharacterId bot) {
        List<Finding> findings = new ArrayList<>();
        presence.find(bot).map(OnlinePlayer::mapId).flatMap(maps::findById).ifPresent(map -> {
            // Un PNJ muet dans la base est un choix, pas une panne.
            populations.of(map).npcs().stream().filter(npc -> npc.template().talks())
                    .forEach(npc -> findings.add(talk(bot, npc)));
            zaaps.findOnMap(map.id()).ifPresent(zaap -> findings.add(open(bot, map.id())));
        });
        return findings;
    }

    private Finding talk(CharacterId bot, Npc npc) {
        String subject = "npc:" + npc.template().id();
        String name = npc.template().name() + " (PNJ " + npc.template().id() + ")";
        try {
            Optional<String> silence = switch (dialogs.startDialog(bot, npc.actorId())) {
                case DialogStep.Refused refused -> Optional.of(refused.reason());
                case DialogStep.Ended _ -> Optional.of("le dialogue se ferme aussitôt");
                default -> Optional.empty();
            };
            return new Finding(subject, name, silence.isEmpty(), silence.orElse("a répondu"));
        } catch (RuntimeException failure) {
            return new Finding(subject, name, false, failure.toString());
        } finally {
            dialogs.leaveDialog(bot);
        }
    }

    private Finding open(CharacterId bot, int mapId) {
        boolean opened = travels.open(bot) instanceof UseZaapUseCase.Opened;
        return new Finding("zaap:" + mapId, "Zaap", opened, opened ? "a répondu" : "la liste ne s'ouvre pas");
    }
}
