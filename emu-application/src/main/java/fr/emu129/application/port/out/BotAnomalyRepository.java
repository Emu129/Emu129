package fr.emu129.application.port.out;

import java.util.List;

import fr.emu129.domain.bot.BotAnomaly;

/** Les anomalies relevées par les bots de ce serveur, dans sa sauvegarde. */
public interface BotAnomalyRepository {

    List<BotAnomaly> findAll();

    /** L'ajoute, ou remplace celle du même genre et du même sujet. */
    void save(BotAnomaly anomaly);

    void remove(BotAnomaly anomaly);

    void removeAll();
}
