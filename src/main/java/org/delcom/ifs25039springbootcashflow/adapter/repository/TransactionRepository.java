package org.delcom.ifs25039springbootcashflow.adapter.repository;

import org.delcom.ifs25039springbootcashflow.domain.entity.Transaction;
import org.delcom.ifs25039springbootcashflow.domain.entity.TransactionType;
import org.delcom.ifs25039springbootcashflow.domain.repository.ITransactionRepository;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

public class TransactionRepository extends InMemoryRepository<Transaction> implements ITransactionRepository {

    @Override
    public Transaction save(int userId, String description, long amount, TransactionType type, String proofPath) {
        return save(new Transaction(null, userId, description, amount, type, proofPath, LocalDateTime.now()));
    }

    @Override
    public synchronized List<Transaction> findByUserId(int userId) {
        return store.values().stream()
                .filter(t -> t.getUserId() == userId)
                .sorted(Comparator.comparing(Transaction::getCreatedAt)
                        .thenComparing(Transaction::getId)
                        .reversed())
                .toList();
    }

    @Override
    protected Integer idOf(Transaction entity) {
        return entity.getId();
    }

    @Override
    protected void assignId(Transaction entity, int id) {
        entity.setId(id);
    }

    @Override
    protected String entityName() {
        return "Transaksi";
    }
}
