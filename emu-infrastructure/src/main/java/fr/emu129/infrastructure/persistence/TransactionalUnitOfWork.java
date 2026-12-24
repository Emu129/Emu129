package fr.emu129.infrastructure.persistence;

import java.util.Objects;

import org.springframework.transaction.support.TransactionTemplate;

import fr.emu129.application.port.out.UnitOfWork;

/** {@link UnitOfWork} sur une transaction de la base de sauvegarde. */
public final class TransactionalUnitOfWork implements UnitOfWork {

    private final TransactionTemplate transaction;

    public TransactionalUnitOfWork(TransactionTemplate transaction) {
        this.transaction = Objects.requireNonNull(transaction, "transaction");
    }

    @Override
    public void run(Runnable action) {
        transaction.executeWithoutResult(status -> action.run());
    }
}
