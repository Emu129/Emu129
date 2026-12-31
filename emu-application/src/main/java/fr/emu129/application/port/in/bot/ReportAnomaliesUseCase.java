package fr.emu129.application.port.in.bot;

/** Mettre en lieu sûr ce que les bots ont relevé, et le signaler à l'équipe. */
public interface ReportAnomaliesUseCase {

    /** À appeler de temps en temps, hors du fil qui anime les bots : l'outil de suivi peut tarder à répondre. */
    void report();
}
