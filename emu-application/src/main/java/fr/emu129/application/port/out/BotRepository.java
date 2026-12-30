package fr.emu129.application.port.out;

import java.util.List;

import fr.emu129.domain.bot.BotProfile;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Spellbook;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemId;
import fr.emu129.domain.job.CharacterJob;

/** La population de bots de ce serveur, gardée à part des joueurs. */
public interface BotRepository {

    List<BotProfile> findAll();

    void add(BotProfile bot);

    void updateCharacter(PlayerCharacter bot);

    void updateSpellbook(CharacterId bot, Spellbook spellbook);

    /** @param position sa place dans le livre des métiers */
    void saveJob(CharacterId bot, CharacterJob job, int position);

    /** Nouveau ou changé. */
    void saveItem(CharacterId owner, Item item);

    void deleteItem(ItemId item);

    /** Toute la population disparaît, avec ce qu'elle possède. */
    void removeAll();
}
