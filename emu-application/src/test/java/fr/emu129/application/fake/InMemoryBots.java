package fr.emu129.application.fake;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;

import fr.emu129.application.port.out.BotRepository;
import fr.emu129.domain.bot.BotProfile;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.character.Spellbook;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemId;
import fr.emu129.domain.job.CharacterJob;

/** La population de bots telle que la sauvegarde la garderait. */
public final class InMemoryBots implements BotRepository {

    private final Map<CharacterId, BotProfile> bots = new LinkedHashMap<>();

    @Override
    public List<BotProfile> findAll() {
        return List.copyOf(bots.values());
    }

    @Override
    public void add(BotProfile bot) {
        bots.put(bot.character().id(), bot);
    }

    @Override
    public void updateCharacter(PlayerCharacter bot) {
        bots.computeIfPresent(bot.id(), (id, saved) -> saved.with(bot));
    }

    @Override
    public void updateSpellbook(CharacterId bot, Spellbook spellbook) {
        bots.computeIfPresent(bot, (id, saved) -> saved.knowing(spellbook));
    }

    @Override
    public void saveJob(CharacterId bot, CharacterJob job, int position) {
        bots.computeIfPresent(bot, (id, saved) -> saved.practising(job));
    }

    @Override
    public void saveItem(CharacterId owner, Item item) {
        changeItems(owner, items -> {
            items.removeIf(saved -> saved.id().equals(item.id()));
            items.add(item);
            return items;
        });
    }

    @Override
    public void deleteItem(ItemId item) {
        List.copyOf(bots.keySet()).forEach(owner -> changeItems(owner, items -> {
            items.removeIf(saved -> saved.id().equals(item));
            return items;
        }));
    }

    private void changeItems(CharacterId owner, UnaryOperator<List<Item>> change) {
        bots.computeIfPresent(owner, (id, saved) ->
                saved.carrying(new Inventory(change.apply(new ArrayList<>(saved.inventory().items())))));
    }

    @Override
    public void removeAll() {
        bots.clear();
    }
}
