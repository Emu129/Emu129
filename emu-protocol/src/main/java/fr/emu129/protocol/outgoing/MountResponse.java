package fr.emu129.protocol.outgoing;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

/** Dragodindes : fiche, équipement, chevauchée, étable de l'enclos. */
public sealed interface MountResponse extends ServerMessage {

    /**
     * Une dragodinde telle que le client l'affiche (fiche, étable, certificat) :
     * id:race:ancêtres:capacités:nom:sexe:xp,palier,palier suivant:niveau:montable:pods max:sauvage:endurance,max:
     * maturité,max:énergie,max:sérénité,min,max:amour,max:fécondation:fécondable:bonus:fatigue,max:
     * reproductions,max:à moi:propriétaire. Dans le Retro, un enclos partagé montre le propriétaire des montures ;
     * chacun ne voit ici que les siennes : à moi vaut 1, et le propriétaire inconnu -1.
     *
     * @param experienceCeiling -1 au niveau maximal
     * @param bonus             effets donnés au cavalier
     * @param abilities         capacités (fichier rides, RIA), séparées par des virgules : 9 pour caméléone
     */
    record MountView(long id, int model, String name, int gender, long experience, long experienceFloor,
                     long experienceCeiling, int level, boolean mountable, int maxPods, Gauges gauges,
                     Breeding breeding, List<ItemView.Effect> bonus, List<Integer> abilities) {

        static final int MAX_STAMINA = 10_000;
        static final int MIN_SERENITY = -10_000;
        static final int MAX_SERENITY = 10_000;
        static final int MAX_LOVE = 10_000;
        static final int MAX_TIREDNESS = 240;
        static final int MAX_REPRODUCTIONS = 20;

        public MountView {
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(gauges, "gauges");
            Objects.requireNonNull(breeding, "breeding");
            bonus = List.copyOf(bonus);
            abilities = List.copyOf(abilities);
        }

        void appendTo(StringBuilder text) {
            text.append(id).append(':').append(model).append(':').append(breeding.encodeAncestors()).append(':');
            for (int i = 0; i < abilities.size(); i++) {
                if (i > 0) {
                    text.append(',');
                }
                text.append(abilities.get(i));
            }
            text.append(':')
                    .append(name).append(':').append(gender).append(':')
                    .append(experience).append(',').append(experienceFloor).append(',').append(experienceCeiling)
                    .append(':').append(level).append(':').append(mountable ? 1 : 0)
                    .append(':').append(maxPods).append(':').append(breeding.wild() ? 1 : 0)
                    .append(':').append(gauges.stamina()).append(',').append(MAX_STAMINA)
                    .append(':').append(gauges.maturity()).append(',').append(gauges.maxMaturity())
                    .append(':').append(gauges.energy()).append(',').append(gauges.maxEnergy())
                    .append(':').append(gauges.serenity()).append(',').append(MIN_SERENITY).append(',')
                    .append(MAX_SERENITY)
                    .append(':').append(gauges.love()).append(',').append(MAX_LOVE)
                    .append(':').append(breeding.pregnantHours() > 0 ? breeding.pregnantHours() : -1)
                    .append(':').append(breeding.fertile() ? 1 : 0).append(':');
            for (int i = 0; i < bonus.size(); i++) {
                if (i > 0) {
                    text.append(',');
                }
                ItemView.Effect effect = bonus.get(i);
                text.append(Integer.toHexString(effect.effectId())).append('#')
                        .append(Integer.toHexString(effect.min())).append("#0#0");
            }
            text.append(':').append(gauges.tiredness()).append(',').append(MAX_TIREDNESS)
                    .append(':').append(breeding.castrated() ? -1 : breeding.reproductions())
                    .append(',').append(MAX_REPRODUCTIONS).append(":1:-1");
        }

        String encode() {
            StringBuilder text = new StringBuilder();
            appendTo(text);
            return text.toString();
        }
    }

