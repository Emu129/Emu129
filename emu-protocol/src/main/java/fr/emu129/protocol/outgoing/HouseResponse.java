package fr.emu129.protocol.outgoing;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/** Maisons, leurs coffres et leurs codes. */
public sealed interface HouseResponse extends ServerMessage {

    private static char flag(boolean value) {
        return value ? '1' : '0';
    }

    /**
     * hP maison|propriétaire;en vente[;guilde;blason] : une maison qui a une porte sur la carte. Le client en tire le
     * nom et le menu de la porte.
     *
     * @param owner « ? » : le client écrit « Maison abandonnée »
     * @param guild la guilde dont la porte montre le blason
     */
    record Sign(int houseId, String owner, boolean forSale, Optional<GuildBadge> guild) implements HouseResponse {

        public static final String ABANDONED = "?";

        @Override
        public String encode() {
            return "hP" + houseId + '|' + owner + ';' + flag(forSale)
                    + (guild.isPresent() ? ";" + GuildBadge.encode(guild) : "");
        }
    }

    /** hG maison[;guilde;blason;droits] : le partage de sa maison avec sa guilde. */
    record GuildShare(int houseId, Optional<GuildBadge> guild, int rights) implements HouseResponse {
        @Override
        public String encode() {
            return "hG" + houseId
                    + (guild.isPresent() ? ";" + GuildBadge.encode(guild) + ';' + rights : "");
        }
    }

    /** hL+ maison;verrouillée;en vente;partagée avec la guilde : la maison du joueur. */
    record Owned(int houseId, boolean locked, boolean forSale) implements HouseResponse {
        @Override
        public String encode() {
            return "hL+" + houseId + ';' + flag(locked) + ';' + flag(forSale) + ";0";
        }
    }

    /** hL- maison : elle n'est plus à lui. */
    record Lost(int houseId) implements HouseResponse {
        @Override
        public String encode() {
            return "hL-" + houseId;
        }
    }

    /** hX maison|verrouillée. */
    record DoorLock(int houseId, boolean locked) implements HouseResponse {
        @Override
        public String encode() {
            return "hX" + houseId + '|' + flag(locked);
        }
    }

    /** hCK maison|prix : la fenêtre d'achat, ou de vente pour le propriétaire. */
    record SaleOpened(int houseId, long price) implements HouseResponse {
        @Override
        public String encode() {
            return "hCK" + houseId + '|' + price;
        }
    }

    /** hV : la fenêtre de vente se ferme. */
    record SaleClosed() implements HouseResponse {
        @Override
        public String encode() {
            return "hV";
        }
    }

    /** hSK, ou hSE si ce prix est refusé : maison|prix. */
    record PriceSet(boolean accepted, int houseId, long price) implements HouseResponse {
        @Override
        public String encode() {
            return "hS" + (accepted ? 'K' : 'E') + houseId + '|' + price;
        }
    }

    /** hBK maison|prix : elle est achetée. */
    record Bought(int houseId, long price) implements HouseResponse {
        @Override
        public String encode() {
            return "hBK" + houseId + '|' + price;
        }
    }

    /** hBEC prix : ce n'est plus ce prix-là. */
    record PriceChanged(long price) implements HouseResponse {
        @Override
        public String encode() {
            return "hBEC" + price;
        }
    }

    /** Un coffre, désigné par sa place. */
    record ChestView(int mapId, int cellId, boolean locked) {

        private String encode(char separator) {
            return mapId + "_" + cellId + separator + flag(locked);
        }
    }

    /** sL+ carte_cellule;verrouillé|… : les coffres du joueur. */
    record ChestList(List<ChestView> chests) implements HouseResponse {

        public ChestList {
            chests = List.copyOf(chests);
        }

        @Override
        public String encode() {
            return chests.stream().map(chest -> chest.encode(';')).collect(Collectors.joining("|", "sL+", ""));
        }
    }

    /** sX carte_cellule|verrouillé. */
    record ChestLock(ChestView chest) implements HouseResponse {
        @Override
        public String encode() {
            return "sX" + chest.encode('|');
        }
    }

    /** KCK type|cases : la fenêtre des codes, pour ouvrir (0) ou pour choisir un code (1). */
    record CodeRequest(boolean changing, int slots) implements HouseResponse {
        @Override
        public String encode() {
            return "KCK" + flag(changing) + '|' + slots;
        }
    }

    /** KKK : « Code changé », ou KKE : « Mauvais code ». */
    record CodeResult(boolean changed) implements HouseResponse {
        @Override
        public String encode() {
            return changed ? "KKK" : "KKE";
        }
    }

    /** KV : la fenêtre des codes se ferme. */
    record CodeClosed() implements HouseResponse {
        @Override
        public String encode() {
            return "KV";
        }
    }
}
