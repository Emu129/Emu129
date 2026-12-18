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
     * @return la panoplie donnée ; vide si elle n'existe pas
     */
    public Optional<ItemSet> giveSet(CharacterId owner, int setId, boolean perfect) {
        Optional<ItemSet> set = templates.findSet(setId);
        set.ifPresent(found -> found.templateIds().forEach(templateId -> giveItem(owner, templateId, 1, perfect)));
        return set;
    }

    /** Panoplies dont le nom contient ce texte. */
    public List<ItemSet> findSetsNamed(String text) {
        return templates.findSetsNamed(text);
    }

    public void giveKamas(CharacterId owner, long amount) {
        inventories.giveKamas(owner, amount);
    }
}
