package fr.emu129.application.service.admin;

import static fr.emu129.application.service.admin.Replies.error;
import static fr.emu129.application.service.admin.Replies.number;
import static fr.emu129.application.service.admin.Replies.success;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.in.admin.ConsoleReply;
import fr.emu129.application.port.out.CharacterNotification;
import fr.emu129.application.port.out.CombatDataRepository;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.character.Progressions;
import fr.emu129.application.service.character.Spellbooks;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Spellbook;
import fr.emu129.domain.spell.Spell;

/**
 * Commandes de la console sur la progression d'un personnage (toi par défaut, sinon par son nom, en jeu ou non) :
 * points de caractéristiques, points de sorts, sorts appris, remises à zéro.
 */
public final class CharacterCommands implements ConsoleCommands {

    /** Assez pour tous les points de 200 niveaux, sans risque de débordement. */
    static final int MAX_POINTS = 100_000;

    private final Progressions progressions;
    private final Spellbooks spellbooks;
    private final CombatDataRepository combat;
    private final PresenceRegistry presence;

    public CharacterCommands(Progressions progressions, Spellbooks spellbooks, CombatDataRepository combat,
                             PresenceRegistry presence) {
        this.progressions = Objects.requireNonNull(progressions, "progressions");
        this.spellbooks = Objects.requireNonNull(spellbooks, "spellbooks");
        this.combat = Objects.requireNonNull(combat, "combat");
        this.presence = Objects.requireNonNull(presence, "presence");
    }

    @Override
    public List<ConsoleCommand> commands() {
        return List.of(
                ConsoleCommand.of("CAPITAL", "CAPITAL <points> [personnage]",
                        "donner (ou retirer) des points de caractéristiques", this::characteristicPoints),
                ConsoleCommand.of("SPELLPOINT", "SPELLPOINT <points> [personnage]",
                        "donner (ou retirer) des points de sorts", this::spellPoints, "SPELLPOINTS"),
                ConsoleCommand.of("LEARNSPELL", "LEARNSPELL <sort> [niveau] [personnage]",
                        "apprendre un sort, de sa classe ou non, à un niveau (1 par défaut)", this::learnSpell),
                ConsoleCommand.of("RESTAT", "RESTAT [personnage]",
                        "remettre à zéro les caractéristiques (sauf parchemins) et rendre tous les points du niveau",
                        this::resetCharacteristics),
                ConsoleCommand.of("SPELLRESTAT", "SPELLRESTAT [personnage]",
                        "remettre les sorts de la classe au niveau 1 et rendre tous les points de sorts du niveau",
                        this::resetSpells, "RESTATSPELL"));
    }

    /** CAPITAL &lt;points&gt; [personnage] : points de caractéristiques en plus (ou en moins). */
    ConsoleReply characteristicPoints(OnlinePlayer admin, List<String> arguments) {
        return givePoints(admin, arguments, "CAPITAL", true);
    }

    /** SPELLPOINT &lt;points&gt; [personnage] : points de sorts en plus (ou en moins). */
    ConsoleReply spellPoints(OnlinePlayer admin, List<String> arguments) {
        return givePoints(admin, arguments, "SPELLPOINT", false);
    }

    private ConsoleReply givePoints(OnlinePlayer admin, List<String> arguments, String name,
                                    boolean characteristics) {
        Optional<Integer> points = arguments.isEmpty() || arguments.size() > 2 ? Optional.empty()
                : number(arguments.getFirst()).filter(value -> Math.abs(value) <= MAX_POINTS && value != 0);
        if (points.isEmpty()) {
            return error("Usage : " + name + " <points, négatif pour en retirer> [personnage]");
        }
        Optional<PlayerCharacter> target = target(admin, arguments, 1);
        if (target.isEmpty()) {
            return error("Aucun personnage nommé " + arguments.get(1) + ".");
        }
        PlayerCharacter changed = characteristics
                ? target.get().gainingPoints(points.get(), 0)
                : target.get().gainingPoints(0, points.get());
        progressions.save(changed);
        progressions.showSheet(changed.id());
        int total = characteristics ? changed.progress().characteristicPoints() : changed.progress().spellPoints();
        return success(changed.name().value() + " a maintenant " + total
                + (characteristics ? " points de caractéristiques." : " points de sorts."));
    }

