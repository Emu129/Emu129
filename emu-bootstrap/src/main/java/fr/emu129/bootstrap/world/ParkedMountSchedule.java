package fr.emu129.bootstrap.world;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

import fr.emu129.application.port.in.mount.MountUseCase;

/** Toutes les quatre secondes, des dragodindes en liberté font quelques pas dans leur enclos. */
@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = "emu.mounts.wandering", matchIfMissing = true)
@EnableScheduling
class ParkedMountSchedule {

    private static final Logger LOGGER = LoggerFactory.getLogger(ParkedMountSchedule.class);

    private final MountUseCase mounts;

    ParkedMountSchedule(MountUseCase mounts) {
        this.mounts = mounts;
    }

    @Scheduled(initialDelay = 4000, fixedDelay = 4000)
    void stir() {
        try {
            int moved = mounts.stirParkedMounts();
            LOGGER.trace("{} parked mounts moved", moved);
        } catch (RuntimeException exception) {
            LOGGER.warn("Parked mounts wandering failed", exception);
        }
    }
}
