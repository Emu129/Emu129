package fr.emu129.network.game;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import fr.emu129.application.port.in.conquest.ConquestUseCase;
import fr.emu129.application.port.in.conquest.WorldSheet;
import fr.emu129.application.port.out.ConquestEvent;
import fr.emu129.domain.alignment.Alignment;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.conquest.Prism;
import fr.emu129.protocol.outgoing.ChatResponse;
import fr.emu129.protocol.outgoing.ConquestResponse;
import fr.emu129.protocol.outgoing.PrismView;
import fr.emu129.protocol.outgoing.ServerMessage;

/** Traduit la conquête de territoire en messages du client. */
final class ConquestMapper {

    /** Textes d'erreur du client : « 1 » suivi de leur numéro. */
    private static final String CONQUEST_PREFIX = "2";
    private static final String EXPELLED_MESSAGE_ID = "0186";
    private static final String EXPELLED_AFTER_FIGHT_MESSAGE_ID = "0187";
    private static final String ERROR_PREFIX = "1";
    /** INFOS_155 : aucun honneur à gagner cette fois. */
    private static final String NO_HONOUR_MESSAGE_ID = "0155";
    private static final int SCALE = 100;
    private static final int NEUTRAL_GFX = 8102;
    private static final int BONTA_GFX = 8101;
    private static final int BRAKMAR_GFX = 8100;

    private ConquestMapper() {
    }

    static PrismView toActor(Prism prism) {
        int gfx = switch (prism.alignment()) {
            case BONTA -> BONTA_GFX;
            case BRAKMAR -> BRAKMAR_GFX;
            case NEUTRAL, MERCENARY -> NEUTRAL_GFX;
        };
        return new PrismView(prism.position().cellId(), prism.id().actorId(), prism.monsterId(), gfx, SCALE,
                prism.level(), prism.level(), prism.alignment().id());
    }

    static ConquestResponse.Zones toZones(Map<Integer, Alignment> owners) {
        return new ConquestResponse.Zones(owners.entrySet().stream().sorted(Map.Entry.comparingByKey())
                .map(owner -> new ConquestResponse.Zones.Owner(owner.getKey(), owner.getValue().id())).toList());
    }

    static ConquestResponse.World toWorld(WorldSheet world) {
        return new ConquestResponse.World(world.owned(), world.possible(),
                world.zones().stream().map(zone -> new ConquestResponse.World.Zone(zone.subAreaId(),
                        zone.owner().id(), zone.fighting(), zone.prismMapId(), zone.attackable())).toList(),
                world.ownedVillages(),
                world.villages().stream().map(village -> new ConquestResponse.World.Village(village.areaId(),
                        village.owner().id(), village.doorOpen(), village.prismOpen())).toList());
    }

    static ConquestResponse.PrismList toPrismList(ConquestUseCase.PrismMenu menu) {
        return new ConquestResponse.PrismList(menu.currentMapId(), menu.costs().entrySet().stream()
                .map(cost -> new ConquestResponse.PrismList.Destination(cost.getKey(), cost.getValue(),
                        menu.attacked().contains(cost.getKey())))
                .sorted(Comparator.comparingInt(ConquestResponse.PrismList.Destination::cost)).toList());
    }

