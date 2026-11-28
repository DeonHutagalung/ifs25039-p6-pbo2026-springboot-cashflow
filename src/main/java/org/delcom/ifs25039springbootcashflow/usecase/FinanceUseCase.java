package org.delcom.ifs25039springbootcashflow.usecase;

import org.delcom.ifs25039springbootcashflow.domain.entity.BalanceSummary;
import org.delcom.ifs25039springbootcashflow.domain.entity.SortOption;
import org.delcom.ifs25039springbootcashflow.domain.entity.Transaction;
import org.delcom.ifs25039springbootcashflow.domain.entity.TransactionType;
import org.delcom.ifs25039springbootcashflow.domain.entity.TransactionTypeFilter;
import org.delcom.ifs25039springbootcashflow.domain.exception.DomainException;
import org.delcom.ifs25039springbootcashflow.domain.exception.EntityNotFoundException;
import org.delcom.ifs25039springbootcashflow.domain.exception.ValidationException;
import org.delcom.ifs25039springbootcashflow.domain.repository.ITransactionRepository;

import java.util.List;
import java.util.Locale;

public class FinanceUseCase {

    private static final int MAX_DESCRIPTION = 500;

    private final ITransactionRepository transactions;

    public FinanceUseCase(ITransactionRepository transactions) {
        this.transactions = transactions;
    }

    // ------------------------------------------------------------------ tambah

    public Transaction addTransaction(int userId, String description, String amountText,
                                      TransactionType type, String proofPath) throws DomainException {
        return addTransaction(userId, description, parseAmount(amountText), type, proofPath);
    }

    public Transaction addTransaction(int userId, String description, long amount,
                                      TransactionType type, String proofPath) throws DomainException {
        validateUserId(userId);
        String cleaned = validateDescription(description);
        if (amount <= 0) {
            throw new ValidationException("Jumlah harus lebih besar dari 0");
        }
        if (type == null) {
            throw new ValidationException("Tipe transaksi wajib dipilih");
        }
        String proof = (proofPath == null || proofPath.isBlank()) ? null : proofPath;
        return transactions.save(userId, cleaned, amount, type, proof);
    }

    /** Menerima angka murni; pemisah spasi, koma, dan garis bawah diabaikan. */
    public long parseAmount(String text) throws ValidationException {
        if (text == null || text.isBlank()) {
            throw new ValidationException("Jumlah tidak boleh kosong");
        }
        String digits = text.trim().replaceAll("[\\s,_]", "");
        if (!digits.matches("\\d+")) {
            throw new ValidationException("Jumlah harus berupa angka bulat positif");
        }
        try {
            long value = Long.parseLong(digits);
            if (value <= 0) {
                throw new ValidationException("Jumlah harus lebih besar dari 0");
            }
            return value;
        } catch (NumberFormatException e) {
            throw new ValidationException("Jumlah terlalu besar");
        }
    }

    // ------------------------------------------------------------------ ubah / hapus

    public Transaction getOwnedTransaction(int userId, int id) throws DomainException {
        validateUserId(userId);
        if (id <= 0) {
            throw new ValidationException("ID transaksi tidak valid");
        }
        Transaction transaction = transactions.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Transaksi", id));
        if (transaction.getUserId() != userId) {
            throw new ValidationException("Transaksi bukan milik Anda");
        }
        return transaction;
    }

    public Transaction updateProof(int userId, int id, String proofPath) throws DomainException {
        Transaction transaction = getOwnedTransaction(userId, id);
        transaction.setProofPath(proofPath);
        return transactions.update(transaction);
    }

    public void deleteTransaction(int userId, int id) throws DomainException {
        getOwnedTransaction(userId, id);
        transactions.deleteById(id);
    }

    // ------------------------------------------------------------------ baca

    /** Default: semua tipe, urutan terbaru di atas. */
    public List<Transaction> listTransactions(int userId) throws DomainException {
        return listTransactions(userId, null, TransactionTypeFilter.ALL, SortOption.NEWEST_FIRST);
    }

    public List<Transaction> listTransactions(int userId, String keyword, TransactionTypeFilter filter,
                                              SortOption sort) throws DomainException {
        validateUserId(userId);
        TransactionTypeFilter effectiveFilter = filter == null ? TransactionTypeFilter.ALL : filter;
        SortOption effectiveSort = sort == null ? SortOption.NEWEST_FIRST : sort;
        String needle = keyword == null ? "" : keyword.trim().toLowerCase(Locale.ROOT);
        return transactions.findByUserId(userId).stream()
                .filter(effectiveFilter::matches)
                .filter(t -> needle.isEmpty() || t.getDescription().toLowerCase(Locale.ROOT).contains(needle))
                .sorted(effectiveSort.comparator())
                .toList();
    }

    public BalanceSummary getBalance(int userId) throws DomainException {
        validateUserId(userId);
        List<Transaction> all = transactions.findByUserId(userId);
        long income = 0;
        long expense = 0;
        for (Transaction t : all) {
            if (t.getType() == TransactionType.INCOME) {
                income += t.getAmount();
            } else {
                expense += t.getAmount();
            }
        }
        return new BalanceSummary(all.size(), income, expense);
    }

    // ------------------------------------------------------------------ validasi

    private static void validateUserId(int userId) throws ValidationException {
        if (userId <= 0) {
            throw new ValidationException("ID pengguna tidak valid");
        }
    }

    private static String validateDescription(String description) throws ValidationException {
        if (description == null || description.isBlank()) {
            throw new ValidationException("Keterangan tidak boleh kosong");
        }
        String cleaned = description.trim();
        if (cleaned.length() > MAX_DESCRIPTION) {
            throw new ValidationException("Keterangan maksimal " + MAX_DESCRIPTION + " karakter");
        }
        return cleaned;
    }
}
