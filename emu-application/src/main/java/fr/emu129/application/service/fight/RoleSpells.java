package fr.emu129.application.service.fight;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;

import fr.emu129.application.port.out.CharacterNotification;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.domain.character.SpellSlot;
import fr.emu129.domain.character.Spellbook;
import fr.emu129.domain.fight.Combatant;
import fr.emu129.domain.fight.Fighter;

/** Les sorts de celui qui joue le rôle d'un autre, dans sa barre à la place des siens. */
final class RoleSpells {

    private RoleSpells() {
    }

    static boolean playsARole(Fighter fighter) {
        return fighter.combatant() instanceof Combatant.Player player && player.role().isPresent();
    }

    /** Montre au joueur les sorts de son rôle, s'il en a un. */
    static void show(Fighter fighter, OnlinePlayer player) {
        if (!playsARole(fighter)) {
            return;
        }
        List<SpellSlot> slots = new ArrayList<>();
        new TreeMap<>(fighter.spells()).forEach((spell, level) ->
                slots.add(new SpellSlot(spell, level.grade(), slots.size() + 1)));
        player.connection().notify(new CharacterNotification.SpellsChanged(new Spellbook(slots)));
    }
}
