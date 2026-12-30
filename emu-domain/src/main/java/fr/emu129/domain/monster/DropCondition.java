package fr.emu129.domain.monster;

import java.util.function.Predicate;

import fr.emu129.domain.character.CharacterId;

/** Ce qu'il faut à un joueur pour qu'un objet du monstre puisse lui revenir. */
public sealed interface DropCondition {

    /** Aucune condition : l'objet se partage dans l'équipe, selon la prospection. */
    record None() implements DropCondition {
    }

    /** Viande : seul un Chasseur de ce niveau, une arme de chasse en main, sait la prélever. */
    record HunterLevel(int level) implements DropCondition {
    }

    /** Objet de quête : la quête doit être en cours. */
    record OngoingQuest(int questId) implements DropCondition {
    }

    /** Le joueur doit avoir cet autre objet sur lui. */
    record CarriedItem(int itemTemplateId) implements DropCondition {
    }

    /** Un seul exemplaire à la fois : le joueur ne doit pas en avoir déjà un. */
    record FirstCopy() implements DropCondition {
    }

    /** Un seul exemplaire à la fois, et seulement à qui le mérite, au jugement d'un module. */
    record Deserved(Predicate<CharacterId> judge) implements DropCondition {
    }

    /** Vrai si un joueur n'en gagne jamais deux à la fois. */
    default boolean isUnique() {
        return this instanceof FirstCopy || this instanceof Deserved;
    }

    /** Vrai si chaque joueur concerné tente sa propre chance, au lieu d'un tirage pour toute l'équipe. */
    default boolean isPersonal() {
        return !(this instanceof None);
    }
}
