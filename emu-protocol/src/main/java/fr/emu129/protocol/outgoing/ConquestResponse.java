package fr.emu129.protocol.outgoing;

import java.util.List;
import java.util.stream.Collectors;

/** La conquête de territoire : camp des zones, prismes et leurs combats. */
public sealed interface ConquestResponse extends ServerMessage {

    private static char flag(boolean value) {
        return value ? '1' : '0';
    }

    private static String base36(long value) {
        return Long.toString(value, Character.MAX_RADIX);
    }

    /** al|sous-zone;camp|… : le camp des sous-zones, 0 si elle est neutre ; le client laisse les autres sans camp. */
    record Zones(List<Owner> owners) implements ConquestResponse {

        public record Owner(int subAreaId, int alignment) {
        }

        public Zones {
            owners = List.copyOf(owners);
        }

        @Override
        public String encode() {
            return "al|" + owners.stream().map(owner -> owner.subAreaId() + ";" + owner.alignment())
                    .collect(Collectors.joining("|"));
        }
    }

    /**
     * am sous-zone|camp|en silence : elle change de camp, et le tchat du client l'annonce.
     *
     * @param alignment -1 quand son prisme est détruit
     */
    record ZoneChanged(int subAreaId, int alignment, boolean silent) implements ConquestResponse {

        public static final int PRISM_DESTROYED = -1;

        @Override
        public String encode() {
            return "am" + subAreaId + '|' + alignment + '|' + flag(silent);
        }
    }

    /** CB : bonus, ce par quoi le grade le multiplie, et malus ; chacun pour l'expérience, le butin et les récoltes. */
    record Bonuses(int bonus, int multiplier, int malus) implements ConquestResponse {
        @Override
        public String encode() {
            return "CB" + thrice(bonus) + ';' + thrice(multiplier) + ';' + thrice(malus);
        }

        private static String thrice(int value) {
            return value + "," + value + ',' + value;
        }
    }

    /** Cb monde;zone : part de son camp, en pour cent. */
    record Balance(int world, int area) implements ConquestResponse {
        @Override
        public String encode() {
            return "Cb" + world + ';' + area;
        }
    }

    /** CW tenues|toutes|possibles|zones|villages tenus|tous|villages : l'état du monde. */
    record World(int owned, int possible, List<Zone> zones, int ownedVillages, List<Village> villages)
            implements ConquestResponse {

        public record Zone(int subAreaId, int alignment, boolean fighting, int prismMapId, boolean attackable) {
        }

        /** Le client cherche le nom du village parmi les zones, pas parmi les sous-zones. */
        public record Village(int areaId, int alignment, boolean doorOpen, boolean prismOpen) {
        }

        public World {
            zones = List.copyOf(zones);
            villages = List.copyOf(villages);
        }

        @Override
        public String encode() {
            return "CW" + owned + '|' + zones.size() + '|' + possible + '|'
                    + zones.stream().map(zone -> zone.subAreaId() + "," + zone.alignment() + ','
                            + flag(zone.fighting()) + ',' + zone.prismMapId() + ',' + flag(zone.attackable()))
                            .collect(Collectors.joining(";"))
                    + '|' + ownedVillages + '|' + villages.size() + '|'
                    + villages.stream().map(village -> village.areaId() + "," + village.alignment() + ','
                            + flag(village.doorOpen()) + ',' + flag(village.prismOpen()))
                            .collect(Collectors.joining(";"));
        }
    }

    /** CIJ0;reste;durée;places : les défenseurs du prisme de la zone peuvent s'inscrire. */
    record DefenceOpened(long remainingMillis, long recruitmentMillis, int maxDefenders) implements ConquestResponse {
        @Override
        public String encode() {
            return "CIJ0;" + remainingMillis + ';' + recruitmentMillis + ';' + maxDefenders;
        }
    }

    /** CIJ-n : personne ne peut s'inscrire. */
    record DefenceUnavailable(Reason reason) implements ConquestResponse {

        public enum Reason {
            NOT_ATTACKED(-1),
            ALREADY_FIGHTING(-2),
            NO_PRISM(-3);

            private final int code;

            Reason(int code) {
                this.code = code;
            }
        }

        @Override
        public String encode() {
            return "CIJ" + reason.code;
        }
    }

    /** CP+ prisme|joueur;nom;apparence;niveau;couleurs;réserviste : un défenseur s'inscrit, ou change de place. */
    record DefenderEnrolled(long prismId, long characterId, String name, int gfxId, int level, int firstColor,
                            int secondColor, int thirdColor, boolean reservist) implements ConquestResponse {
        @Override
        public String encode() {
            return "CP+" + base36(prismId) + '|' + base36(characterId) + ';' + name + ';' + gfxId + ';' + level + ';'
                    + base36(firstColor) + ';' + base36(secondColor) + ';' + base36(thirdColor) + ';'
                    + flag(reservist);
        }
    }

    /** CP- prisme|joueur. */
    record DefenderGone(long prismId, long characterId) implements ConquestResponse {
        @Override
        public String encode() {
            return "CP-" + base36(prismId) + '|' + base36(characterId);
        }
    }

    /** Cp+ prisme|joueur;nom;niveau. */
    record AttackerJoined(long prismId, long characterId, String name, int level) implements ConquestResponse {
        @Override
        public String encode() {
            return "Cp+" + base36(prismId) + '|' + base36(characterId) + ';' + name + ';' + level;
        }
    }

    /** Cp- prisme|joueur. */
    record AttackerGone(long prismId, long characterId) implements ConquestResponse {
        @Override
        public String encode() {
            return "Cp-" + base36(prismId) + '|' + base36(characterId);
        }
    }

    /** CA, CS ou CD carte|x|y : un prisme de son camp est attaqué, a résisté ou est détruit. */
    record PrismAlert(Fate fate, int mapId, int x, int y) implements ConquestResponse {

        public enum Fate {
            ATTACKED('A'),
            SURVIVED('S'),
            DIED('D');

            private final char code;

            Fate(char code) {
                this.code = code;
            }
        }

        @Override
        public String encode() {
            return "C" + fate.code + mapId + '|' + x + '|' + y;
        }
    }

    /** Wp carte|carte;prix… : où mène ce prisme ; une étoile suit le prix si le prisme d'arrivée est attaqué. */
    record PrismList(int currentMapId, List<Destination> destinations) implements ConquestResponse {

        public record Destination(int mapId, int cost, boolean attacked) {
        }

        public PrismList {
            destinations = List.copyOf(destinations);
        }

        @Override
        public String encode() {
            return "Wp" + currentMapId + destinations.stream()
                    .map(destination -> "|" + destination.mapId() + ';' + destination.cost()
                            + (destination.attacked() ? "*" : ""))
                    .collect(Collectors.joining());
        }
    }

    /** Ww : la liste des prismes se ferme. */
    record PrismListClosed() implements ConquestResponse {
        @Override
        public String encode() {
            return "Ww";
        }
    }
}
