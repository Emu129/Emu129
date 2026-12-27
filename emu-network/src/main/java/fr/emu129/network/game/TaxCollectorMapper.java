package fr.emu129.network.game;

import java.util.ArrayList;
import java.util.List;

import fr.emu129.application.port.in.guild.TaxCollectorCount;
import fr.emu129.application.port.in.guild.TaxCollectorSheet;
import fr.emu129.application.port.in.guild.TaxCollectorUseCase;
import fr.emu129.application.port.out.GuildEvent;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.guild.GuildIdentity;
import fr.emu129.domain.guild.TaxCollector;
import fr.emu129.domain.guild.TaxCollectorId;
import fr.emu129.domain.guild.TaxCollectorName;
import fr.emu129.domain.world.Orientation;
import fr.emu129.protocol.outgoing.GuildResponse;
import fr.emu129.protocol.outgoing.ServerMessage;
import fr.emu129.protocol.outgoing.TaxCollectorView;

/** Traduit les percepteurs du domaine en messages du protocole. */
final class TaxCollectorMapper {

    static final int SCALE = 100;

    private TaxCollectorMapper() {
    }

    static TaxCollectorView toActor(TaxCollector collector, GuildIdentity guild, int level) {
        return new TaxCollectorView(collector.position().cellId(), Orientation.SOUTH_EAST.id(),
                collector.id().actorId(), collector.name().encoded(), TaxCollector.GFX, SCALE, level,
                GuildMapper.toBadge(guild));
    }

    /** La liste entière, puis qui se bat pour ou contre chaque percepteur attaqué. */
    static List<ServerMessage> toRoster(TaxCollectorUseCase.Roster roster) {
        return listed(roster.count(), roster.collectors());
    }

    static List<ServerMessage> listed(TaxCollectorCount count, List<TaxCollectorSheet> sheets) {
        List<ServerMessage> messages = new ArrayList<>();
        messages.add(new GuildResponse.TaxCollectors(toCount(count), sheets.stream()
                .map(TaxCollectorMapper::toView).toList()));
        for (TaxCollectorSheet sheet : sheets) {
            sheet.defenders().forEach(defender -> messages.add(toDefender(sheet.collector().id(), defender)));
            sheet.attackers().forEach(attacker -> messages.add(toAttacker(sheet.collector().id(), attacker)));
        }
        return messages;
    }

    static GuildResponse.TaxCollectorCount toCount(TaxCollectorCount count) {
        return new GuildResponse.TaxCollectorCount(count.hired(), count.maximum(), count.hireCost());
    }

    private static GuildResponse.TaxCollectorView toView(TaxCollectorSheet sheet) {
        TaxCollector collector = sheet.collector();
        return new GuildResponse.TaxCollectorView(collector.id().value(), collector.name().encoded(),
                collector.ownerName(), collector.ownerId().value(), collector.hiredAt().toEpochMilli(),
                collector.position().mapId(),
                switch (sheet.state()) {
                    case COLLECTING -> 0;
                    case ATTACKED -> 1;
                    case FIGHTING -> 2;
                }, sheet.remaining().toMillis(), sheet.recruitment().toMillis(), sheet.maxDefenders());
    }

    static GuildResponse toDefender(TaxCollectorId id, TaxCollectorSheet.Defender defender) {
        PlayerCharacter character = defender.character();
        return new GuildResponse.DefenderEnrolled(id.value(), character.id().value(), character.name().value(),
                character.skin(), character.level().value(), InGameMapper.rgb(character.colors().primary()),
                InGameMapper.rgb(character.colors().secondary()), InGameMapper.rgb(character.colors().tertiary()),
                defender.priority());
    }

    static GuildResponse toAttacker(TaxCollectorId id, PlayerCharacter attacker) {
        return new GuildResponse.AttackerJoined(id.value(), attacker.id().value(), attacker.name().value(),
                attacker.level().value());
    }

    static GuildResponse.TaxCollectorPlace toPlace(TaxCollectorName name, GuildEvent.TaxCollectorPlace place) {
        return new GuildResponse.TaxCollectorPlace(name.encoded(), place.mapId(), place.x(), place.y());
    }

    static GuildResponse.TaxCollectorAlert.Fate toFate(GuildEvent.TaxCollectorAlert.Fate fate) {
        return switch (fate) {
            case ATTACKED -> GuildResponse.TaxCollectorAlert.Fate.ATTACKED;
            case SURVIVED -> GuildResponse.TaxCollectorAlert.Fate.SURVIVED;
            case DIED -> GuildResponse.TaxCollectorAlert.Fate.DIED;
        };
    }
}
