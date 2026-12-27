package fr.emu129.application.port.in.exchange;

import fr.emu129.domain.character.CharacterId;

/**
 * La forgemagie pour un client, dans l'atelier ouvert par {@link JointCraftUseCase}. Le client confie un sac d'objets
 * et de runes, fixe son paiement et valide ; l'artisan pose alors un objet et des runes de ce sac sur l'établi et les
 * fusionne, une fois ou à la suite. Tout reste au client, et le paiement est dû une fois par sac validé, à la première
 * tentative. Rien ne se passe pour qui n'est pas dans un tel atelier.
 */
public interface JointForgeUseCase {

    /** Le client met des exemplaires dans le sac, ou les reprend, tant qu'il ne l'a pas validé. */
    void changeBag(CharacterId characterId, long itemId, int quantity, boolean added);

    /** Le client valide son sac ; lui ou l'artisan le rouvre, ce qui arrête aussi une série. */
    void lockBag(CharacterId characterId, boolean locked);

    /** L'artisan pose sur l'établi un objet ou des runes du sac, ou les y remet. */
    void moveOnBench(CharacterId characterId, long itemId, int quantity, boolean placed);

    /** L'artisan passe une rune. */
    void forgeOnce(CharacterId characterId);

    /** L'artisan passe les runes posées l'une après l'autre, ou s'arrête. */
    void forgeAll(CharacterId characterId, boolean started);
}
