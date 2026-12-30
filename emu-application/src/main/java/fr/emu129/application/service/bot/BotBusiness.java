package fr.emu129.application.service.bot;

import java.time.Instant;

import fr.emu129.domain.bot.BotHabits;
import fr.emu129.domain.character.CharacterId;

/** Les affaires d'un bot : ce qu'il vend et ce qu'il achète. */
public interface BotBusiness {

    /** De temps en temps, il passe voir les hôtels de vente. */
    void visitMarket(CharacterId bot, BotHabits habits, Instant now);

    /** Achats de tous les bots depuis ce matin. */
    int purchasesToday(Instant now);
}
