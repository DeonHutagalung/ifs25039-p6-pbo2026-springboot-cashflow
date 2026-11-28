package org.delcom.ifs25039springbootcashflow.usecase;

import org.delcom.ifs25039springbootcashflow.adapter.ai.InMemoryFinanceAiService;
import org.delcom.ifs25039springbootcashflow.adapter.repository.TransactionRepository;
import org.delcom.ifs25039springbootcashflow.adapter.repository.UserRepository;
import org.delcom.ifs25039springbootcashflow.domain.entity.*;
import org.delcom.ifs25039springbootcashflow.domain.exception.*;
import org.delcom.ifs25039springbootcashflow.domain.repository.IFinanceAiService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class UseCaseTest {

    private UserRepository users;
    private TransactionRepository txs;
    private AuthUseCase auth;
    private FinanceUseCase finance;
    private FinanceAiUseCase ai;
    private UserUseCase userUseCase;
    private User budi;
    private User siti;

    @BeforeEach
    void setUp() throws Exception {
        users = new UserRepository();
        txs = new TransactionRepository();
        auth = new AuthUseCase(users);
        finance = new FinanceUseCase(txs);
        ai = new FinanceAiUseCase(new InMemoryFinanceAiService(), txs);
        userUseCase = new UserUseCase(users);
        budi = auth.register("budi", "rahasia1", "Budi");
        siti = auth.register("siti", "rahasia2", "Siti");
    }

    // ---------------------------------------------------------------- auth

    @Test
    void registerAndLogin() throws Exception {
        assertThat(budi.getRole()).isEqualTo(Role.USER);
        assertThat(auth.login(" BUDI ", "rahasia1").getId()).isEqualTo(budi.getId());
        assertThrows(ValidationException.class, () -> auth.login("budi", "salah"));
        assertThrows(ValidationException.class, () -> auth.login("tidakada", "x"));
        assertThrows(ValidationException.class, () -> auth.login(null, "x"));
        assertThrows(ValidationException.class, () -> auth.login("budi", ""));
        assertThrows(ValidationException.class, () -> auth.login("budi", null));
    }

    @Test
    void registerValidation() {
        assertThrows(ValidationException.class, () -> auth.register("budi", "rahasia1", "x")); // duplikat
        assertThrows(ValidationException.class, () -> auth.register("ab", "rahasia1", "x"));
        assertThrows(ValidationException.class, () -> auth.register(null, "rahasia1", "x"));
        assertThrows(ValidationException.class, () -> auth.register("baru", "123", "x"));
        assertThrows(ValidationException.class, () -> auth.register("baru", null, "x"));
        assertThrows(ValidationException.class, () -> auth.register("baru", "rahasia1", " "));
        assertThrows(ValidationException.class, () -> auth.register("baru", "rahasia1", null));
    }

    @Test
    void rootAdminSeedIsIdempotent() throws Exception {
        User admin = auth.ensureRootAdmin("admin", "admin");
        assertThat(admin.isAdmin()).isTrue();
        assertThat(auth.ensureRootAdmin("admin", "lain").getId()).isEqualTo(admin.getId());
        assertThrows(ValidationException.class, () -> auth.ensureRootAdmin(" ", "x"));
        assertThrows(ValidationException.class, () -> auth.ensureRootAdmin("admin", ""));
        assertThrows(ValidationException.class, () -> auth.ensureRootAdmin("admin", null));
    }

    // ---------------------------------------------------------------- finance

    @Test
    void addListBalanceDelete() throws Exception {
        finance.addTransaction(budi.getId(), "Gaji", "5.000.000".replace(".", ""), TransactionType.INCOME, null);
        finance.addTransaction(budi.getId(), "Makan", 25_000, TransactionType.EXPENSE, "  ");
        Transaction last = finance.addTransaction(budi.getId(), "Listrik", "1,000", TransactionType.EXPENSE, "b.png");
        assertThat(last.getProofPath()).isEqualTo("b.png");

        List<Transaction> list = finance.listTransactions(budi.getId());
        assertThat(list).extracting(Transaction::getDescription).containsExactly("Listrik", "Makan", "Gaji");
        assertThat(list.get(1).getProofPath()).isNull();

        BalanceSummary summary = finance.getBalance(budi.getId());
        assertThat(summary.count()).isEqualTo(3);
        assertThat(summary.income()).isEqualTo(5_000_000);
        assertThat(summary.expense()).isEqualTo(26_000);
        assertThat(summary.balance()).isEqualTo(4_974_000);

        assertThat(finance.listTransactions(siti.getId())).isEmpty();
        finance.deleteTransaction(budi.getId(), last.getId());
        assertThat(finance.getBalance(budi.getId()).count()).isEqualTo(2);
    }

    @Test
    void searchFilterSort() throws Exception {
        finance.addTransaction(budi.getId(), "Gaji Mei", 100, TransactionType.INCOME, null);
        finance.addTransaction(budi.getId(), "Makan", 300, TransactionType.EXPENSE, null);
        finance.addTransaction(budi.getId(), "Kopi", 200, TransactionType.EXPENSE, null);

        assertThat(finance.listTransactions(budi.getId(), " GAJI ", TransactionTypeFilter.ALL, SortOption.NEWEST_FIRST))
                .hasSize(1);
        assertThat(finance.listTransactions(budi.getId(), "", TransactionTypeFilter.EXPENSE, SortOption.AMOUNT_HIGHEST))
                .extracting(Transaction::getDescription).containsExactly("Makan", "Kopi");
        assertThat(finance.listTransactions(budi.getId(), null, null, null)).hasSize(3);
        assertThat(finance.listTransactions(budi.getId(), "zzz", TransactionTypeFilter.ALL, SortOption.NEWEST_FIRST))
                .isEmpty();
    }

    @Test
    void addValidation() {
        int id = budi.getId();
        assertThrows(ValidationException.class, () -> finance.addTransaction(0, "x", 1, TransactionType.INCOME, null));
        assertThrows(ValidationException.class, () -> finance.addTransaction(id, " ", 1, TransactionType.INCOME, null));
        assertThrows(ValidationException.class, () -> finance.addTransaction(id, null, 1, TransactionType.INCOME, null));
        assertThrows(ValidationException.class,
                () -> finance.addTransaction(id, "x".repeat(501), 1, TransactionType.INCOME, null));
        assertThrows(ValidationException.class, () -> finance.addTransaction(id, "x", 0, TransactionType.INCOME, null));
        assertThrows(ValidationException.class, () -> finance.addTransaction(id, "x", -5, TransactionType.INCOME, null));
        assertThrows(ValidationException.class, () -> finance.addTransaction(id, "x", 5, null, null));
        assertThrows(ValidationException.class, () -> finance.addTransaction(id, "x", "abc", TransactionType.INCOME, null));
        assertThrows(ValidationException.class, () -> finance.addTransaction(id, "x", "-5", TransactionType.INCOME, null));
        assertThrows(ValidationException.class, () -> finance.addTransaction(id, "x", null, TransactionType.INCOME, null));
        assertThrows(ValidationException.class, () -> finance.addTransaction(id, "x", " ", TransactionType.INCOME, null));
        assertThrows(ValidationException.class, () -> finance.addTransaction(id, "x", "0", TransactionType.INCOME, null));
        assertThrows(ValidationException.class, () -> finance.parseAmount("99999999999999999999"));
        assertThrows(ValidationException.class, () -> finance.listTransactions(0));
        assertThrows(ValidationException.class, () -> finance.getBalance(-1));
    }

    @Test
    void ownershipAndProof() throws Exception {
        Transaction t = finance.addTransaction(budi.getId(), "x", 10, TransactionType.INCOME, null);
        assertThrows(ValidationException.class, () -> finance.deleteTransaction(siti.getId(), t.getId()));
        assertThrows(ValidationException.class, () -> finance.getOwnedTransaction(budi.getId(), 0));
        assertThrows(ValidationException.class, () -> finance.getOwnedTransaction(0, 1));
        assertThrows(EntityNotFoundException.class, () -> finance.deleteTransaction(budi.getId(), 999));
        assertThat(finance.updateProof(budi.getId(), t.getId(), "p.png").getProofPath()).isEqualTo("p.png");
    }

    // ---------------------------------------------------------------- AI

    @Test
    void aiGenerateAndSave() throws Exception {
        List<AiGeneratedTransaction> items =
                ai.generateTransactions("Gaji bulan ini 5 juta\nbeli makan siang 35 ribu; bayar listrik 450000");
        assertThat(items).hasSize(3);
        assertThat(items.get(0).type()).isEqualTo(TransactionType.INCOME);
        assertThat(items.get(1).amount()).isEqualTo(35_000);

        assertThat(ai.saveGeneratedTransactions(siti.getId(), items)).hasSize(3);
        assertThat(finance.getBalance(siti.getId()).count()).isEqualTo(3);
    }

    @Test
    void aiValidation() {
        assertThrows(ValidationException.class, () -> ai.generateTransactions(" "));
        assertThrows(ValidationException.class, () -> ai.generateTransactions(null));
        assertThrows(ValidationException.class, () -> ai.generateTransactions("x".repeat(4001)));
        assertThrows(ValidationException.class, () -> ai.generateTransactions("tidak ada angka di sini"));
        assertThrows(ValidationException.class, () -> ai.saveGeneratedTransactions(0, List.of()));
        assertThrows(ValidationException.class, () -> ai.saveGeneratedTransactions(1, null));
        assertThrows(ValidationException.class, () -> ai.saveGeneratedTransactions(1, List.of()));
        assertThrows(ValidationException.class, () -> ai.saveGeneratedTransactions(1,
                List.of(new AiGeneratedTransaction("x", 0, TransactionType.INCOME))));
    }

    @Test
    void aiFiltersInvalidItems() throws Exception {
        IFinanceAiService fake = prompt -> java.util.Arrays.asList(
                null,
                new AiGeneratedTransaction(null, 5, TransactionType.INCOME),
                new AiGeneratedTransaction(" ", 5, TransactionType.INCOME),
                new AiGeneratedTransaction("x", 0, TransactionType.INCOME),
                new AiGeneratedTransaction("x", 5, null),
                new AiGeneratedTransaction("ok", 5, TransactionType.EXPENSE));
        List<AiGeneratedTransaction> valid = new FinanceAiUseCase(fake, txs).generateTransactions("apa saja");
        assertThat(valid).extracting(AiGeneratedTransaction::description).containsExactly("ok");
        assertThat(java.util.Arrays.asList((AiGeneratedTransaction) null)).hasSize(1);
        assertThrows(ValidationException.class, () -> new FinanceAiUseCase(fake, txs).saveGeneratedTransactions(1,
                java.util.Arrays.asList((AiGeneratedTransaction) null)));
        assertThrows(ValidationException.class, () -> new FinanceAiUseCase(fake, txs).saveGeneratedTransactions(1,
                List.of(new AiGeneratedTransaction(null, 5, TransactionType.INCOME))));
        assertThrows(ValidationException.class, () -> new FinanceAiUseCase(fake, txs).saveGeneratedTransactions(1,
                List.of(new AiGeneratedTransaction("x", 5, null))));
    }

    // ---------------------------------------------------------------- user

    @Test
    void userUseCase() throws Exception {
        assertThat(userUseCase.listUsers()).extracting(User::getUsername).containsExactly("budi", "siti");
        assertThat(userUseCase.getUser(budi.getId()).getFullName()).isEqualTo("Budi");
        assertThrows(ValidationException.class, () -> userUseCase.getUser(0));
        assertThrows(EntityNotFoundException.class, () -> userUseCase.getUser(99));

        userUseCase.updateProfile(budi.getId(), " Budi Baru ", "", null);
        assertThat(auth.login("budi", "rahasia1").getFullName()).isEqualTo("Budi Baru");
        userUseCase.updateProfile(budi.getId(), "Budi", null, null);
        userUseCase.updateProfile(budi.getId(), "Budi", "passwordbaru", "passwordbaru");
        assertThat(auth.login("budi", "passwordbaru")).isNotNull();

        assertThrows(ValidationException.class, () -> userUseCase.updateProfile(budi.getId(), " ", null, null));
        assertThrows(ValidationException.class, () -> userUseCase.updateProfile(budi.getId(), "B", "abc", "abc"));
        assertThrows(ValidationException.class, () -> userUseCase.updateProfile(budi.getId(), "B", "abcdef", "abcdeg"));

        assertThat(userUseCase.updatePhoto(budi.getId(), "p.png").getPhotoPath()).isEqualTo("p.png");
    }
}
