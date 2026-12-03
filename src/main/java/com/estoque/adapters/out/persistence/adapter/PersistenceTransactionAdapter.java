package com.estoque.adapters.out.persistence.adapter;

import com.estoque.application.port.out.TransactionPort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Objects;
import java.util.function.Supplier;

@Component
public class PersistenceTransactionAdapter implements TransactionPort {

    private final TransactionTemplate transactionTemplate;

    public PersistenceTransactionAdapter(PlatformTransactionManager transactionManager) {
        this.transactionTemplate = new TransactionTemplate(
                Objects.requireNonNull(transactionManager));
    }

    @Override
    public <T> T inTransaction(Supplier<T> work) {
        Objects.requireNonNull(work, "Operação transacional não pode ser nula");
        return transactionTemplate.execute(status -> work.get());
    }
}
