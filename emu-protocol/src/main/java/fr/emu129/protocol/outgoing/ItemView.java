package fr.emu129.protocol.outgoing;

import java.util.List;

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
    static String encodeEffects(List<Effect> effects) {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < effects.size(); i++) {
            if (i > 0) {
                text.append(',');
            }
            effects.get(i).appendTo(text);
        }
        return text.toString();
    }

    /** Un effet : valeur fixe (min = max) ou fourchette, avec son jet de dés « XdY+Z » affiché par le client. */
    public record Effect(int effectId, int min, int max) {

        /**
         * Effets d'un objet associé (obvijevant, objet d'apparat) : apparence d'un autre modèle, humeur, apparence
         * choisie, type, expérience. Le client lit leur valeur en troisième paramètre.
         */
        static final int FIRST_ASSOCIATION = 970;
        static final int LAST_ASSOCIATION = 974;

        void appendTo(StringBuilder text) {
            if (effectId >= FIRST_ASSOCIATION && effectId <= LAST_ASSOCIATION) {
                text.append(Integer.toHexString(effectId)).append("#0#0#").append(Integer.toHexString(min))
                        .append("#0d0+").append(min);
                return;
            }
            boolean fixed = min == max;
            text.append(Integer.toHexString(effectId)).append('#')
                    .append(Integer.toHexString(min)).append('#')
                    .append(fixed ? "0" : Integer.toHexString(max)).append("#0#")
                    .append(fixed ? "0d0+" + min : "1d" + (max - min + 1) + "+" + (min - 1));
        }
    }

    /** Objets portés visibles, par numéro de modèle (-1 : rien) : arme,coiffe,cape,familier,bouclier. */
    public record Accessories(int weapon, int hat, int cape, int pet, int shield) {

        public static final Accessories NONE = new Accessories(-1, -1, -1, -1, -1);

        String encode() {
            return hex(weapon) + ',' + hex(hat) + ',' + hex(cape) + ',' + hex(pet) + ',' + hex(shield);
        }

        private static String hex(int templateId) {
            return templateId < 0 ? "" : Integer.toHexString(templateId);
        }
    }

    static String encodeAll(List<ItemView> items) {
        StringBuilder text = new StringBuilder();
        items.forEach(item -> text.append(item.encode()).append(';'));
        return text.toString();
    }
}
