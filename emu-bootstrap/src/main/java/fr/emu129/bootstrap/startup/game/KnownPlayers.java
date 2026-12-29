package fr.emu129.bootstrap.startup.game;

import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import fr.emu129.application.port.out.CharacterQuestRepository;
import fr.emu129.application.port.out.ChatNotification;
import fr.emu129.application.port.out.GameNotification;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.quest.Quests;
import fr.emu129.application.service.vitality.Lives;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.quest.QuestProgress;
import fr.emu129.plugin.api.PluginPlayers;

/** Les personnages, tels que les modules les voient. */
@Component
class KnownPlayers implements PluginPlayers {

    private static final int PERCENT = 100;

    private final CharacterQuestRepository progress;
    private final Quests quests;
    private final Inventories inventories;
    private final Lives lives;
    private final PresenceRegistry presence;

    KnownPlayers(CharacterQuestRepository progress, Quests quests, Inventories inventories, Lives lives,
                 PresenceRegistry presence) {
        this.progress = progress;
        this.quests = quests;
        this.inventories = inventories;
        this.lives = lives;
        this.presence = presence;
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
    public String nameOf(CharacterId character) {
        return presence.find(character).orElseThrow().character().name().value();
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
