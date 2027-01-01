package fr.emu129.application.service.bot;

import java.time.Instant;
import java.util.List;

import fr.emu129.domain.bot.BotHabits;
import fr.emu129.domain.character.CharacterId;

/** Les affaires d'un bot : ce qu'il vend et ce qu'il achète. */
public interface BotBusiness {

    /** De temps en temps, il passe voir les hôtels de vente. */
    void visitMarket(CharacterId bot, BotHabits habits, Instant now);

    /** Il regarde ce qu'il vient de gagner : il porte ce qui est mieux que le sien et apprend les sorts trouvés. */
    void unpack(CharacterId bot);

    /** Ses lots en vente en ce moment. */
    List<Offer> offersOf(CharacterId bot);

    /** @param price prix du lot entier */
    record Offer(String item, long price) {
    }

    /** Achats de tous les bots depuis ce matin. */
    int purchasesToday(Instant now);
}
