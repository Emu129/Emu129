package fr.emu129.application.service.world;

import java.util.Objects;
import java.util.Set;
import java.util.function.IntPredicate;

import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.KnownZaapRepository;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.port.out.ZaapRepository;
import fr.emu129.domain.character.CharacterId;

/** Un zaap ne mène qu'à ceux que le personnage a déjà vus : arriver sur sa carte suffit à le mémoriser. */
public final class ZaapDiscoveries {

    private final KnownZaapRepository known;
    private final ZaapRepository zaaps;
    private final PresenceRegistry presence;
    private final boolean knownFromStart;

    /** @param knownFromStart vrai pour que chacun connaisse tous les zaaps sans les avoir vus */
    public ZaapDiscoveries(KnownZaapRepository known, ZaapRepository zaaps, PresenceRegistry presence,
                           boolean knownFromStart) {
        this.known = Objects.requireNonNull(known, "known");
        this.zaaps = Objects.requireNonNull(zaaps, "zaaps");
        this.presence = Objects.requireNonNull(presence, "presence");
        this.knownFromStart = knownFromStart;
    }

    /** Le personnage a chargé cette carte : il mémorise son zaap, s'il y en a un et qu'il ne le connaît pas. */
    public void mapEntered(CharacterId characterId, int mapId) {
        if (zaaps.findOnMap(mapId).isEmpty() || knownBy(characterId).test(mapId)) {
            return;
        }
        known.add(characterId, mapId);
        presence.find(characterId).ifPresent(player ->
                player.connection().notify(new GameNotification.ZaapDiscovered()));
    }

    /** Dit d'une carte si le personnage connaît son zaap. */
    IntPredicate knownBy(CharacterId characterId) {
        if (knownFromStart) {
            return mapId -> true;
        }
        Set<Integer> maps = known.findKnown(characterId);
        return mapId -> maps.contains(KnownZaapRepository.EVERY_ZAAP) || maps.contains(mapId);
    }
}
