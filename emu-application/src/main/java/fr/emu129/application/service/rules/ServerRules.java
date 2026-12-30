package fr.emu129.application.service.rules;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.service.game.Archmonsters;
import fr.emu129.domain.calendar.EventSchedule;
import fr.emu129.domain.calendar.WorldEvent;
import fr.emu129.domain.character.CharacterRules;
import fr.emu129.domain.fight.FightRates;
import fr.emu129.domain.world.MapPosition;
import fr.emu129.domain.world.ZaapFares;

/**
 * Tout ce qui distingue ce serveur de jeu d'un autre. Les services reçoivent d'ici leurs règles ; aucun ne lit la
 * configuration.
 *
 * @param characters         création des personnages et points gagnés à chaque niveau
 * @param sameIncarnam       arrivée commune de ceux qui remontent à Incarnam ; vide : chacun à la statue de sa classe
 * @param fights             multiplicateurs du gain des combats
 * @param allItemsDrop       vrai si tous les équipements tombent aussi sur les monstres de leur niveau
 * @param jobs               métiers
 * @param guildMinMembers    membres qu'il faut à une guilde pour être complète
 * @param archmonsters       apparition des archimonstres
 * @param zaapFares          prix des trajets en zaap
 * @param zaapsKnownFromStart vrai si chacun connaît tous les zaaps sans les avoir découverts
 * @param vipAnywhere        ce que les VIP ouvrent depuis n'importe où
 * @param dutyFreeOpen       faux si personne ne va au Duty Free
 * @param events             quand a lieu chaque événement de l'année
 */
public record ServerRules(CharacterRules characters, Optional<MapPosition> sameIncarnam, FightRates fights, boolean allItemsDrop,
                          JobRates jobs, int guildMinMembers, Archmonsters.Settings archmonsters,
                          ZaapFares zaapFares, boolean zaapsKnownFromStart, AnywherePerks vipAnywhere,
                          boolean dutyFreeOpen,
                          Map<WorldEvent, EventSchedule> events) {

    public ServerRules {
        Objects.requireNonNull(characters, "characters");
        Objects.requireNonNull(sameIncarnam, "sameIncarnam");
        Objects.requireNonNull(fights, "fights");
        Objects.requireNonNull(jobs, "jobs");
        Objects.requireNonNull(archmonsters, "archmonsters");
        Objects.requireNonNull(zaapFares, "zaapFares");
        Objects.requireNonNull(vipAnywhere, "vipAnywhere");
        events = Map.copyOf(events);
    }

    /**
     * @param bank vrai si les VIP ouvrent leur banque sans banquier
     * @param zaap vrai si les VIP ouvrent la liste des zaaps sans être devant l'un d'eux
     */
    public record AnywherePerks(boolean bank, boolean zaap) {
    }

    /**
     * @param experience      multiplicateur de l'expérience de métier
     * @param forgemagic      multiplicateur des chances de réussite des runes
     * @param crushing        multiplicateur des runes rendues par le concasseur
     * @param protectorChance chances sur cent qu'une récolte réveille un protecteur
     */
    public record JobRates(double experience, double forgemagic, double crushing, double protectorChance) {
    }
}
