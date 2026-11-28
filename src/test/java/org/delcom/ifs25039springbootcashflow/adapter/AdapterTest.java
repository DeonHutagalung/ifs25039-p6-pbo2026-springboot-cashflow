package org.delcom.ifs25039springbootcashflow.adapter;

import org.delcom.ifs25039springbootcashflow.adapter.presenter.FinancePresenter;
import org.delcom.ifs25039springbootcashflow.adapter.repository.TransactionRepository;
import org.delcom.ifs25039springbootcashflow.adapter.repository.UserRepository;
import org.delcom.ifs25039springbootcashflow.adapter.storage.FileStorage;
import org.delcom.ifs25039springbootcashflow.domain.entity.Role;
import org.delcom.ifs25039springbootcashflow.domain.entity.Transaction;
import org.delcom.ifs25039springbootcashflow.domain.entity.TransactionType;
import org.delcom.ifs25039springbootcashflow.domain.entity.User;
import org.delcom.ifs25039springbootcashflow.domain.exception.DomainException;
import org.delcom.ifs25039springbootcashflow.domain.exception.EntityNotFoundException;
import org.delcom.ifs25039springbootcashflow.domain.exception.ValidationException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AdapterTest {

    // ---------------------------------------------------------------- presenter

    @Test
    void presenterFormats() {
        FinancePresenter presenter = new FinancePresenter();
        Transaction t = new Transaction(7, 1, "Gaji", 1_000_000, TransactionType.INCOME, null,
                LocalDateTime.of(2026, 3, 5, 9, 7));
        assertThat(presenter.formatMoney(1_000_000)).isEqualTo("Rp 1,000,000.00");
        assertThat(presenter.formatMoney(0)).isEqualTo("Rp 0.00");
        assertThat(presenter.formatMoney(Long.MAX_VALUE)).isEqualTo("Rp 9,223,372,036,854,775,807.00");
        assertThat(presenter.formatLine(t)).isEqualTo("[7] Gaji | Rp 1,000,000.00 | [Pemasukan]");
        assertThat(presenter.formatBalance(4_975_000)).isEqualTo("Saldo: Rp 4,975,000.00");
        assertThat(presenter.formatBalance(-100)).isEqualTo("Saldo: Rp -100.00");
        assertThat(presenter.formatDateTime(t.getCreatedAt())).isEqualTo("05/03/2026 09:07");
        assertThat(presenter.formatDateTime(null)).isEqualTo("-");
        assertThat(presenter.addedMessage(t)).startsWith("Pemasukan ditambahkan: [7]");
        assertThat(presenter.deletedMessage(t)).startsWith("Transaksi dihapus: [7]");
        assertThat(presenter.aiSavedMessage(3)).contains("3");
    }

    // ---------------------------------------------------------------- in-memory repositories

    @Test
    void inMemoryTransactionRepository() throws Exception {
        TransactionRepository repo = new TransactionRepository();
        Transaction a = repo.save(1, "a", 10, TransactionType.INCOME, null);
        Transaction b = repo.save(1, "b", 20, TransactionType.EXPENSE, "p.png");
        Transaction other = repo.save(2, "c", 30, TransactionType.INCOME, null);

        assertThat(a.getId()).isEqualTo(1);
        assertThat(repo.findByUserId(1)).containsExactly(b, a);
        assertThat(repo.findAll()).hasSize(3);
        assertThat(repo.findById(other.getId())).contains(other);
        assertThat(repo.findById(99)).isEmpty();
        assertThat(repo.findBy(t -> t.getAmount() >= 20)).containsExactlyInAnyOrder(b, other);

        a.setDescription("a2");
        assertThat(repo.update(a).getDescription()).isEqualTo("a2");
        assertThrows(EntityNotFoundException.class,
                () -> repo.update(new Transaction(99, 1, "x", 1, TransactionType.INCOME, null, LocalDateTime.now())));
        repo.deleteById(a.getId());
        assertThrows(EntityNotFoundException.class, () -> repo.deleteById(a.getId()));
        assertThat(repo.findAll()).hasSize(2);
    }

    @Test
    void inMemoryUserRepository() throws Exception {
        UserRepository repo = new UserRepository();
        User u = repo.save("budi", "h", "Budi", Role.USER);
        assertThat(u.getId()).isEqualTo(1);
        assertThat(repo.findByUsername("budi")).contains(u);
        assertThat(repo.findByUsername("zzz")).isEmpty();
        assertThrows(ValidationException.class, () -> repo.save("budi", "h", "Lagi", Role.USER));
        u.setFullName("B");
        assertThat(repo.update(u).getFullName()).isEqualTo("B");
        assertThrows(EntityNotFoundException.class,
                () -> repo.update(new User(99, "x", "h", "x", Role.USER, null)));
        repo.deleteById(u.getId());
        assertThat(repo.findAll()).isEmpty();
        assertThrows(EntityNotFoundException.class, () -> repo.deleteById(1));
    }

    // ---------------------------------------------------------------- file storage

    @Test
    void fileStorage(@TempDir Path dir) throws Exception {
        FileStorage storage = new FileStorage(dir.resolve("up").toString());
        assertThat(Files.isDirectory(storage.getRoot())).isTrue();

        String name = storage.store("Bukti.PNG", new byte[]{1, 2, 3});
        assertThat(name).endsWith(".png");
        assertThat(Files.exists(storage.getRoot().resolve(name))).isTrue();
        assertThat(FileStorage.urlOf(name)).isEqualTo("/uploads/" + name);

        assertThrows(ValidationException.class, () -> storage.store("a.png", null));
        assertThrows(ValidationException.class, () -> storage.store("a.png", new byte[0]));
        assertThrows(ValidationException.class, () -> storage.store("a.png", new byte[(int) FileStorage.MAX_BYTES + 1]));
        assertThrows(ValidationException.class, () -> storage.store("a.exe", new byte[]{1}));
        assertThrows(ValidationException.class, () -> storage.store("tanpa-ekstensi", new byte[]{1}));
        assertThrows(ValidationException.class, () -> storage.store(null, new byte[]{1}));

        Path outside = dir.resolve("rahasia.txt");
        Files.writeString(outside, "jangan dihapus");
        storage.delete("../rahasia.txt");
        assertThat(Files.exists(outside)).isTrue();
        storage.delete(null);
        storage.delete(" ");
        storage.delete("tidak-ada.png");
        storage.delete(name);
        assertThat(Files.exists(storage.getRoot().resolve(name))).isFalse();
    }

    @Test
    void fileStorageErrors(@TempDir Path dir) throws Exception {
        Path blocker = Files.writeString(dir.resolve("file.txt"), "x");
        assertThrows(IllegalStateException.class, () -> new FileStorage(blocker.resolve("sub").toString()));

        FileStorage storage = new FileStorage(dir.resolve("ok").toString());
        Files.delete(storage.getRoot());
        assertThrows(DomainException.class, () -> storage.store("a.png", new byte[]{1}));

        // delete() tidak boleh melempar walau penghapusan gagal (direktori tidak kosong)
        Path nonEmpty = Files.createDirectories(dir.resolve("ok2").resolve("d.png"));
        Files.writeString(nonEmpty.resolve("isi.txt"), "x");
        new FileStorage(dir.resolve("ok2").toString()).delete("d.png");
        assertThat(Files.exists(nonEmpty)).isTrue();
    }
}
