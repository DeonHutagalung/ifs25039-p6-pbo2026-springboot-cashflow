package org.delcom.ifs25039springbootcashflow.domain.entity;

import java.util.Comparator;

/** Opsi pengurutan transaksi. Default UI: NEWEST_FIRST. */
public enum SortOption {
    NEWEST_FIRST("Terbaru", (a, b) -> compareTime(b, a)),
    OLDEST_FIRST("Terlama", (a, b) -> compareTime(a, b)),
    AMOUNT_HIGHEST("Jumlah terbesar", (a, b) -> Long.compare(b.getAmount(), a.getAmount())),
    AMOUNT_LOWEST("Jumlah terkecil", (a, b) -> Long.compare(a.getAmount(), b.getAmount())),
    DESCRIPTION_AZ("Keterangan A-Z", (a, b) -> a.getDescription().compareToIgnoreCase(b.getDescription())),
    TYPE_INCOME_FIRST("Pemasukan dulu", (a, b) -> {
        int c = a.getType().compareTo(b.getType());
        return c != 0 ? c : compareTime(b, a);
    });

    private final String label;
    private final Comparator<Transaction> comparator;

    SortOption(String label, Comparator<Transaction> comparator) {
        this.label = label;
        this.comparator = comparator;
    }

    public String label() {
        return label;
    }

    public Comparator<Transaction> comparator() {
        return comparator;
    }

    private static int compareTime(Transaction a, Transaction b) {
        int c = a.getCreatedAt().compareTo(b.getCreatedAt());
        return c != 0 ? c : Integer.compare(idOf(a), idOf(b));
    }

    private static int idOf(Transaction t) {
        return t.getId() == null ? 0 : t.getId();
    }
}
