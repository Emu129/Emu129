package fr.emu129.application.service.npc;

import java.util.Objects;

import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.service.character.Allegiances;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.item.Wearers;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.item.ItemConditions;
import fr.emu129.domain.item.Wearer;

/** Conditions des dialogues, écrites comme celles des objets : à qui une réponse ou une question s'adresse. */
public final class DialogConditions {

    private final Inventories inventories;
    private final Wearers wearers;
    private final Allegiances allegiances;

    public DialogConditions(Inventories inventories, Wearers wearers, Allegiances allegiances) {
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.wearers = Objects.requireNonNull(wearers, "wearers");
        this.allegiances = Objects.requireNonNull(allegiances, "allegiances");
    }

    public boolean areMetBy(OnlinePlayer player, ItemConditions conditions) {
        if (conditions.isEmpty()) {
            return true;
        }
        CharacterId id = player.character().id();
        Wearer wearer = wearers.of(player).withAllegiance(allegiances.viewOf(id));
        return inventories.of(id).meetsConditions(conditions, wearer);
    }
}
