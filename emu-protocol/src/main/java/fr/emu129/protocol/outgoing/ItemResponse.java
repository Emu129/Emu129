package fr.emu129.protocol.outgoing;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/** L'inventaire : objets portés, panoplies, équipements enregistrés et raccourcis. */
public sealed interface ItemResponse extends ServerMessage {

    /** OAKO : un objet apparaît dans l'inventaire. */
    record ItemAdded(ItemView item) implements ItemResponse {
        public ItemAdded {
            Objects.requireNonNull(item, "item");
        }

        @Override
        public String encode() {
            return "OAKO" + item.encode();
        }
    }

    /** OCK : un objet de l'inventaire change (effets d'un objet vivant…) ; le client le remplace. */
    record ItemChanged(ItemView item) implements ItemResponse {
        public ItemChanged {
            Objects.requireNonNull(item, "item");
        }

        @Override
        public String encode() {
            return "OCK" + item.encode();
        }
    }

    /** OQ id|quantité : le nombre d'exemplaires d'un objet change. */
    record ItemQuantityChanged(long itemId, int quantity) implements ItemResponse {
        @Override
        public String encode() {
            return "OQ" + itemId + '|' + quantity;
        }
    }

    /** OM id|position : un objet change de place ; position vide pour le sac. */
    record ItemMoved(long itemId, int position) implements ItemResponse {
        @Override
        public String encode() {
            return "OM" + itemId + '|' + (position < 0 ? "" : String.valueOf(position));
        }
    }

    /** OR id : un objet disparaît de l'inventaire. */
    record ItemRemoved(long itemId) implements ItemResponse {
        @Override
        public String encode() {
            return "OR" + itemId;
        }
    }

    /**
     * OS : panoplie dont le personnage porte des objets. « OS+id|modèles portés séparés par ;|bonus » (effets comme
     * ceux d'un objet), ou « OS-id » quand il n'en porte plus aucun.
     */
    record ItemSetChanged(int setId, List<Integer> wornTemplateIds, List<ItemView.Effect> bonus)
            implements ItemResponse {
        public ItemSetChanged {
            wornTemplateIds = List.copyOf(wornTemplateIds);
            bonus = List.copyOf(bonus);
        }

        @Override
        public String encode() {
            if (wornTemplateIds.isEmpty()) {
                return "OS-" + setId;
            }
            StringBuilder message = new StringBuilder("OS+").append(setId).append('|');
            for (int i = 0; i < wornTemplateIds.size(); i++) {
                if (i > 0) {
                    message.append(';');
                }
                message.append(wornTemplateIds.get(i));
            }
            return message.append('|').append(ItemView.encodeEffects(bonus)).toString();
        }
    }

    /** OAE : action sur un objet refusée. */
    record ItemRefused(Reason reason) implements ItemResponse {

        public enum Reason {
            /** Niveau insuffisant pour porter l'objet. */
            LEVEL_TOO_LOW("L"),
            /** Objet déjà porté (Dofus en double…). */
            ALREADY_EQUIPPED("A"),
            /** Plus assez de pods. */
            INVENTORY_FULL("F"),
            /** Toute autre impossibilité. */
            OTHER("");

            private final String code;

            Reason(String code) {
                this.code = code;
            }
        }

        public ItemRefused {
            Objects.requireNonNull(reason, "reason");
        }

        @Override
        public String encode() {
            return "OAE" + reason.code;
        }
    }

    /** ODE : l'objet ne se pose pas au sol. */
    record DropRefused(boolean noRoom) implements ItemResponse {
        @Override
        public String encode() {
            return noRoom ? "ODEF" : "ODEE";
        }
    }

    /**
     * xC&lt;ensemble&gt;|&lt;icône&gt;|&lt;nom&gt;|&lt;objets&gt; : un ensemble d'équipement rapide (format du module
     * RapidStuff de Dofus Retro). Les objets s'écrivent comme dans l'inventaire.
     */
    record EquipmentSetContent(int number, int icon, String name, List<ItemView> items) implements ItemResponse {

        public EquipmentSetContent {
            Objects.requireNonNull(name, "name");
            items = List.copyOf(items);
        }

        @Override
        public String encode() {
            return "xC" + number + '|' + icon + '|' + name + '|' + ItemView.encodeAll(items);
        }
    }

    /** xC&lt;ensemble&gt;|0 : cet emplacement d'ensemble est vide. */
    record EquipmentSetEmpty(int number) implements ItemResponse {
        @Override
        public String encode() {
            return "xC" + number + "|0";
        }
    }

    /**
     * xL&lt;ensemble&gt;|&lt;modèle&gt;,… : l'ensemble vient d'être équipé, sauf les objets de ces modèles (propre au client
     * Emu129).
     */
    record EquipmentSetEquipped(int number, List<Integer> missingTemplates) implements ItemResponse {

        public EquipmentSetEquipped {
            missingTemplates = List.copyOf(missingTemplates);
        }

        @Override
        public String encode() {
            return "xL" + number + '|' + missingTemplates.stream().map(String::valueOf)
                    .collect(Collectors.joining(","));
        }
    }

    /**
     * OrA&lt;case&gt;;&lt;modèle&gt;;0;&lt;effets&gt; : une case de la barre d'objets (Dofus Retro). Le 0 est le type du
     * raccourci, un objet.
     */
    record ItemShortcutContent(int position, int templateId, List<ItemView.Effect> effects)
            implements ItemResponse {

        public ItemShortcutContent {
            effects = List.copyOf(effects);
        }

        @Override
        public String encode() {
            return "OrA" + position + ';' + templateId + ";0;" + ItemView.encodeEffects(effects);
        }
    }

    /** OrR&lt;case&gt; : cette case de la barre d'objets est vide. */
    record ItemShortcutRemoved(int position) implements ItemResponse {
        @Override
        public String encode() {
            return "OrR" + position;
        }
    }
}
