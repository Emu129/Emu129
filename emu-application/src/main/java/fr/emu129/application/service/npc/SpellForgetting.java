package fr.emu129.application.service.npc;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import fr.emu129.application.port.out.CharacterNotification;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.character.Progressions;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.npc.AnswerAction;

/** L'oubli d'un sort chez un PNJ : le joueur choisit lequel dans une fenêtre, et ne paie qu'à ce moment. */
public final class SpellForgetting {

    private final PresenceRegistry presence;
    private final Progressions progressions;
    private final Passages passages;
    private final Map<CharacterId, Optional<AnswerAction.Pay>> choosing = new ConcurrentHashMap<>();

    public SpellForgetting(PresenceRegistry presence, Progressions progressions, Passages passages) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.progressions = Objects.requireNonNull(progressions, "progressions");
        this.passages = Objects.requireNonNull(passages, "passages");
    }

    /** @param price ce que coûtera le sort choisi ; vide si c'est gratuit */
    void open(CharacterId characterId, Optional<AnswerAction.Pay> price) {
        presence.find(characterId).ifPresent(player -> {
            choosing.put(characterId, price);
            player.connection().notify(new CharacterNotification.SpellForgettingOpened());
        });
    }

    /** @return faux si le PNJ ne le lui propose pas, s'il n'a plus de quoi payer ou si ce sort ne s'oublie pas */
    boolean forgetSpell(CharacterId characterId, int spellId) {
        Optional<AnswerAction.Pay> price = choosing.remove(characterId);
        if (price == null || price.filter(cost -> !passages.canPay(characterId, cost)).isPresent()
                || !progressions.forgetSpell(characterId, spellId)) {
            return false;
        }
        price.ifPresent(cost -> passages.pay(characterId, cost));
        return true;
    }

    void cancel(CharacterId characterId) {
        choosing.remove(characterId);
    }
}
