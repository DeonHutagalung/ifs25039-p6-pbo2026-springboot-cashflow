package org.delcom.ifs25039springbootcashflow.domain.entity;

/** Ringkasan saldo: jumlah transaksi, total pemasukan, total pengeluaran. */
public record BalanceSummary(int count, long income, long expense) {

    public long balance() {
        return income - expense;
    }
}
