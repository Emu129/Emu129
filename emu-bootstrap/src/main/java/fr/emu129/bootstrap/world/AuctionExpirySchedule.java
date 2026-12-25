package fr.emu129.bootstrap.world;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

import fr.emu129.application.port.in.exchange.AuctionUseCase;

/** Toutes les minutes, les lots invendus trop longtemps retournent à la banque de leur vendeur. */
@Configuration(proxyBeanMethods = false)
@EnableScheduling
class AuctionExpirySchedule {

    private static final Logger LOGGER = LoggerFactory.getLogger(AuctionExpirySchedule.class);
    private static final long PERIOD_MILLIS = 60_000;

    private final AuctionUseCase auctions;

    AuctionExpirySchedule(AuctionUseCase auctions) {
        this.auctions = auctions;
    }

    @Scheduled(initialDelay = PERIOD_MILLIS, fixedDelay = PERIOD_MILLIS)
    void returnExpiredListings() {
        try {
            int returned = auctions.returnExpiredListings();
            if (returned > 0) {
                LOGGER.info("{} expired auction listings returned to the bank", returned);
            }
        } catch (RuntimeException exception) {
            LOGGER.warn("Returning expired auction listings failed", exception);
        }
    }
}
