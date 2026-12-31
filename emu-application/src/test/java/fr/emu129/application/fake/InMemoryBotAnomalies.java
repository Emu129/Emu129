package fr.emu129.application.fake;

import java.util.ArrayList;
import java.util.List;

import fr.emu129.application.port.out.BotAnomalyRepository;
import fr.emu129.domain.bot.BotAnomaly;

public final class InMemoryBotAnomalies implements BotAnomalyRepository {

    private final List<BotAnomaly> anomalies = new ArrayList<>();

    @Override
    public List<BotAnomaly> findAll() {
        return List.copyOf(anomalies);
    }

    @Override
    public void save(BotAnomaly anomaly) {
        remove(anomaly);
        anomalies.add(anomaly);
    }

    @Override
    public void remove(BotAnomaly anomaly) {
        anomalies.removeIf(known -> known.kind() == anomaly.kind() && known.subject().equals(anomaly.subject()));
    }

    @Override
    public void removeAll() {
        anomalies.clear();
    }
}