    /** RESTAT [personnage] : caractéristiques remises à zéro, tous les points de son niveau rendus. */
    ConsoleReply resetCharacteristics(OnlinePlayer admin, List<String> arguments) {
        if (arguments.size() > 1) {
            return error("Usage : RESTAT [personnage]");
        }
        Optional<PlayerCharacter> target = target(admin, arguments, 0);
        if (target.isEmpty()) {
            return error("Aucun personnage nommé " + arguments.getFirst() + ".");
        }
        return progressions.resetCharacteristics(target.get().id())
                .map(reset -> success("Caractéristiques de " + reset.name().value() + " remises à zéro : "
                        + reset.progress().characteristicPoints() + " points de caractéristiques à répartir."))
                .orElseGet(() -> error("Personnage introuvable."));
    }

    /** SPELLRESTAT [personnage] : sorts de sa classe remis au niveau 1, tous les points de son niveau rendus. */
    ConsoleReply resetSpells(OnlinePlayer admin, List<String> arguments) {
        if (arguments.size() > 1) {
            return error("Usage : SPELLRESTAT [personnage]");
        }
        Optional<PlayerCharacter> target = target(admin, arguments, 0);
        if (target.isEmpty()) {
            return error("Aucun personnage nommé " + arguments.getFirst() + ".");
        }
        return progressions.resetSpells(target.get().id())
                .map(reset -> success("Sorts de " + reset.name().value() + " remis au niveau 1 : "
                        + reset.progress().spellPoints() + " points de sorts à répartir."))
                .orElseGet(() -> error("Personnage introuvable."));
    }

    /** LEARNSPELL &lt;sort&gt; [niveau] [personnage] : apprendre un sort, de sa classe ou non. */
    ConsoleReply learnSpell(OnlinePlayer admin, List<String> arguments) {
        String usage = "Usage : LEARNSPELL <sort> [niveau 1 à " + Spell.MAX_LEVEL + "] [personnage]";
        Optional<Integer> spellId = arguments.isEmpty() || arguments.size() > 3 ? Optional.empty()
                : number(arguments.getFirst());
        if (spellId.isEmpty()) {
            return error(usage);
        }
        int next = 1;
        int grade = 1;
        if (arguments.size() > 1 && number(arguments.get(1)).isPresent()) {
            grade = number(arguments.get(1)).get();
            next = 2;
        }
        if (arguments.size() > next + 1) {
            return error(usage);
        }
        // Le sort 0 est le coup de poing : il existe dans les données mais ne s'apprend pas.
        Optional<Spell> spell = spellId.get() > 0 ? combat.findSpell(spellId.get()) : Optional.empty();
        if (spell.isEmpty()) {
            return error("Aucun sort numéro " + spellId.get() + ".");
        }
        if (spell.get().level(grade).isEmpty()) {
            return error(spell.get().name() + " (" + spell.get().id() + ") a les niveaux 1 à "
                    + spell.get().maxLevel() + ".");
        }
        Optional<PlayerCharacter> target = target(admin, arguments, next);
        if (target.isEmpty()) {
            return error("Aucun personnage nommé " + arguments.get(next) + ".");
        }
        PlayerCharacter character = target.get();
        boolean known = spellbooks.load(character.id()).find(spell.get().id()).isPresent();
        Spellbook taught = spellbooks.load(character.id()).teach(spell.get().id(), grade);
        spellbooks.save(character.id(), taught);
        presence.find(character.id()).ifPresent(player -> {
            player.connection().notify(new CharacterNotification.SpellsChanged(
                    spellbooks.shown(character.id(), taught)));
            if (!known) {
                player.connection().notify(new CharacterNotification.SpellLearned(spell.get().id()));
            }
        });
        return success(character.name().value() + " connaît " + spell.get().name() + " (" + spell.get().id()
                + ") au niveau " + grade + ".");
    }

    /** Le personnage nommé à cette position des arguments, ou le maître du jeu s'il n'y en a pas. */
    private Optional<PlayerCharacter> target(OnlinePlayer admin, List<String> arguments, int position) {
        return arguments.size() > position
                ? progressions.findByName(arguments.get(position))
                : progressions.find(admin.character().id());
    }
}
