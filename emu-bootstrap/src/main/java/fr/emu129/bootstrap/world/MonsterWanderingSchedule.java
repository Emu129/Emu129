package fr.emu129.bootstrap.world;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

import fr.emu129.application.port.in.world.WanderMonstersUseCase;

/** Toutes les quatre secondes, les groupes de monstres des cartes occupées peuvent faire quelques pas. */
@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = "emu.monsters.wandering", matchIfMissing = true)
@EnableScheduling
class MonsterWanderingSchedule {

    private static final Logger LOGGER = LoggerFactory.getLogger(MonsterWanderingSchedule.class);

    private final WanderMonstersUseCase wanderMonsters;

    MonsterWanderingSchedule(WanderMonstersUseCase wanderMonsters) {
        this.wanderMonsters = wanderMonsters;
    }

    @Scheduled(initialDelay = 4000, fixedDelay = 4000)
    void wander() {
        try {
            int moved = wanderMonsters.wander();
            LOGGER.trace("{} monster groups moved", moved);
        } catch (RuntimeException exception) {
            LOGGER.warn("Monster wandering failed", exception);
        }
    }
}