    static List<ServerMessage> toMessages(ConquestEvent event) {
        return switch (event) {
            case ConquestEvent.Refused refused -> List.of(new ChatResponse.InfoMessage(
                    ERROR_PREFIX + refused.reason().textId(), ""));
            case ConquestEvent.VillageStruggle struggle -> List.of(new ChatResponse.InfoMessage(
                    CONQUEST_PREFIX + textOf(struggle.news()), String.valueOf(struggle.areaId())));
            case ConquestEvent.ExpelledFromVillage expelled -> List.of(new ChatResponse.InfoMessage(
                    expelled.afterFight() ? EXPELLED_AFTER_FIGHT_MESSAGE_ID : EXPELLED_MESSAGE_ID, ""));
            case ConquestEvent.NoHonourThisTime none -> List.of(
                    new ChatResponse.InfoMessage(NO_HONOUR_MESSAGE_ID, ""));
            case ConquestEvent.ZonesChanged changed -> toZoneChanges(changed);
            case ConquestEvent.PrismAlert alert -> List.of(new ConquestResponse.PrismAlert(switch (alert.fate()) {
                case ATTACKED -> ConquestResponse.PrismAlert.Fate.ATTACKED;
                case SURVIVED -> ConquestResponse.PrismAlert.Fate.SURVIVED;
                case DIED -> ConquestResponse.PrismAlert.Fate.DIED;
            }, alert.mapId(), alert.x(), alert.y()));
            case ConquestEvent.WorldChanged changed -> List.of(toWorld(changed.world()));
            case ConquestEvent.DefenceShown shown -> List.of(toDefence(shown));
            case ConquestEvent.DefendersShown shown -> shown.defenders().stream()
                    .<ServerMessage>map(defender -> toDefender(shown.prismId(), defender, shown.reservists()))
                    .toList();
            case ConquestEvent.DefenderGone gone -> List.of(
                    new ConquestResponse.DefenderGone(gone.prismId(), gone.defenderId().value()));
            case ConquestEvent.AttackersShown shown -> shown.attackers().stream()
                    .<ServerMessage>map(attacker -> new ConquestResponse.AttackerJoined(shown.prismId(),
                            attacker.id().value(), attacker.name().value(), attacker.level().value())).toList();
            case ConquestEvent.AttackerGone gone -> List.of(
                    new ConquestResponse.AttackerGone(gone.prismId(), gone.attackerId().value()));
        };
    }

    /** Une seule annonce dans le tchat, pour la zone elle-même : celles qui en dépendent changent en silence. */
    /** Textes du client sur l'attaque d'un village : PVP_86 à 90. */
    private static int textOf(ConquestEvent.VillageNews news) {
        return switch (news) {
            case UNDER_ATTACK -> 86;
            case HEART_EXPOSED -> 87;
            case HEART_CLOSED -> 88;
            case ALLIES_ATTACKING -> 89;
            case HEART_WITHIN_REACH -> 90;
        };
    }

    private static List<ServerMessage> toZoneChanges(ConquestEvent.ZonesChanged changed) {
        int alignment = changed.owner().id();
        List<ServerMessage> messages = new ArrayList<>();
        if (changed.destroyed()) {
            // Le client l'annonce, mais retient alors un camp qui n'existe pas : le suivant la rend neutre.
            messages.add(new ConquestResponse.ZoneChanged(changed.territory(),
                    ConquestResponse.ZoneChanged.PRISM_DESTROYED, false));
        }
        messages.add(new ConquestResponse.ZoneChanged(changed.territory(), alignment, changed.destroyed()));
        changed.dependencies().forEach(subArea ->
                messages.add(new ConquestResponse.ZoneChanged(subArea, alignment, true)));
        return messages;
    }

    private static ConquestResponse toDefence(ConquestEvent.DefenceShown shown) {
        return switch (shown.state()) {
            case RECRUITING -> new ConquestResponse.DefenceOpened(shown.remaining().toMillis(),
                    shown.recruitment().toMillis(), shown.maxDefenders());
            case PEACEFUL -> new ConquestResponse.DefenceUnavailable(
                    ConquestResponse.DefenceUnavailable.Reason.NOT_ATTACKED);
            case FIGHTING -> new ConquestResponse.DefenceUnavailable(
                    ConquestResponse.DefenceUnavailable.Reason.ALREADY_FIGHTING);
            case NO_PRISM -> new ConquestResponse.DefenceUnavailable(
                    ConquestResponse.DefenceUnavailable.Reason.NO_PRISM);
        };
    }

    private static ConquestResponse toDefender(long prismId, PlayerCharacter character, boolean reservist) {
        return new ConquestResponse.DefenderEnrolled(prismId, character.id().value(), character.name().value(),
                character.skin(), character.level().value(), InGameMapper.rgb(character.colors().primary()),
                InGameMapper.rgb(character.colors().secondary()), InGameMapper.rgb(character.colors().tertiary()),
                reservist);
    }
}
