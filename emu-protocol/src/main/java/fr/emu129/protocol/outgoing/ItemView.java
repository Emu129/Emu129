package fr.emu129.protocol.outgoing;

import java.util.List;
import java.util.Objects;

/**
 * Un objet tel que le client 1.29.1 le décrit : id~modèle~quantité~position~effets, en hexadécimal.
 *
 * @param position emplacement où l'objet est porté, -1 s'il est dans le sac
 */
public record ItemView(long id, int templateId, int quantity, int position, List<Effect> effects) {

    public ItemView {
        effects = List.copyOf(effects);
    }

    String encode() {
        StringBuilder text = new StringBuilder()
                .append(Long.toHexString(id)).append('~')
                .append(Integer.toHexString(templateId)).append('~')
                .append(Integer.toHexString(quantity)).append('~')
                .append(position < 0 ? "" : Integer.toHexString(position)).append('~');
        return text.append(encodeEffects(effects)).toString();
    }

    /** Effets séparés par des virgules, tels que le client les lit partout (inventaire, échange, étal). */
    public static String encodeEffects(List<Effect> effects) {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < effects.size(); i++) {
            if (i > 0) {
                text.append(',');
            }
            effects.get(i).appendTo(text);
        }
        return text.toString();
    }

    /**
     * Un effet : valeur fixe (min = max) ou fourchette, avec son jet de dés « XdY+Z » affiché par le client. Un effet
     * brut donne tels quels ses trois paramètres (objet vivant, date…), sans jet de dés.
     */
    public record Effect(int effectId, int min, int max, int third, boolean raw, String text) {

        public Effect {
            Objects.requireNonNull(text, "text");
        }

        public Effect(int effectId, int min, int max) {
            this(effectId, min, max, 0, false, "");
        }

        /** Effet dont le client lit les trois paramètres : effets d'Obvijevan (le troisième), dates (les trois). */
        public static Effect raw(int effectId, int first, int second, int third) {
            return new Effect(effectId, first, second, third, true, "");
        }

        /** Effet dont le client lit le quatrième paramètre, un nom (« Fabriqué par : … »). */
        public static Effect named(int effectId, String name) {
            return new Effect(effectId, 0, 0, 0, true, name);
        }

        void appendTo(StringBuilder packet) {
            if (raw) {
                packet.append(Integer.toHexString(effectId)).append('#')
                        .append(Integer.toHexString(min)).append('#')
                        .append(Integer.toHexString(max)).append('#')
                        .append(Integer.toHexString(third));
                if (!text.isEmpty()) {
                    packet.append('#').append(text);
                }
                return;
            }
            boolean fixed = min == max;
            packet.append(Integer.toHexString(effectId)).append('#')
                    .append(Integer.toHexString(min)).append('#')
                    .append(fixed ? "0" : Integer.toHexString(max)).append("#0#")
                    .append(fixed ? "0d0+" + min : "1d" + (max - min + 1) + "+" + (min - 1));
        }
    }

    /**
     * Objets portés visibles, par numéro de modèle (-1 : rien) : arme,coiffe,cape,familier,bouclier. Une coiffe ou une
     * cape qui porte un Obvijevan s'écrit « modèle~type~apparence » : modèle de l'Obvijevan, type de l'objet (16, 17)
     * et apparence choisie (0 : pas d'Obvijevan).
     */
    public record Accessories(int weapon, int hat, int cape, int pet, int shield, LivingLook hatLook,
                              LivingLook capeLook) {

        public static final Accessories NONE = new Accessories(-1, -1, -1, -1, -1);

        public Accessories(int weapon, int hat, int cape, int pet, int shield) {
            this(weapon, hat, cape, pet, shield, LivingLook.NONE, LivingLook.NONE);
        }

        String encode() {
            return hex(weapon) + ',' + hex(hat) + hatLook.suffix() + ',' + hex(cape) + capeLook.suffix() + ','
                    + hex(pet) + ',' + hex(shield);
        }

        private static String hex(int templateId) {
            return templateId < 0 ? "" : Integer.toHexString(templateId);
        }

        /** Apparence d'un Obvijevan associé : type de l'objet qui le porte, apparence choisie (1 à 20). */
        public record LivingLook(int itemType, int skin) {

            public static final LivingLook NONE = new LivingLook(0, 0);

            String suffix() {
                return skin <= 0 ? "" : "~" + itemType + "~" + skin;
            }
        }
    }

    static String encodeAll(List<ItemView> items) {
        StringBuilder text = new StringBuilder();
        items.forEach(item -> text.append(item.encode()).append(';'));
        return text.toString();
    }
}
