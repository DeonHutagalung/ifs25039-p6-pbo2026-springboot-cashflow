package org.delcom.ifs25039springbootcashflow.domain.repository;

import org.delcom.ifs25039springbootcashflow.domain.entity.Transaction;
import org.delcom.ifs25039springbootcashflow.domain.entity.TransactionType;
import org.delcom.ifs25039springbootcashflow.domain.exception.DomainException;

import java.util.List;

public interface ITransactionRepository extends IRepository<Transaction, Integer> {

    Transaction save(int userId, String description, long amount, TransactionType type, String proofPath)
            throws DomainException;

    /** Terbaru di atas (created_at DESC, id DESC). */
    List<Transaction> findByUserId(int userId) throws DomainException;
}
