package fr.emu129.application.port.in.game;

/** Envoie un message sur un canal de discussion. */
public interface SpeakUseCase {

    SpeakResult speak(SpeakCommand command);
}
