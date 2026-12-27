package fr.emu129.application.port.out;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import fr.emu129.domain.character.MapPosition;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.guild.GuildId;
import fr.emu129.domain.guild.TaxCollector;
import fr.emu129.domain.guild.TaxCollectorId;
import fr.emu129.domain.guild.TaxCollectorName;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.Item;
import fr.emu129.domain.item.ItemDraft;
import fr.emu129.domain.item.ItemId;

/** Les percepteurs posés et ce qu'ils ont récolté, dans la sauvegarde. Une carte en a un au plus. */
public interface TaxCollectorRepository {

    Optional<TaxCollector> find(TaxCollectorId id);

    Optional<TaxCollector> onMap(int mapId);

    /** Du plus ancien au plus récent. */
    List<TaxCollector> ofGuild(GuildId guildId);

    TaxCollector add(GuildId guildId, TaxCollectorName name, PlayerCharacter owner, MapPosition position,
                     Instant hiredAt);

    /** Il disparaît avec ses objets. */
    void remove(TaxCollectorId id);

    void updateGains(TaxCollectorId id, long experience, long kamas);

    /** Ses objets ; ceux au modèle disparu sont ignorés. */
    Inventory itemsOf(TaxCollectorId id);

    Item addItem(TaxCollectorId id, ItemDraft draft);

    void updateItemQuantity(ItemId id, int quantity);

    void removeItem(ItemId id);

    /** Quand un percepteur pourra de nouveau être posé sur cette carte ; vide s'il n'en est parti aucun. */
    Optional<Instant> restEndOn(int mapId);

    void restOn(int mapId, Instant until);
}
