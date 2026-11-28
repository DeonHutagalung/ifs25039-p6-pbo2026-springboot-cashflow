package org.delcom.ifs25039springbootcashflow.adapter;

import org.delcom.ifs25039springbootcashflow.adapter.repository.JdbcTransactionRepository;
import org.delcom.ifs25039springbootcashflow.adapter.repository.JdbcUserRepository;
import org.delcom.ifs25039springbootcashflow.adapter.repository.SchemaInitializer;
import org.delcom.ifs25039springbootcashflow.domain.entity.Role;
import org.delcom.ifs25039springbootcashflow.domain.entity.Transaction;
import org.delcom.ifs25039springbootcashflow.domain.entity.TransactionType;
import org.delcom.ifs25039springbootcashflow.domain.entity.User;
import org.delcom.ifs25039springbootcashflow.domain.exception.DomainException;
import org.delcom.ifs25039springbootcashflow.domain.exception.EntityNotFoundException;
import org.delcom.ifs25039springbootcashflow.domain.exception.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.Statement;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Tes JDBC memakai H2 in-memory (bukan PostgreSQL). */
class JdbcRepositoryTest {

    private DataSource dataSource;
    private JdbcUserRepository users;
    private JdbcTransactionRepository txs;
    private User budi;

    @BeforeEach
    void setUp() throws Exception {
        dataSource = new DriverManagerDataSource("jdbc:h2:mem:cashflow_test;DB_CLOSE_DELAY=-1", "sa", "");
        try (Connection c = dataSource.getConnection(); Statement s = c.createStatement()) {
            s.execute("DROP ALL OBJECTS");
        }
        SchemaInitializer.initialize(dataSource);
        SchemaInitializer.initialize(dataSource); // idempoten
        users = new JdbcUserRepository(dataSource);
        txs = new JdbcTransactionRepository(dataSource);
        budi = users.save("budi", "hash", "Budi", Role.USER);
    }

    @Test
    void userCrud() throws Exception {
        assertThat(budi.getId()).isNotNull();
        assertThat(users.findByUsername("budi")).isPresent();
        assertThat(users.findByUsername("zzz")).isEmpty();
        assertThat(users.findById(budi.getId()).orElseThrow().getRole()).isEqualTo(Role.USER);
        assertThat(users.findById(999)).isEmpty();

        assertThrows(ValidationException.class, () -> users.save("budi", "h", "Lagi", Role.USER));

        budi.setFullName("Budi Baru");
        budi.setPhotoPath("p.png");
        users.update(budi);
        User reloaded = users.findById(budi.getId()).orElseThrow();
        assertThat(reloaded.getFullName()).isEqualTo("Budi Baru");
        assertThat(reloaded.getPhotoPath()).isEqualTo("p.png");
        assertThrows(EntityNotFoundException.class,
                () -> users.update(new User(999, "x", "h", "x", Role.USER, null)));

        User admin = users.save(new User(null, "admin", "h", "Admin", Role.ADMIN, null));
        assertThat(users.findAll()).extracting(User::getUsername).containsExactly("budi", "admin");
        assertThat(users.findBy(User::isAdmin)).containsExactly(admin);
        users.deleteById(admin.getId());
        assertThrows(EntityNotFoundException.class, () -> users.deleteById(admin.getId()));
    }

    @Test
    void transactionCrudAndOrdering() throws Exception {
        Transaction first = txs.save(budi.getId(), "Gaji", 5_000_000, TransactionType.INCOME, null);
        Thread.sleep(5);
        Transaction second = txs.save(budi.getId(), "Makan", 25_000, TransactionType.EXPENSE, "b.png");
        Transaction copy = txs.save(new Transaction(null, budi.getId(), "Salinan", 1, TransactionType.INCOME, null,
                LocalDateTime.now()));

        assertThat(txs.findByUserId(budi.getId())).extracting(Transaction::getId)
                .containsExactly(copy.getId(), second.getId(), first.getId()); // terbaru di atas
        assertThat(txs.findAll()).hasSize(3);
        assertThat(txs.findByUserId(999)).isEmpty();
        assertThat(txs.findBy(t -> t.getType() == TransactionType.EXPENSE)).hasSize(1);

        Transaction loaded = txs.findById(second.getId()).orElseThrow();
        assertThat(loaded.getAmount()).isEqualTo(25_000);
        assertThat(loaded.getProofPath()).isEqualTo("b.png");
        assertThat(loaded.getType()).isEqualTo(TransactionType.EXPENSE);
        assertThat(loaded.getCreatedAt()).isNotNull();
        assertThat(txs.findById(999)).isEmpty();

        loaded.setDescription("Makan malam");
        loaded.setProofPath(null);
        txs.update(loaded);
        assertThat(txs.findById(second.getId()).orElseThrow().getDescription()).isEqualTo("Makan malam");
        assertThrows(EntityNotFoundException.class, () -> txs.update(
                new Transaction(999, 1, "x", 1, TransactionType.INCOME, null, LocalDateTime.now())));

        txs.deleteById(first.getId());
        assertThrows(EntityNotFoundException.class, () -> txs.deleteById(first.getId()));
        assertThat(txs.findAll()).hasSize(2);
    }

    @Test
    void databaseErrorsAreWrapped() {
        assertThrows(DomainException.class,
                () -> txs.save(999, "x", 1, TransactionType.INCOME, null)); // melanggar FK
        DataSource broken = new DriverManagerDataSource("jdbc:h2:mem:tidak_ada_tabel", "sa", "");
        JdbcTransactionRepository brokenTx = new JdbcTransactionRepository(broken);
        JdbcUserRepository brokenUsers = new JdbcUserRepository(broken);
        assertThrows(DomainException.class, () -> brokenTx.findAll());
        assertThrows(DomainException.class, () -> brokenTx.findByUserId(1));
        assertThrows(DomainException.class, () -> brokenTx.findById(1));
        assertThrows(DomainException.class, () -> brokenTx.deleteById(1));
        assertThrows(DomainException.class, () -> brokenTx.update(
                new Transaction(1, 1, "x", 1, TransactionType.INCOME, null, LocalDateTime.now())));
        assertThrows(DomainException.class, () -> brokenUsers.findAll());
        assertThrows(DomainException.class, () -> brokenUsers.findById(1));
        assertThrows(DomainException.class, () -> brokenUsers.findByUsername("x"));
        assertThrows(DomainException.class, () -> brokenUsers.deleteById(1));
        assertThrows(DomainException.class, () -> brokenUsers.save("x", "h", "x", Role.USER));
        assertThrows(DomainException.class,
                () -> brokenUsers.update(new User(1, "x", "h", "x", Role.USER, null)));
        assertThrows(IllegalStateException.class, () -> SchemaInitializer.initialize(new DriverManagerDataSource(
                "jdbc:h2:mem:x;INIT=RUNSCRIPT FROM 'tidak-ada.sql'", "sa", "")));
    }
}
