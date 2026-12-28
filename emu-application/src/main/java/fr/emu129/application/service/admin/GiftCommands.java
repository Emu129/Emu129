package fr.emu129.application.service.admin;

import static fr.emu129.application.service.admin.Replies.number;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.in.admin.ConsoleReply;
import fr.emu129.application.port.in.admin.ConsoleReply.ConsoleLine;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.service.character.Progressions;
import fr.emu129.application.service.item.Gifts;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.item.ItemSet;

/** Commandes de la console qui donnent des objets, des panoplies et des kamas. */
public final class GiftCommands implements ConsoleCommands {

    static final int MAX_QUANTITY = 100_000;
    /** Exemplaires d'une panoplie donnés d'un coup au plus. */
    static final int MAX_SET_COPIES = 10;

    private final Gifts gifts;
    private final Progressions progressions;

    public GiftCommands(Gifts gifts, Progressions progressions) {
        this.gifts = Objects.requireNonNull(gifts, "gifts");
        this.progressions = Objects.requireNonNull(progressions, "progressions");
    }

    @Override
    public List<ConsoleCommand> commands() {
        return List.of(
                ConsoleCommand.of("ITEM", "ITEM <numéro> [quantité] [MAX] [personnage]",
                        "donner un objet par son numéro (à toi par défaut), rangé dans le sac (MAX : jet parfait)",
                        this::giveItem, "OBJET"),
                ConsoleCommand.of("ITEMSET", "ITEMSET <numéro|nom> [MAX] [personnage]",
                        "donner tous les objets d'une panoplie, ou chercher une panoplie par son nom",
                        this::giveItemSet, "PANOPLIE"),
                ConsoleCommand.of("ITEMSETOF", "ITEMSETOF <objet> [exemplaires] [MAX] [personnage]",
                        "donner la panoplie dont fait partie un objet (panel : choix de l'objet dans la liste du client)",
                        this::giveItemSetOf),
                ConsoleCommand.of("KAMAS", "KAMAS <montant> [personnage]", "donner des kamas (à toi par défaut)",
                        this::giveKamas));
    }

    private ConsoleReply giveItem(OnlinePlayer admin, List<String> arguments) {
        List<String> words = new ArrayList<>(arguments);
        Optional<String> recipientName = recipientName(words);
        boolean perfect = !words.isEmpty() && words.getLast().equalsIgnoreCase("MAX");
        if (perfect) {
            words.removeLast();
        }
        Optional<Integer> templateId = words.isEmpty() ? Optional.empty() : number(words.getFirst());
        int quantity = words.size() < 2 ? 1 : number(words.get(1)).orElse(0);
        if (templateId.isEmpty() || words.size() > 2 || quantity < 1 || quantity > MAX_QUANTITY) {
            return ConsoleReply.of(ConsoleLine.error("Usage : ITEM <numéro> [quantité 1 à " + MAX_QUANTITY
                    + "] [MAX] [personnage]"));
        }
        Optional<PlayerCharacter> recipient = recipient(admin, recipientName);
        if (recipient.isEmpty()) {
            return ConsoleReply.of(ConsoleLine.error("Aucun personnage nommé " + recipientName.orElseThrow() + "."));
        }
        return gifts.giveItem(recipient.get().id(), templateId.get(), quantity, perfect)
                .map(template -> ConsoleReply.of(ConsoleLine.success(quantity + " × " + template.name() + " ("
                        + template.id() + ")" + (perfect ? ", jet parfait" : "") + " dans le sac de "
                        + recipient.get().name().value() + ".")))
                .orElseGet(() -> ConsoleReply.of(ConsoleLine.error("Aucun objet numéro " + templateId.get() + ".")));
    }

    /** ITEMSET &lt;numéro&gt; [MAX] [personnage], ou ITEMSET &lt;nom&gt; pour chercher une panoplie. */
    private ConsoleReply giveItemSet(OnlinePlayer admin, List<String> arguments) {
        String usage = "Usage : ITEMSET <numéro> [MAX] [personnage], ou ITEMSET <nom> pour chercher";
        if (arguments.isEmpty()) {
            return ConsoleReply.of(ConsoleLine.error(usage));
        }
        Optional<Integer> setId = number(arguments.getFirst());
        if (setId.isEmpty()) {
            List<ItemSet> found = gifts.findSetsNamed(String.join(" ", arguments));
            if (found.isEmpty()) {
                return ConsoleReply.of(ConsoleLine.error("Aucune panoplie ne contient « " + String.join(" ", arguments)
                        + " »."));
            }
            return new ConsoleReply(found.stream()
                    .map(set -> ConsoleLine.info(set.id() + " : " + set.name() + " (" + set.templateIds().size()
                            + " objets)"))
                    .toList(), Optional.empty());
        }
        List<String> words = new ArrayList<>(arguments.subList(1, arguments.size()));
        Optional<String> recipientName = recipientName(words);
        boolean perfect = !words.isEmpty() && words.getLast().equalsIgnoreCase("MAX");
        if (perfect) {
            words.removeLast();
        }
        if (!words.isEmpty()) {
            return ConsoleReply.of(ConsoleLine.error(usage));
        }
        Optional<PlayerCharacter> recipient = recipient(admin, recipientName);
        if (recipient.isEmpty()) {
            return ConsoleReply.of(ConsoleLine.error("Aucun personnage nommé " + recipientName.orElseThrow() + "."));
        }
        return gifts.giveSet(recipient.get().id(), setId.get(), perfect)
                .map(set -> ConsoleReply.of(ConsoleLine.success(set.name() + " (" + set.templateIds().size()
                        + " objets" + (perfect ? ", jets parfaits" : "") + ") dans le sac de "
                        + recipient.get().name().value() + ".")))
                .orElseGet(() -> ConsoleReply.of(ConsoleLine.error("Aucune panoplie numéro " + setId.get() + ".")));
    }

