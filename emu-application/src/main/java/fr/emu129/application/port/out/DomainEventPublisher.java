package fr.emu129.application.port.out;

import fr.emu129.domain.shared.DomainEvent;

public interface DomainEventPublisher {

    /** Publie l'événement de façon synchrone et le renvoie, avec les changements des abonnés. */
    <E extends DomainEvent> E publish(E event);
}
