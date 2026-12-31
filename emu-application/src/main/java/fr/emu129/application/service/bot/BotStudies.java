package fr.emu129.application.service.bot;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.random.RandomGenerator;

import fr.emu129.application.port.out.ItemTemplateRepository;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.character.Spellbooks;
import fr.emu129.application.service.game.ExtensionWorld;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.domain.character.BreedProgression;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.SpellSlot;
import fr.emu129.domain.character.Spellbook;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemTemplate;
import fr.emu129.domain.item.UseAction;

/**
 * Un bot qui joue la saison de son serveur : il identifie les objets qui en cachent un autre et apprend les sorts qu'il
 * trouve, comme un joueur. Il n'entre dans aucun bâtiment, donc on ne le voit pas les faire lire. Sans saison, rien à étudier.
 */
public final class BotStudies {

    private static final int WHOLE = 100;
    /** Le reste, il le vend sans l'avoir lu : il a aussi besoin de kamas. */
    private static final int READING_CHANCE = 80;
    private static final int READINGS_PER_VISIT = 10;
    /** Il garde le parchemin qu'il pourra lire dans ce nombre de niveaux. */
    private static final int PATIENCE = 10;

    private final ItemTemplateRepository templates;
    private final ExtensionWorld season;
    private final Inventories inventories;
    private final Spellbooks spellbooks;
    private final PresenceRegistry presence;
    private final RandomGenerator random;

    /** @param templates tous les objets, avec ceux de la saison */
    public BotStudies(ItemTemplateRepository templates, ExtensionWorld season, Inventories inventories,
                      Spellbooks spellbooks, PresenceRegistry presence, RandomGenerator random) {
        this.templates = Objects.requireNonNull(templates, "templates");
        this.season = Objects.requireNonNull(season, "season");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.spellbooks = Objects.requireNonNull(spellbooks, "spellbooks");
        this.presence = Objects.requireNonNull(presence, "presence");
        this.random = Objects.requireNonNull(random, "random");
    }

    boolean isSeasonal(ItemTemplate template) {
        return season.addsItem(template.id());
    }

    /** Ce que vaut cet objet de la saison ; vide s'il ne se vend pas, ou n'est pas de la saison. */
    OptionalLong worthOf(ItemTemplate template) {
        return season.worthOf(template.id());
    }

    /** Identifie puis lit ce qu'il a dans son sac. */
    void study(CharacterId bot) {
        int readings = 0;
        for (Item item : studiable(bot)) {
            Optional<UseAction.GiveOneOf> hidden = actionOf(item.template(), UseAction.GiveOneOf.class);
            for (int copy = 0; hidden.isPresent() && copy < item.quantity() && readings < READINGS_PER_VISIT; copy++) {
                readings++;
                if (random.nextInt(WHOLE) < READING_CHANCE) {
                    identify(bot, item.template(), hidden.get());
                }
            }
        }
        for (Item item : studiable(bot)) {
            for (int copy = 0; copy < item.quantity() && canLearn(bot, item.template()); copy++) {
                learn(bot, item.template());
            }
        }
    }

    private List<Item> studiable(CharacterId bot) {
        return inventories.of(bot).items().stream().filter(item -> isSeasonal(item.template()) && item.canLeaveBag())
                .toList();
    }

    private void identify(CharacterId bot, ItemTemplate page, UseAction.GiveOneOf hidden) {
        templates.findById(hidden.draw(random)).ifPresent(found -> {
            inventories.take(bot, page.id(), 1);
            inventories.give(bot, found, 1, found.roll(random));
        });
    }

    /** Il a le niveau, et ce parchemin lui apprendrait quelque chose. */
    boolean canLearn(CharacterId bot, ItemTemplate template) {
        return template.level() <= levelOf(bot) && teaches(bot, template);
    }

    /** Il le lira bientôt : pas question de le vendre. */
    boolean keeps(CharacterId bot, ItemTemplate template) {
        return isSeasonal(template) && template.level() <= levelOf(bot) + PATIENCE && teaches(bot, template);
    }

    private boolean teaches(CharacterId bot, ItemTemplate template) {
        return isSeasonal(template) && actionOf(template, UseAction.LearnSpell.class)
                .filter(lesson -> rankOf(spellbooks.load(bot), lesson.spellId()) < lesson.maxLevel()).isPresent();
    }

    private void learn(CharacterId bot, ItemTemplate scroll) {
        int spellId = actionOf(scroll, UseAction.LearnSpell.class).orElseThrow().spellId();
        inventories.take(bot, scroll.id(), 1);
        Spellbook known = spellbooks.load(bot);
        Spellbook learned = spellbooks.save(bot, known.teach(spellId, rankOf(known, spellId) + 1));
        if (known.find(spellId).isEmpty() && learned.find(spellId).orElseThrow().position() == SpellSlot.NOT_IN_BAR) {
            tryOut(bot, learned, spellId);
        }
    }

    /** Sa barre est pleine : il essaie son nouveau sort à la place d'un autre, jamais d'un sort de sa classe. */
    private void tryOut(CharacterId bot, Spellbook known, int spellId) {
        BreedProgression breed = spellbooks.progressionOf(characterOf(bot).orElseThrow());
        List<SpellSlot> replaceable = known.slots().stream().filter(slot -> slot.position() != SpellSlot.NOT_IN_BAR
                && breed.spell(slot.spellId()).isEmpty()).toList();
        if (!replaceable.isEmpty()) {
            int cell = replaceable.get(random.nextInt(replaceable.size())).position();
            known.moveTo(spellId, cell).ifPresent(arranged -> spellbooks.save(bot, arranged));
        }
    }

    private Optional<PlayerCharacter> characterOf(CharacterId bot) {
        return presence.find(bot).map(player -> player.character());
    }

    private int levelOf(CharacterId bot) {
        return characterOf(bot).map(character -> character.level().value()).orElse(0);
    }

    private static int rankOf(Spellbook known, int spellId) {
        return known.find(spellId).map(SpellSlot::level).orElse(0);
    }

    private <T extends UseAction> Optional<T> actionOf(ItemTemplate template, Class<T> kind) {
        return templates.findUseActions(template.id()).stream().filter(kind::isInstance).map(kind::cast).findFirst();
    }
}
