package fr.emu129.protocol.outgoing;

import java.util.List;
import java.util.Objects;

/** Dragodindes : fiche, équipement, chevauchée, étable de l'enclos. */
public sealed interface MountResponse extends ServerMessage {

    /**
     * Une dragodinde telle que le client l'affiche (fiche, étable, certificat) :
     * id:race:ancêtres:capacités:nom:sexe:xp,palier,palier suivant:niveau:montable:pods max:pods:endurance,max:
     * maturité,max:énergie,max:sérénité,min,max:amour,max:fécondation:fécondable:bonus:fatigue,max:
     * reproductions,max:.
     *
     * @param experienceCeiling -1 au niveau maximal
     * @param bonus             effets donnés au cavalier
     * @param abilities         capacités (fichier rides, RIA), séparées par des virgules : 9 pour caméléone
     */
    record MountView(long id, int model, String name, int gender, long experience, long experienceFloor,
                     long experienceCeiling, int level, boolean mountable, int maxPods, int maturity,
                     int maxMaturity, int energy, int maxEnergy, List<ItemView.Effect> bonus,
                     List<Integer> abilities) {

        /** Quatorze ancêtres inconnus : la dragodinde n'a pas de parents connus. */
        static final String NO_ANCESTORS = ",,,,,,,,,,,,,";
        static final int MAX_STAMINA = 10_000;
        static final int MIN_SERENITY = -10_000;
        static final int MAX_SERENITY = 10_000;
        static final int MAX_LOVE = 10_000;
        static final int MAX_TIREDNESS = 240;
        static final int MAX_REPRODUCTIONS = 20;

        public MountView {
            Objects.requireNonNull(name, "name");
            bonus = List.copyOf(bonus);
            abilities = List.copyOf(abilities);
        }

        /** Sans capacité. */
        public MountView(long id, int model, String name, int gender, long experience, long experienceFloor,
                         long experienceCeiling, int level, boolean mountable, int maxPods, int maturity,
                         int maxMaturity, int energy, int maxEnergy, List<ItemView.Effect> bonus) {
            this(id, model, name, gender, experience, experienceFloor, experienceCeiling, level, mountable, maxPods,
                    maturity, maxMaturity, energy, maxEnergy, bonus, List.of());
        }

        void appendTo(StringBuilder text) {
            text.append(id).append(':').append(model).append(':').append(NO_ANCESTORS).append(':');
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
                    .append(':').append(maxPods).append(":0")
                    .append(":0,").append(MAX_STAMINA)
                    .append(':').append(maturity).append(',').append(maxMaturity)
                    .append(':').append(energy).append(',').append(maxEnergy)
                    .append(":0,").append(MIN_SERENITY).append(',').append(MAX_SERENITY)
                    .append(":0,").append(MAX_LOVE)
                    .append(":-1:0:");
            for (int i = 0; i < bonus.size(); i++) {
                if (i > 0) {
                    text.append(',');
                }
                ItemView.Effect effect = bonus.get(i);
                text.append(Integer.toHexString(effect.effectId())).append('#')
                        .append(Integer.toHexString(effect.min())).append("#0#0");
            }
            text.append(":0,").append(MAX_TIREDNESS).append(":0,").append(MAX_REPRODUCTIONS).append(':');
        }

        String encode() {
            StringBuilder text = new StringBuilder();
            appendTo(text);
            return text.toString();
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
     * Rp propriétaire;prix;taille;objets;guilde;blason : l'enclos de la carte. Un enclos public n'a pas de
     * propriétaire (-1) ni de prix.
     */
    record ParkShown(int size) implements MountResponse {
        @Override
        public String encode() {
            return "Rp-1;0;" + size + ";0;;";
        }
    }

    /** ECK16|étable~enclos : l'étable s'ouvre ; dragodindes séparées par des « ; ». */
    record ParkOpened(List<MountView> stable) implements MountResponse {
        public ParkOpened {
            stable = List.copyOf(stable);
        }

        @Override
        public String encode() {
            StringBuilder text = new StringBuilder("ECK16|");
            for (int i = 0; i < stable.size(); i++) {
                if (i > 0) {
                    text.append(';');
                }
                stable.get(i).appendTo(text);
            }
            return text.append('~').toString();
        }
    }

    /** Ee+dragodinde : une dragodinde arrive à l'étable. */
    record StableAdded(MountView mount) implements MountResponse {
        public StableAdded {
            Objects.requireNonNull(mount, "mount");
        }

        @Override
        public String encode() {
            return "Ee+" + mount.encode();
        }
    }

    /** Ee-id : une dragodinde quitte l'étable. */
    record StableRemoved(long mountId) implements MountResponse {
        @Override
        public String encode() {
            return "Ee-" + mountId;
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
