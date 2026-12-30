package fr.emu129.application.fake;

import fr.emu129.application.port.out.BotSettingsRepository;
import fr.emu129.domain.bot.BotSettings;

public final class InMemoryBotSettings implements BotSettingsRepository {

    private BotSettings settings = BotSettings.DEFAULT;

    @Override
    public BotSettings load() {
        return settings;
    }

    @Override
    public void save(BotSettings newSettings) {
        settings = newSettings;
    }
}