    /** ITEMSETOF &lt;objet&gt; [exemplaires] [MAX] [personnage] : la panoplie d'un objet choisi dans la liste. */
    private ConsoleReply giveItemSetOf(OnlinePlayer admin, List<String> arguments) {
        List<String> words = new ArrayList<>(arguments);
        Optional<String> recipientName = recipientName(words);
        boolean perfect = !words.isEmpty() && words.getLast().equalsIgnoreCase("MAX");
        if (perfect) {
            words.removeLast();
        }
        Optional<Integer> templateId = words.isEmpty() ? Optional.empty() : number(words.getFirst());
        int copies = words.size() < 2 ? 1 : number(words.get(1)).orElse(0);
        if (templateId.isEmpty() || words.size() > 2 || copies < 1 || copies > MAX_SET_COPIES) {
            return ConsoleReply.of(ConsoleLine.error("Usage : ITEMSETOF <objet> [exemplaires 1 à " + MAX_SET_COPIES
                    + "] [MAX] [personnage]"));
        }
        List<ItemSet> sets = gifts.findSetsContaining(templateId.get());
        if (sets.isEmpty()) {
            return ConsoleReply.of(ConsoleLine.error("L'objet " + templateId.get()
                    + " ne fait partie d'aucune panoplie."));
        }
        Optional<PlayerCharacter> recipient = recipient(admin, recipientName);
        if (recipient.isEmpty()) {
            return ConsoleReply.of(ConsoleLine.error("Aucun personnage nommé " + recipientName.orElseThrow() + "."));
        }
        ItemSet set = sets.getFirst();
        gifts.giveSet(recipient.get().id(), set, copies, perfect);
        return ConsoleReply.of(ConsoleLine.success((copies > 1 ? copies + " × " : "") + set.name() + " ("
                + set.templateIds().size() + " objets" + (perfect ? ", jets parfaits" : "") + ") dans le sac de "
                + recipient.get().name().value() + "."));
    }

    private ConsoleReply giveKamas(OnlinePlayer admin, List<String> arguments) {
        Optional<Long> amount = arguments.isEmpty() || arguments.size() > 2
                ? Optional.empty()
                : longNumber(arguments.getFirst());
        if (amount.isEmpty() || amount.get() <= 0) {
            return ConsoleReply.of(ConsoleLine.error("Usage : KAMAS <montant> [personnage]"));
        }
        Optional<String> name = arguments.size() == 2 ? Optional.of(arguments.get(1)) : Optional.empty();
        Optional<PlayerCharacter> recipient = recipient(admin, name);
        if (recipient.isEmpty()) {
            return ConsoleReply.of(ConsoleLine.error("Aucun personnage nommé " + name.orElseThrow() + "."));
        }
        gifts.giveKamas(recipient.get().id(), amount.get());
        return ConsoleReply.of(ConsoleLine.success(amount.get() + " kamas donnés à " + recipient.get().name().value()
                + "."));
    }

    /**
     * Retire des mots le nom du personnage visé, s'il est écrit à la fin : ni un nombre ni MAX.
     *
     * @return le nom ; vide si la commande vise le maître du jeu
     */
    private static Optional<String> recipientName(List<String> words) {
        if (words.size() < 2) {
            return Optional.empty();
        }
        String last = words.getLast();
        if (last.equalsIgnoreCase("MAX") || longNumber(last).isPresent()) {
            return Optional.empty();
        }
        return Optional.of(words.removeLast());
    }

    private Optional<PlayerCharacter> recipient(OnlinePlayer admin, Optional<String> name) {
        return name.isPresent() ? progressions.findByName(name.get()) : Optional.of(admin.character());
    }

    private static Optional<Long> longNumber(String text) {
        try {
            return Optional.of(Long.parseLong(text));
        } catch (NumberFormatException exception) {
            return Optional.empty();
        }
    }
}
