package fr.emu129.application.service.admin;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.in.admin.ConsoleReply;
import fr.emu129.application.port.in.admin.ConsoleReply.ConsoleLine;
import fr.emu129.application.port.in.game.TeleportResult;
import fr.emu129.application.port.out.MapRepository;
import fr.emu129.domain.world.MapPlace;

/** Ce que la console répond à une téléportation. */
final class TeleportReplies {

    private final MapRepository maps;

    TeleportReplies(MapRepository maps) {
        this.maps = Objects.requireNonNull(maps, "maps");
    }

    ConsoleReply to(TeleportResult result) {
        return switch (result) {
            case TeleportResult.Teleported teleported -> new ConsoleReply(List.of(ConsoleLine.success(
                    "Téléporté sur la carte " + teleported.map().id()
                            + maps.findPlace(teleported.map().id()).map(TeleportReplies::describe).orElse("")
                            + ", cellule " + teleported.cellId() + ".")),
                    Optional.of(teleported));
            case TeleportResult.AmbiguousCoordinates ambiguous -> ConsoleReply.of(ConsoleLine.error(
                    "Plusieurs zones en " + ambiguous.x() + "," + ambiguous.y() + " : "
                            + String.join(", ", ambiguous.zones()) + ". Précise-la, par exemple : TPPOS "
                            + ambiguous.x() + " " + ambiguous.y() + " " + ambiguous.zones().getFirst() + "."));
            case TeleportResult.MapNotFound notFound -> ConsoleReply.of(ConsoleLine.error(
                    "Aucune carte : " + notFound.target() + "."));
            case TeleportResult.NoWalkableCell noCell -> ConsoleReply.of(ConsoleLine.error(
                    "La carte " + noCell.mapId() + " n'a aucune cellule praticable."));
            case TeleportResult.NotInGame notInGame -> ConsoleReply.of(ConsoleLine.error("Tu n'es pas en jeu."));
        };
    }

    /** Où est cette carte ; vide si elle n'est pas connue. */
    String place(int mapId) {
        return maps.findPlace(mapId).map(TeleportReplies::describe).orElse("");
    }

    /** « (0,0 — Amakna, Le village) ». */
    private static String describe(MapPlace place) {
        return " (" + place.map().coordinates().x() + "," + place.map().coordinates().y() + " — " + place.label() + ")";
    }
}
