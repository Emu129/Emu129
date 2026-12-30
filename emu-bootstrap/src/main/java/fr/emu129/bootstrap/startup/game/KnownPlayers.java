package fr.emu129.bootstrap.startup.game;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import fr.emu129.application.port.out.CharacterQuestRepository;
import fr.emu129.application.port.out.ChatNotification;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.character.Allegiances;
import fr.emu129.application.service.character.Spellbooks;
import fr.emu129.application.service.inventory.Wearers;
import fr.emu129.application.service.item.Gifts;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.job.Jobs;
import fr.emu129.application.service.npc.DialogConditions;
import fr.emu129.application.service.quest.Quests;
import fr.emu129.application.service.vitality.Lives;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.item.EquipmentSlot;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.item.ItemConditions;
import fr.emu129.domain.job.CharacterJob;
import fr.emu129.domain.quest.QuestProgress;
import fr.emu129.plugin.api.PluginPlayers;

/** Les personnages, tels que les modules les voient. */
@Component
class KnownPlayers implements PluginPlayers {

    private static final int PERCENT = 100;
    /** Ces emplacements retiennent un effet en cours, pas un objet qu'on a mis. */
    private static final Set<EquipmentSlot> ENCHANTMENTS =
            EnumSet.of(EquipmentSlot.TRANSFORMATION, EquipmentSlot.SOURCE_GIFT, EquipmentSlot.BOOST);

    private final CharacterQuestRepository progress;
    private final Quests quests;
    private final Inventories inventories;
    private final Lives lives;
    private final PresenceRegistry presence;
    private final Jobs jobs;
    private final Gifts gifts;
    private final DialogConditions conditions;

    KnownPlayers(CharacterQuestRepository progress, Quests quests, Inventories inventories, Lives lives,
                 PresenceRegistry presence, Jobs jobs, Gifts gifts, Wearers wearers, Allegiances allegiances,
                 Spellbooks spellbooks) {
        this.progress = progress;
        this.quests = quests;
        this.inventories = inventories;
        this.lives = lives;
        this.presence = presence;
        this.jobs = jobs;
        this.gifts = gifts;
        this.conditions = new DialogConditions(inventories, wearers, allegiances, spellbooks);
    }

    @Override
    public Set<Integer> startedQuests(CharacterId character) {
        return progress.load(character).stream().map(QuestProgress::questId).collect(Collectors.toUnmodifiableSet());
    }

    @Override
    public Set<Integer> finishedQuests(CharacterId character) {
        return progress.load(character).stream().filter(QuestProgress::finished).map(QuestProgress::questId)
                .collect(Collectors.toUnmodifiableSet());
    }

    @Override
    public int carried(CharacterId character, int itemTemplateId) {
        return inventories.of(character).carried(itemTemplateId);
    }

    @Override
    public Map<EquipmentSlot, Integer> equipped(CharacterId character) {
        Inventory inventory = inventories.of(character);
        Map<EquipmentSlot, Integer> worn = new EnumMap<>(EquipmentSlot.class);
        Arrays.stream(EquipmentSlot.values()).filter(slot -> !ENCHANTMENTS.contains(slot))
                .forEach(slot -> inventory.equippedIn(slot).ifPresent(item -> worn.put(slot, item.template().id())));
        return worn;
    }

    @Override
    public int level(CharacterId character) {
        return presence.find(character).orElseThrow().character().level().value();
    }

    @Override
    public int jobLevels(CharacterId character) {
        return jobs.of(character).all().stream().mapToInt(CharacterJob::level).sum();
    }

    @Override
    public boolean meets(CharacterId character, ItemConditions asked) {
        return presence.find(character).filter(player -> conditions.areMetBy(player, asked)).isPresent();
    }

    @Override
    public void give(CharacterId character, int itemTemplateId, int quantity) {
        gifts.giveItem(character, itemTemplateId, quantity, false);
    }

    @Override
    public void take(CharacterId character, int itemTemplateId, int quantity) {
        inventories.take(character, itemTemplateId, quantity);
    }

    @Override
    public String nameOf(CharacterId character) {
        return presence.find(character).orElseThrow().character().name().value();
    }

    @Override
    public void teach(CharacterId character, int spellId) {
        quests.learnSpells(character, List.of(spellId));
    }

    @Override
    public void startQuest(CharacterId character, int questId) {
        quests.start(character, questId);
    }

    @Override
    public void completeObjective(CharacterId character, int objectiveId) {
        quests.completeObjective(character, objectiveId);
    }

    @Override
    public boolean hurt(CharacterId character, int percent) {
        PlayerCharacter now = lives.current(presence.find(character).orElseThrow().character());
        int maxLife = inventories.sheetOf(now, inventories.of(character)).characteristics().maxLife();
        int lost = now.lifeLost() + maxLife * percent / PERCENT;
        boolean stands = lost < maxLife;
        lives.setLifeLost(character, stands ? lost : maxLife - 1);
        inventories.showSheet(character);
        return stands;
    }

    @Override
    public void tell(CharacterId character, String text) {
        notify(character, new ChatNotification.Information(text));
    }

    @Override
    public void announce(String text) {
        presence.all().forEach(player -> player.connection().notify(new ChatNotification.Announcement(text)));
    }

    private void notify(CharacterId character, GameNotification notification) {
        presence.find(character).ifPresent(player -> player.connection().notify(notification));
    }
}
