package fr.emu129.protocol.outgoing;

/** Ce qu'une entrée « + » du message GM décrit : un joueur, un marchand, un PNJ, un groupe de monstres…. */
public sealed interface ActorView
        permits PlayerView, MerchantView, NpcView, MonsterGroupView, PlayerFighterView, MonsterFighterView,
                TaxCollectorView, TaxCollectorFighterView, ParkMountView, PrismView {

    /** Écrit l'entrée, sans le « + » qui la précède. */
    void appendTo(StringBuilder entry);
}
