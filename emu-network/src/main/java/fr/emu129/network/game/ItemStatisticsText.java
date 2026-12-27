package fr.emu129.network.game;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import fr.emu129.domain.item.ItemEffect;
import fr.emu129.domain.item.ItemSet;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.protocol.outgoing.ItemView;

/**
 * Fichier lang « itemstats » de Dofus Retro : les fourchettes d'effets de chaque modèle d'objet, écrites comme dans
 * l'étal d'un marchand, et les bonus de chaque panoplie selon le nombre d'objets portés. Le client y lit les effets
 * possibles d'un objet et simule une panoplie.
 */
public final class ItemStatisticsText {

    /** Nom du fichier lang. */
    public static final String FILE = "itemstats";

    private ItemStatisticsText() {
    }

    /** ISTA[modèle] = "effets" et ISTB[panoplie] = {e2: "effets", …}, sans ceux qui n'en ont pas. */
    public static String write(Collection<ItemTemplate> templates) {
        StringBuilder text = new StringBuilder("ISTA = new Object();\n");
        templates.stream().filter(template -> !template.effects().isEmpty()).forEach(template -> text.append("ISTA[")
                .append(template.id()).append("] = \"")
                .append(encode(template.effects())).append("\";\n"));
        text.append("ISTB = new Object();\n");
        templates.stream().map(ItemTemplate::itemSet).flatMap(Optional::stream).filter(set -> !set.bonuses().isEmpty())
                .distinct().sorted(Comparator.comparingInt(ItemSet::id)).forEach(set -> text.append("ISTB[")
                        .append(set.id()).append("] = {").append(bonuses(set)).append("};\n"));
        return text.toString();
    }

    private static String bonuses(ItemSet set) {
        return set.bonuses().entrySet().stream()
                .map(bonus -> "e" + bonus.getKey() + ": \"" + encode(bonus.getValue()) + '"')
                .collect(Collectors.joining(", "));
    }

    private static String encode(List<ItemEffect> effects) {
        return ItemView.encodeEffects(InGameMapper.toEffects(effects));
    }
}
