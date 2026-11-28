package org.delcom.ifs25039springbootcashflow.domain.entity;

import org.delcom.ifs25039springbootcashflow.domain.exception.ValidationException;

import java.util.Locale;

public enum TransactionType {
    INCOME("Pemasukan"),
    EXPENSE("Pengeluaran");

    private final String label;

    TransactionType(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    /** Parse longgar (mis. dari keluaran AI): income/pemasukan/masuk, expense/pengeluaran/keluar. */
    public static TransactionType parse(String raw) throws ValidationException {
        if (raw == null) {
            throw new ValidationException("Tipe transaksi tidak boleh kosong");
        }
        return switch (raw.trim().toLowerCase(Locale.ROOT)) {
            case "income", "pemasukan", "masuk", "in" -> INCOME;
            case "expense", "pengeluaran", "keluar", "out" -> EXPENSE;
            default -> throw new ValidationException("Tipe transaksi tidak dikenal: " + raw);
        };
    }
}
