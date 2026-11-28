package org.delcom.ifs25039springbootcashflow.usecase;

import org.delcom.ifs25039springbootcashflow.domain.entity.AiGeneratedTransaction;
import org.delcom.ifs25039springbootcashflow.domain.entity.Transaction;
import org.delcom.ifs25039springbootcashflow.domain.exception.DomainException;
import org.delcom.ifs25039springbootcashflow.domain.exception.ValidationException;
import org.delcom.ifs25039springbootcashflow.domain.repository.IFinanceAiService;
import org.delcom.ifs25039springbootcashflow.domain.repository.ITransactionRepository;

import java.util.ArrayList;
import java.util.List;

public class FinanceAiUseCase {

    private static final int MAX_PROMPT = 4000;

    private final IFinanceAiService ai;
    private final ITransactionRepository transactions;

    public FinanceAiUseCase(IFinanceAiService ai, ITransactionRepository transactions) {
        this.ai = ai;
        this.transactions = transactions;
    }

    /** Hanya mengembalikan item valid (keterangan terisi, jumlah > 0, tipe ada). */
    public List<AiGeneratedTransaction> generateTransactions(String prompt) throws DomainException {
        if (prompt == null || prompt.isBlank()) {
            throw new ValidationException("Prompt catatan keuangan tidak boleh kosong");
        }
        if (prompt.length() > MAX_PROMPT) {
            throw new ValidationException("Prompt maksimal " + MAX_PROMPT + " karakter");
        }
        List<AiGeneratedTransaction> valid = new ArrayList<>();
        for (AiGeneratedTransaction item : ai.generateTransactions(prompt.trim())) {
            if (isValid(item)) {
                valid.add(item);
            }
        }
        if (valid.isEmpty()) {
            throw new ValidationException("AI tidak menghasilkan transaksi yang valid. Perjelas prompt Anda.");
        }
        return valid;
    }

    public List<Transaction> saveGeneratedTransactions(int userId, List<AiGeneratedTransaction> items)
            throws DomainException {
        if (userId <= 0) {
            throw new ValidationException("ID pengguna tidak valid");
        }
        if (items == null || items.isEmpty()) {
            throw new ValidationException("Tidak ada transaksi untuk disimpan");
        }
        List<Transaction> saved = new ArrayList<>();
        for (AiGeneratedTransaction item : items) {
            if (!isValid(item)) {
                throw new ValidationException("Terdapat transaksi AI yang tidak valid");
            }
            saved.add(transactions.save(userId, item.description().trim(), item.amount(), item.type(), null));
        }
        return saved;
    }

    private static boolean isValid(AiGeneratedTransaction item) {
        return item != null
                && item.description() != null && !item.description().isBlank()
                && item.amount() > 0
                && item.type() != null;
    }
}
