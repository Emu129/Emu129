package fr.emu129.application.service.social;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import fr.emu129.application.port.out.EmoteRepository;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.OnlinePlayer;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.social.Emotes;
import fr.emu129.domain.social.GearEmote;

/**
 * Les attitudes d'un personnage : celles qu'il a apprises, celles que donne son équipement tant qu'il le porte, et
 * l'aura de puissance à partir du niveau 100.
 */
public final class KnownEmotes {

    private final PresenceRegistry presence;
    private final EmoteRepository emotes;
    private final Inventories inventories;
    private final List<GearEmote> gear;

    public KnownEmotes(PresenceRegistry presence, EmoteRepository emotes, Inventories inventories,
                       List<GearEmote> gear) {
        this.presence = Objects.requireNonNull(presence, "presence");
        this.emotes = Objects.requireNonNull(emotes, "emotes");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.gear = List.copyOf(gear);
    }

    /** Celles d'un joueur en jeu ; hors du jeu, celle de tout le monde. */
    public Emotes of(CharacterId characterId) {
        return presence.find(characterId).map(player -> of(player, inventories.of(characterId)))
                .orElse(Emotes.STARTING);
    }

    private Emotes of(OnlinePlayer player, Inventory inventory) {
        Set<Integer> known = new HashSet<>(emotes.learned(player.character().id()));
        if (player.character().level().value() >= Emotes.POWER_AURA_LEVEL) {
            known.add(Emotes.POWER_AURA);
        }
        Set<Integer> worn = inventory.wornTemplateIds();
        gear.stream().filter(emote -> emote.isGivenBy(worn)).forEach(emote -> known.add(emote.emoteId()));
        return Emotes.STARTING.with(known);
    }

    public boolean hasLearned(CharacterId characterId, int emoteId) {
        return Emotes.STARTING.with(emotes.learned(characterId)).knows(emoteId);
    }

    /** Lui apprend cette attitude pour toujours ; rien ne change s'il la connaît. */
    public void learn(CharacterId characterId, int emoteId) {
        if (hasLearned(characterId, emoteId) || !emotes.learn(characterId, emoteId)) {
            return;
        }
        show(characterId);
        presence.find(characterId).ifPresent(player ->
                player.connection().notify(new GameNotification.EmoteLearned(emoteId)));
    }

    /** Il vient d'atteindre ce niveau. */
    public void levelReached(CharacterId characterId, int level) {
        if (level >= Emotes.POWER_AURA_LEVEL) {
            show(characterId);
        }
    }

    /** Son équipement change : les attitudes qu'il donne apparaissent, ou disparaissent. */
    public void gearChanged(CharacterId characterId, Inventory before, Inventory after) {
        Optional<OnlinePlayer> online = presence.find(characterId);
        online.filter(player -> !of(player, before).equals(of(player, after))).ifPresent(player ->
                player.connection().notify(new GameNotification.EmotesChanged(of(player, after))));
    }

    private void show(CharacterId characterId) {
        presence.find(characterId).ifPresent(player ->
                player.connection().notify(new GameNotification.EmotesChanged(of(characterId))));
    }
}
