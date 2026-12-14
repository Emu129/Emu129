package fr.emu129.protocol.outgoing;

/** Ce qu'une entrée « + » du message GM décrit : un joueur, un PNJ ou un groupe de monstres. */
public sealed interface ActorView permits PlayerView, NpcView, MonsterGroupView, PlayerFighterView, MonsterFighterView {

    /** Écrit l'entrée, sans le « + » qui la précède. */
    void appendTo(StringBuilder entry);
}