    /** Jauges d'une dragodinde. */
    record Gauges(int stamina, int maturity, int maxMaturity, int energy, int maxEnergy, int serenity, int love,
                  int tiredness) {
    }

    /**
     * Ascendance et reproduction d'une dragodinde.
     *
     * @param ancestors     races de ses quatorze ancêtres, zéro pour un inconnu
     * @param pregnantHours heure de gestation en cours, zéro si elle n'est pas pleine
     */
    record Breeding(boolean wild, List<Integer> ancestors, int pregnantHours, boolean fertile, boolean castrated,
                    int reproductions) {
        public Breeding {
            ancestors = List.copyOf(ancestors);
        }

        private String encodeAncestors() {
            return ancestors.stream().map(race -> race > 0 ? String.valueOf(race) : "").collect(Collectors.joining(","));
        }
    }

    /** Re+dragodinde : sa dragodinde équipée (nouvelle ou changée). */
    record Equipped(MountView mount) implements MountResponse {
        public Equipped {
            Objects.requireNonNull(mount, "mount");
        }

        @Override
        public String encode() {
            return "Re+" + mount.encode();
        }
    }

    /** Re- : plus de dragodinde équipée. */
    record Unequipped() implements MountResponse {
        @Override
        public String encode() {
            return "Re-";
        }
    }

    /** Ew pods;maximum : ce que porte sa dragodinde équipée. */
    record LoadChanged(int usedPods, int maxPods) implements MountResponse {
        @Override
        public String encode() {
            return "Ew" + usedPods + ';' + maxPods;
        }
    }

    /** ECK15 : l'inventaire de sa dragodinde équipée s'ouvre. */
    record BagOpened() implements MountResponse {
        @Override
        public String encode() {
            return "ECK15";
        }
    }

    /** ReE- : sa dragodinde porte encore des objets, elle ne peut pas le quitter. */
    record BagNotEmpty() implements MountResponse {
        @Override
        public String encode() {
            return "ReE-";
        }
    }

    /** ReEr : impossible de monter (pas de dragodinde, niveau trop bas…). */
    record RideRefused() implements MountResponse {
        @Override
        public String encode() {
            return "ReEr";
        }
    }

    /** Rr+ ou Rr- : il monte sur sa dragodinde ou en descend. */
    record RidingChanged(boolean riding) implements MountResponse {
        @Override
        public String encode() {
            return riding ? "Rr+" : "Rr-";
        }
    }

    /** Rd dragodinde : fiche d'une dragodinde, ouverte depuis son certificat. */
    record Description(MountView mount) implements MountResponse {
        public Description {
            Objects.requireNonNull(mount, "mount");
        }

        @Override
        public String encode() {
            return "Rd" + mount.encode();
        }
    }

    /** Rn nom : sa dragodinde est renommée. */
    record Renamed(String name) implements MountResponse {
        public Renamed {
            Objects.requireNonNull(name, "name");
        }

        @Override
        public String encode() {
            return "Rn" + name;
        }
    }

    /**
     * Rp propriétaire;prix;taille;objets;guilde;blason : l'enclos de la carte. Le client reconnaît celui de sa guilde à
     * son nom.
     *
     * @param owner   {@link #PUBLIC}, {@link #NOBODY}, ou le numéro de sa guilde
     * @param price   0 s'il n'est pas à vendre
     * @param items   objets d'élevage qu'on peut y poser
     */
    record ParkShown(long owner, long price, int size, int items, Optional<GuildBadge> guild)
            implements MountResponse {

        public static final long PUBLIC = -1;
        public static final long NOBODY = 0;

        public ParkShown {
            Objects.requireNonNull(guild, "guild");
        }

        @Override
        public String encode() {
            return "Rp" + owner + ';' + price + ';' + size + ';' + items + ';' + GuildBadge.encode(guild);
        }
    }

    /** RD carte|prix : la fenêtre d'achat de l'enclos, ou de vente pour sa guilde. */
    record ParkSaleOpened(int mapId, long price) implements MountResponse {
        @Override
        public String encode() {
            return "RD" + mapId + '|' + price;
        }
    }

