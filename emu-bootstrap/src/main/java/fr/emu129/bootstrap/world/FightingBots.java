package fr.emu129.bootstrap.world;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import fr.emu129.application.port.in.fight.FightUseCase;
import fr.emu129.application.port.out.MonsterRepository;
import fr.emu129.application.port.out.PresenceRegistry;
import fr.emu129.application.service.bot.BotCombats;
import fr.emu129.application.service.fight.FightService;
import fr.emu129.application.service.item.Inventories;
import fr.emu129.application.service.vitality.Lives;
import fr.emu129.domain.character.CharacterId;
import fr.emu129.domain.character.PlayerCharacter;
import fr.emu129.domain.fight.ArrangedFight;
import fr.emu129.domain.monster.ArchmonsterZone;
import fr.emu129.domain.monster.MonsterGroup;
import fr.emu129.domain.monster.MonsterTemplate;
import fr.emu129.domain.monster.SummonedMonster;

/** Les bots se battent par les services des joueurs : mêmes règles, mêmes épées sur la carte, mêmes gains. */
public final class FightingBots implements BotCombats {

    private static final int WHOLE = 100;

    private final FightService fights;
    private final PresenceRegistry presence;
    private final Inventories inventories;
    private final Lives lives;
    private final MonsterRepository monsters;

    public FightingBots(FightService fights, PresenceRegistry presence, Inventories inventories, Lives lives,
                        MonsterRepository monsters) {
        this.fights = Objects.requireNonNull(fights, "fights");
        this.presence = Objects.requireNonNull(presence, "presence");
        this.inventories = Objects.requireNonNull(inventories, "inventories");
        this.lives = Objects.requireNonNull(lives, "lives");
        this.monsters = Objects.requireNonNull(monsters, "monsters");
    }

    @Override
    public boolean engage(CharacterId bot) {
        return fights.engageMonsters(bot);
    }

    @Override
    public boolean challenge(CharacterId bot, ArrangedFight fight) {
        return fights.fightMonsters(bot, fight);
    }

    @Override
    public int levelOf(ArrangedFight fight) {
        Map<Integer, MonsterTemplate> known = monsters.findMonsters(
                fight.monsters().stream().map(SummonedMonster::monsterId).distinct().toList());
        return fight.monsters().stream().filter(champion -> known.containsKey(champion.monsterId())).mapToInt(champion -> {
            List<Integer> levels = known.get(champion.monsterId()).levels();
            return levels.get(champion.gradeFor(0, levels) - 1);
        }).sum();
    }

    @Override
    public void ready(CharacterId bot) {
        fights.setReady(bot, true);
    }

    @Override
    public void abandon(CharacterId bot) {
        fights.flee(bot);
    }

    @Override
    public List<Call> callsOn(int mapId) {
        return fights.openToBots().stream().filter(fight -> fight.mapId() == mapId).map(FightingBots::callOf).toList();
    }

    private static Call callOf(FightService.OpenFight fight) {
        return new Call(fight.id(), fight.leaderId(), fight.level(), fight.helpWanted());
    }

    @Override
    public List<Plea> pleas() {
        return fights.openToBots().stream().filter(fight -> fight.helpWanted() && fight.leaderId() < CharacterId.FIRST_BOT)
                .map(fight -> new Plea(fight.mapId(), callOf(fight), fight.room())).toList();
    }

    @Override
    public boolean join(CharacterId bot, Call call) {
        // D'autres ont pu prendre les places le temps qu'il se décide.
        return fights.openToBots().stream().anyMatch(fight -> fight.id() == call.fightId())
                && fights.joinFight(bot, call.fightId(), call.leaderId()) == FightUseCase.Joining.JOINED;
    }

    @Override
    public Optional<Call> callOf(CharacterId player) {
        return fights.placementOf(player).map(FightingBots::callOf);
    }

    @Override
    public boolean accompany(CharacterId bot, Call call) {
        return fights.joinFight(bot, call.fightId(), call.leaderId()) == FightUseCase.Joining.JOINED;
    }

    @Override
    public int healthOf(CharacterId bot) {
        return presence.find(bot).map(player -> {
            PlayerCharacter character = lives.current(player.character());
            int maxLife = inventories.sheetOf(character, inventories.of(bot)).characteristics().maxLife();
            return Math.max(0, maxLife - character.lifeLost()) * WHOLE / Math.max(1, maxLife);
        }).orElse(WHOLE);
    }

    @Override
    public void recover(CharacterId bot) {
        lives.heal(bot, Integer.MAX_VALUE);
    }

    @Override
    public boolean isCoveted(int mapId, MonsterGroup group) {
        ArchmonsterZone zone = monsters.findArchmonsters(mapId);
        return group.members().stream().anyMatch(member -> zone.holds(member.monster().id()));
    }
}
