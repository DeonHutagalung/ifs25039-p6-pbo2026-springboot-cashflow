package org.delcom.ifs25039springbootcashflow.domain;

import org.delcom.ifs25039springbootcashflow.domain.entity.*;
import org.delcom.ifs25039springbootcashflow.domain.exception.*;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DomainTest {

    private static final LocalDateTime BASE = LocalDateTime.of(2026, 1, 1, 10, 0);

    private static Transaction tx(Integer id, String desc, long amount, TransactionType type, int minutes) {
        return new Transaction(id, 1, desc, amount, type, null, BASE.plusMinutes(minutes));
    }

    @Test
    void passwordHasherSha256() {
        String hash = PasswordHasher.hash("abc");
        assertThat(hash).isEqualTo("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad");
        assertThat(PasswordHasher.verify("abc", hash)).isTrue();
        assertThat(PasswordHasher.verify("abc", hash.toUpperCase())).isTrue();
        assertThat(PasswordHasher.verify("abd", hash)).isFalse();
        assertThat(PasswordHasher.verify(null, hash)).isFalse();
        assertThat(PasswordHasher.verify("abc", null)).isFalse();
    }

    @Test
    void transactionTypeParse() throws Exception {
        assertThat(TransactionType.parse(" Income ")).isEqualTo(TransactionType.INCOME);
        assertThat(TransactionType.parse("pemasukan")).isEqualTo(TransactionType.INCOME);
        assertThat(TransactionType.parse("masuk")).isEqualTo(TransactionType.INCOME);
        assertThat(TransactionType.parse("in")).isEqualTo(TransactionType.INCOME);
        assertThat(TransactionType.parse("EXPENSE")).isEqualTo(TransactionType.EXPENSE);
        assertThat(TransactionType.parse("pengeluaran")).isEqualTo(TransactionType.EXPENSE);
        assertThat(TransactionType.parse("keluar")).isEqualTo(TransactionType.EXPENSE);
        assertThat(TransactionType.parse("out")).isEqualTo(TransactionType.EXPENSE);
        assertThrows(ValidationException.class, () -> TransactionType.parse("zzz"));
        assertThrows(ValidationException.class, () -> TransactionType.parse(null));
        assertThat(TransactionType.INCOME.label()).isEqualTo("Pemasukan");
        assertThat(Role.ADMIN.label()).isEqualTo("Admin");
    }

    @Test
    void filterMatches() {
        Transaction in = tx(1, "a", 1, TransactionType.INCOME, 0);
        Transaction out = tx(2, "b", 1, TransactionType.EXPENSE, 0);
        assertThat(TransactionTypeFilter.ALL.matches(in)).isTrue();
        assertThat(TransactionTypeFilter.ALL.matches(out)).isTrue();
        assertThat(TransactionTypeFilter.INCOME.matches(in)).isTrue();
        assertThat(TransactionTypeFilter.INCOME.matches(out)).isFalse();
        assertThat(TransactionTypeFilter.EXPENSE.matches(out)).isTrue();
        assertThat(TransactionTypeFilter.EXPENSE.matches(in)).isFalse();
        assertThat(TransactionTypeFilter.EXPENSE.label()).isEqualTo("Pengeluaran");
    }

    @Test
    void sortOptions() {
        Transaction a = tx(1, "Bakso", 300, TransactionType.EXPENSE, 0);
        Transaction b = tx(2, "Gaji", 900, TransactionType.INCOME, 10);
        Transaction c = tx(3, "arisan", 100, TransactionType.EXPENSE, 10); // waktu sama dengan b, id lebih besar
        Transaction unsaved = tx(null, "baru", 1, TransactionType.INCOME, 10);

        assertThat(sorted(SortOption.NEWEST_FIRST, a, b, c)).containsExactly(c, b, a);
        assertThat(sorted(SortOption.OLDEST_FIRST, c, b, a)).containsExactly(a, b, c);
        assertThat(sorted(SortOption.AMOUNT_HIGHEST, a, b, c)).containsExactly(b, a, c);
        assertThat(sorted(SortOption.AMOUNT_LOWEST, a, b, c)).containsExactly(c, a, b);
        assertThat(sorted(SortOption.DESCRIPTION_AZ, a, b, c)).containsExactly(c, a, b);
        assertThat(sorted(SortOption.TYPE_INCOME_FIRST, a, b, c)).containsExactly(b, c, a);
        assertThat(sorted(SortOption.NEWEST_FIRST, unsaved, b)).containsExactly(b, unsaved);
        assertThat(SortOption.NEWEST_FIRST.label()).isEqualTo("Terbaru");
        assertThat(SortOption.values().length).isGreaterThanOrEqualTo(4);
    }

    private static List<Transaction> sorted(SortOption option, Transaction... items) {
        List<Transaction> list = new ArrayList<>(List.of(items));
        list.sort(option.comparator());
        return list;
    }

    @Test
    void entitiesAndSummary() {
        Transaction t = tx(1, "x", 500, TransactionType.EXPENSE, 0);
        assertThat(t.signedAmount()).isEqualTo(-500);
        assertThat(t.hasProof()).isFalse();
        t.setProofPath("  ");
        assertThat(t.hasProof()).isFalse();
        t.setProofPath("a.png");
        assertThat(t.hasProof()).isTrue();
        t.setType(TransactionType.INCOME);
        t.setAmount(700);
        t.setDescription("y");
        t.setId(9);
        assertThat(t.signedAmount()).isEqualTo(700);
        assertThat(t.getUserId()).isEqualTo(1);
        assertThat(t.getDescription()).isEqualTo("y");
        assertThat(t.getId()).isEqualTo(9);
        assertThat(t.getProofPath()).isEqualTo("a.png");
        assertThat(t.getAmount()).isEqualTo(700);
        assertThat(t.getType()).isEqualTo(TransactionType.INCOME);
        assertThat(t.getCreatedAt()).isEqualTo(BASE);

        BalanceSummary summary = new BalanceSummary(2, 1000, 400);
        assertThat(summary.balance()).isEqualTo(600);

        AiGeneratedTransaction ai = new AiGeneratedTransaction("d", 1, TransactionType.INCOME);
        assertThat(ai.description()).isEqualTo("d");
    }

    @Test
    void userEntity() {
        User u = new User(1, "budi", "h", "Budi", Role.USER, null);
        assertThat(u.isAdmin()).isFalse();
        u.setRole(Role.ADMIN);
        u.setFullName("B");
        u.setPasswordHash("h2");
        u.setPhotoPath("p.png");
        u.setId(2);
        assertThat(u.isAdmin()).isTrue();
        assertThat(u.getFullName()).isEqualTo("B");
        assertThat(u.getPasswordHash()).isEqualTo("h2");
        assertThat(u.getPhotoPath()).isEqualTo("p.png");
        assertThat(u.getUsername()).isEqualTo("budi");
        assertThat(u.getRole()).isEqualTo(Role.ADMIN);

        User same = new User(2, "lain", "x", "x", Role.USER, null);
        User unsaved1 = new User(null, "a", "x", "x", Role.USER, null);
        User unsaved2 = new User(null, "a", "x", "x", Role.USER, null);
        assertThat(u).isEqualTo(u).isEqualTo(same).hasSameHashCodeAs(same);
        assertThat(u).isNotEqualTo("bukan user").isNotEqualTo(unsaved1);
        assertThat(unsaved1).isNotEqualTo(unsaved2);
        assertThat(unsaved1.hashCode()).isEqualTo(unsaved1.hashCode());
    }

    @Test
    void exceptions() {
        DomainException withCause = new DomainException("m", new RuntimeException("c"));
        assertThat(withCause).hasMessage("m").hasCauseInstanceOf(RuntimeException.class);
        assertThat(new EntityNotFoundException("Transaksi", 5)).hasMessage("Transaksi dengan ID 5 tidak ditemukan");
        assertThat(new ValidationException("v")).isInstanceOf(DomainException.class);
    }
}