    /** Rv : elle se ferme. */
    record ParkSaleClosed() implements MountResponse {
        @Override
        public String encode() {
            return "Rv";
        }
    }

    /** Lieu des dragodindes, tel que le client le numérote. */
    enum Place {
        CERTIFICATES, STABLE, PARK, EQUIPPED
    }

    /** ECK16|étable~enclos~certificats : l'étable s'ouvre ; dragodindes séparées par des « ; ». */
    record ParkOpened(List<MountView> stable, List<MountView> parked, List<MountView> certified)
             implements MountResponse {
        public ParkOpened {
            stable = List.copyOf(stable);
            parked = List.copyOf(parked);
            certified = List.copyOf(certified);
        }

        @Override
        public String encode() {
            return "ECK16|" + join(stable) + '~' + join(parked) + '~' + join(certified);
        }

        private static String join(List<MountView> mounts) {
            return mounts.stream().map(MountView::encode).collect(Collectors.joining(";"));
        }
    }

    /**
     * Rq étable,max;enclos,max;sac,banque,hôtel de vente,max : ce que contient chaque lieu. Un maximum à 0 veut
     * dire sans limite.
     */
    record StorageCounts(int stabled, int stableCapacity, int parked, int parkSize, int inBag, int inBank, int onSale)
            implements MountResponse {
        @Override
        public String encode() {
            return "Rq" + stabled + ',' + stableCapacity + ';' + parked + ',' + parkSize + ';' + inBag + ',' + inBank
                    + ',' + onSale + ",0";
        }
    }

    /** GDO+cellule;modèle;1;résistance;maximum|… : des objets d'élevage posés dans l'enclos, ou leur usure. */
    record LaidObjects(List<LaidObject> objects) implements MountResponse {

        public LaidObjects {
            objects = List.copyOf(objects);
        }

        public record LaidObject(int cellId, int templateId, int durability, int maxDurability) {
        }

        @Override
        public String encode() {
            return "GDO+" + objects.stream()
                    .map(object -> object.cellId() + ";" + object.templateId() + ";1;" + object.durability() + ';'
                            + object.maxDurability())
                    .collect(Collectors.joining("|"));
        }
    }

    /** GDO-cellule : l'objet d'élevage disparaît. */
    record LaidObjectRemoved(int cellId) implements MountResponse {
        @Override
        public String encode() {
            return "GDO-" + cellId;
        }
    }

    /** GDE|cellule;4 : l'objet d'élevage s'anime, une dragodinde s'en sert. */
    record LaidObjectUsed(int cellId) implements MountResponse {
        @Override
        public String encode() {
            return "GDE|" + cellId + ";4";
        }
    }

    /** Ef lieu +dragodinde : une dragodinde arrive dans ce lieu. */
    record Arrived(Place place, MountView mount) implements MountResponse {
        public Arrived {
            Objects.requireNonNull(place, "place");
            Objects.requireNonNull(mount, "mount");
        }

        @Override
        public String encode() {
            return "Ef" + place.ordinal() + '+' + mount.encode();
        }
    }

    /** Ef lieu -id : une dragodinde quitte ce lieu. */
    record Left(Place place, long mountId) implements MountResponse {
        public Left {
            Objects.requireNonNull(place, "place");
        }

        @Override
        public String encode() {
            return "Ef" + place.ordinal() + '-' + mountId;
        }
    }

    /** ReE+ : une dragodinde est déjà équipée. */
    record AlreadyEquipped() implements MountResponse {
        @Override
        public String encode() {
            return "ReE+";
        }
    }

    /** GM|~personnage : un joueur monte ou descend, la carte le redessine. */
    record RiderChanged(PlayerView player) implements MountResponse {
        public RiderChanged {
            Objects.requireNonNull(player, "player");
        }

        @Override
        public String encode() {
            StringBuilder text = new StringBuilder("GM|~");
            player.appendTo(text);
            return text.toString();
        }
    }
}
