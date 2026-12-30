package fr.emu129.application.service.bot;

import java.util.Objects;
import java.util.Set;

import fr.emu129.application.port.in.bot.BotStatus;
import fr.emu129.application.port.in.bot.ManageBotsUseCase;
import fr.emu129.domain.bot.BotSettings;

/** Les réglages des bots, et ce qu'ils font. */
public final class ManageBotsService implements ManageBotsUseCase {

    private final BotSettingsStore settings;
    private final BotEngine engine;

    public ManageBotsService(BotSettingsStore settings, BotEngine engine) {
        this.settings = Objects.requireNonNull(settings, "settings");
        this.engine = Objects.requireNonNull(engine, "engine");
    }

    @Override
    public BotSettings settings() {
        return settings.current();
    }

    @Override
    public Set<BotSettings.Problem> change(BotSettings changed) {
        Set<BotSettings.Problem> problems = changed.problems();
        if (problems.isEmpty()) {
            settings.save(changed);
            engine.tick();
        }
        return problems;
    }

    @Override
    public Set<BotSettings.Problem> switchTo(boolean enabled) {
        return change(settings.current().switched(enabled));
    }

    @Override
    public void renew() {
        engine.renew();
    }

    @Override
    public BotStatus status() {
        return engine.status();
    }
}
