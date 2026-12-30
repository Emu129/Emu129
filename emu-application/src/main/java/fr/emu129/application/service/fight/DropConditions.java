package fr.emu129.application.service.fight;

import java.util.Objects;

import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.job.Jobs;
import fr.emu129.application.service.quest.Quests;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.item.EquipmentSlot;
import fr.emu129.domain.item.Inventory;
import fr.emu129.domain.monster.DropCondition;
import fr.emu129.domain.monster.MonsterLoot;

/** Vérifie qu'un joueur remplit la condition d'un butin : métier de chasseur, quête en cours, objet possédé. */
public final class DropConditions {

    /** Métier de Chasseur. */
    static final int HUNTER_JOB = 41;
    /** Effet « Arme de chasse ». */
    static final int HUNTING_WEAPON_EFFECT = 795;

    private final Jobs jobs;
    private final Quests quests;
    private final Inventories inventories;

    public DropConditions(Jobs jobs, Quests quests, Inventories inventories) {
        this.jobs = Objects.requireNonNull(jobs, "jobs");
        this.quests = Objects.requireNonNull(quests, "quests");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
    }

    public boolean areMetBy(CharacterId characterId, MonsterLoot.Drop drop) {
        return switch (drop.condition()) {
            case DropCondition.None none -> true;
            case DropCondition.HunterLevel hunter -> jobs.of(characterId).find(HUNTER_JOB)
                    .filter(job -> job.level() >= hunter.level()).isPresent()
                    && holdsHuntingWeapon(inventories.of(characterId));
            case DropCondition.OngoingQuest quest -> quests.ongoingQuestIds(characterId).contains(quest.questId());
            case DropCondition.CarriedItem item -> inventories.of(characterId).carried(item.itemTemplateId()) > 0;
            case DropCondition.FirstCopy first -> inventories.of(characterId).carried(drop.itemTemplateId()) == 0;
            case DropCondition.Deserved deserved -> inventories.of(characterId).carried(drop.itemTemplateId()) == 0
                    && deserved.judge().test(characterId);
        };
    }

    private static boolean holdsHuntingWeapon(Inventory inventory) {
        return inventory.equippedIn(EquipmentSlot.WEAPON).stream()
                .flatMap(weapon -> weapon.effects().stream())
                .anyMatch(effect -> effect.effectId() == HUNTING_WEAPON_EFFECT);
    }
}
