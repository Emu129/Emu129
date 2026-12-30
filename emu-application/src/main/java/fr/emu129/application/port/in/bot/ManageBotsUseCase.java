package fr.emu129.application.port.in.bot;

import java.util.Set;

import fr.emu129.domain.bot.BotSettings;

/** Régler et surveiller les bots de ce serveur, depuis l'administration du site ou la console. */
public interface ManageBotsUseCase {

    BotSettings settings();

    /** Appliqués aussitôt. Ce qui empêche de les garder, sinon ; vide s'ils sont gardés. */
    Set<BotSettings.Problem> change(BotSettings settings);

    /** Allumer ou couper tous les bots sans toucher au reste. Coupés, ils partent tout de suite. */
    Set<BotSettings.Problem> switchTo(boolean enabled);

    /** Oublie tous les bots connus et ce qu'ils possèdent : les suivants seront nouveaux. */
    void renew();

    BotStatus status();
}
