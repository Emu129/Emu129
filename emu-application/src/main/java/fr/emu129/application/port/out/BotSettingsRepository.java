package fr.emu129.application.port.out;

import fr.emu129.domain.bot.BotSettings;

/** Les réglages des bots de ce serveur, dans sa sauvegarde. */
public interface BotSettingsRepository {

    /** Ceux par défaut, coupés, tant que personne n'en a enregistré. */
    BotSettings load();

    void save(BotSettings settings);
}
