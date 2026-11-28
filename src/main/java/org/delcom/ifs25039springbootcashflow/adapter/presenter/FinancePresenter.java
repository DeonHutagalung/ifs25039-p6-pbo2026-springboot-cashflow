package org.delcom.ifs25039springbootcashflow.adapter.presenter;

import org.delcom.ifs25039springbootcashflow.domain.entity.Transaction;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Format uang / teks untuk tampilan (bukan tanggung jawab entity). */
public class FinancePresenter {

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    /** 1000000 -> "Rp 1,000,000.00" */
    public String formatMoney(long amount) {
        return String.format(Locale.US, "Rp %,.2f", BigDecimal.valueOf(amount));
    }

    /** "[<id>] <keterangan> | Rp 1,000,000.00 | [<Pemasukan/Pengeluaran>]" */
    public String formatLine(Transaction t) {
        return "[" + t.getId() + "] " + t.getDescription() + " | " + formatMoney(t.getAmount())
                + " | [" + t.getType().label() + "]";
    }

    /** "Saldo: Rp 4,975,000.00" */
    public String formatBalance(long balance) {
        return "Saldo: " + formatMoney(balance);
    }

    public String formatDateTime(LocalDateTime time) {
        return time == null ? "-" : DATE_TIME.format(time);
    }

    public String addedMessage(Transaction t) {
        return t.getType().label() + " ditambahkan: " + formatLine(t);
    }

    public String deletedMessage(Transaction t) {
        return "Transaksi dihapus: " + formatLine(t);
    }

    public String aiSavedMessage(int count) {
        return count + " transaksi dari AI berhasil ditambahkan";
    }
}
