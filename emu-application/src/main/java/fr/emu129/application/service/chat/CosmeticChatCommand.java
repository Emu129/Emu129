package fr.emu129.application.service.chat;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.in.chat.ChatCommandReply;
import fr.emu129.application.port.in.chat.ChatCommandReply.Line;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.service.chat.ChatCommandService.Audience;
import fr.emu129.application.service.chat.ChatCommandService.ChatCommand;
import fr.emu129.application.service.item.CosmeticItems;
import fr.emu129.application.service.item.CosmeticItems.WornCosmetic;
import fr.emu129.domain.item.EquipmentSlot;

/**
 * « !apparat » : un joueur voit les objets d'apparat appliqués à ce qu'il porte, et les retire pour les remettre
 * dans son sac (« !apparat retirer coiffe », ou « !apparat retirer » pour tous). On applique un objet d'apparat en
 * l'utilisant depuis son sac.
 */
public final class CosmeticChatCommand {

    private static final String USAGE = "!apparat [retirer [coiffe|cape|bouclier|familier|amulette]]";
    private static final String REMOVE = "RETIRER";
    private static final Map<String, EquipmentSlot> SLOTS = Map.of(
            "COIFFE", EquipmentSlot.HAT, "CHAPEAU", EquipmentSlot.HAT, "CAPE", EquipmentSlot.CAPE,
            "BOUCLIER", EquipmentSlot.SHIELD, "FAMILIER", EquipmentSlot.PET, "AMULETTE", EquipmentSlot.AMULET);

    private final CosmeticItems cosmetics;

    public CosmeticChatCommand(CosmeticItems cosmetics) {
        this.cosmetics = Objects.requireNonNull(cosmetics, "cosmetics");
    }

    public ChatCommand command() {
        return new ChatCommand("APPARAT", USAGE, "voir et retirer tes objets d'apparat", Audience.EVERYONE,
                this::run);
    }

    /** Alias de la commande, que !help ne liste pas. */
    public static String[] aliases() {
        return new String[] {"APPARATS", "COSMETIC", "COSMETIQUE"};
    }

    private ChatCommandReply run(OnlinePlayer player, List<String> arguments) {
        if (arguments.isEmpty()) {
            return list(player);
        }
        if (!normalized(arguments.getFirst()).equals(REMOVE) || arguments.size() > 2) {
            return ChatCommandReply.of(Line.chat("Usage : " + USAGE));
        }
        List<EquipmentSlot> slots;
        if (arguments.size() == 2) {
            EquipmentSlot slot = SLOTS.get(normalized(arguments.get(1)));
            if (slot == null) {
                return ChatCommandReply.of(Line.chat("Usage : " + USAGE));
            }
            slots = List.of(slot);
        } else {
            slots = cosmetics.worn(player.character().id()).stream().map(WornCosmetic::slot).toList();
        }
        List<Line> lines = new ArrayList<>();
        for (EquipmentSlot slot : slots) {
            Optional<WornCosmetic> removed = cosmetics.remove(player.character().id(), slot);
            removed.ifPresent(worn -> lines.add(Line.chat("« " + worn.cosmetic() + " » retiré de « "
                    + worn.host().template().name() + " » et rangé dans ton sac.")));
        }
        if (lines.isEmpty()) {
            lines.add(Line.chat("Aucun objet d'apparat à retirer."));
        }
        return new ChatCommandReply(lines, Optional.empty());
    }

    private ChatCommandReply list(OnlinePlayer player) {
        List<WornCosmetic> worn = cosmetics.worn(player.character().id());
        if (worn.isEmpty()) {
            return ChatCommandReply.of(Line.chat("Aucun objet d'apparat appliqué. Utilise un objet d'apparat "
                    + "depuis ton sac pour donner son apparence à l'objet porté au même emplacement."));
        }
        List<Line> lines = new ArrayList<>();
        lines.add(Line.chat("Tes objets d'apparat :"));
        worn.forEach(cosmetic -> lines.add(Line.chat("« " + cosmetic.host().template().name() + " » a l'apparence de « "
                + cosmetic.cosmetic() + " »")));
        lines.add(Line.chat("Tape !apparat retirer [emplacement] pour les remettre dans ton sac."));
        return new ChatCommandReply(lines, Optional.empty());
    }

    /** En majuscules, sans accents. */
    private static String normalized(String word) {
        return Normalizer.normalize(word, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toUpperCase(Locale.ROOT);
    }
}
