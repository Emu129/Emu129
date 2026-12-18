package fr.emu129.application.service.item;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.random.RandomGenerator;

import fr.emu129.application.port.out.ItemTemplateRepository;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.item.ItemSet;
import fr.emu129.domain.item.ItemTemplate;

/** Objets et kamas donnés à un personnage (récompense d'un PNJ, console des maîtres du jeu…). */
public final class Gifts {

    private final ItemTemplateRepository templates;
    private final Inventories inventories;
    private final RandomGenerator random;

    public Gifts(ItemTemplateRepository templates, Inventories inventories, RandomGenerator random) {
        this.templates = Objects.requireNonNull(templates, "templates");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.random = Objects.requireNonNull(random, "random");
    }

    /**
     * @param perfect jet parfait plutôt qu'un tirage dans les fourchettes
     * @return le modèle donné ; vide s'il n'existe pas
     */
    public Optional<ItemTemplate> giveItem(CharacterId owner, int templateId, int quantity, boolean perfect) {
        Optional<ItemTemplate> template = templates.findById(templateId);
        template.ifPresent(found -> inventories.give(owner, found, quantity,
                perfect ? found.perfectRoll() : found.roll(random)));
        return template;
    }

    /**
     * Donne un exemplaire de chaque objet d'une panoplie.
     *
     * @return la panoplie et les modèles donnés ; vide si elle n'existe pas
     */
    public Optional<GivenItemSet> giveItemSet(CharacterId owner, int setId, boolean perfect) {
        return templates.findItemSet(setId).map(set -> new GivenItemSet(set, set.templateIds().stream()
                .flatMap(templateId -> giveItem(owner, templateId, 1, perfect).stream()).toList()));
    }

    /** Panoplie donnée, avec les modèles effectivement trouvés. */
    public record GivenItemSet(ItemSet set, List<ItemTemplate> templates) {
        public GivenItemSet {
            templates = List.copyOf(templates);
        }
    }

    public void giveKamas(CharacterId owner, long amount) {
        inventories.giveKamas(owner, amount);
    }
}
