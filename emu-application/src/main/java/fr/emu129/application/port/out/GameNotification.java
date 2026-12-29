package fr.emu129.application.port.out;

/** Ce qu'un joueur en jeu doit apprendre de ce qui se passe autour de lui. */
public sealed interface GameNotification
        permits MapNotification, ChatNotification, ItemNotification, QuestNotification,
                CharacterNotification, JobNotification, ExchangeNotification, FightNotification,
                FightFlagNotification, PartyNotification, AllegianceNotification, ExtensionNotification {
}
