package org.delcom.ifs25039springbootcashflow.config;

import org.delcom.ifs25039springbootcashflow.adapter.presenter.FinancePresenter;
import org.delcom.ifs25039springbootcashflow.domain.entity.Role;
import org.delcom.ifs25039springbootcashflow.domain.entity.TransactionType;
import org.delcom.ifs25039springbootcashflow.domain.entity.User;
import org.delcom.ifs25039springbootcashflow.domain.repository.IFinanceAiService;
import org.delcom.ifs25039springbootcashflow.domain.repository.ITransactionRepository;
import org.delcom.ifs25039springbootcashflow.domain.repository.IUserRepository;
import org.delcom.ifs25039springbootcashflow.usecase.AuthUseCase;
import org.delcom.ifs25039springbootcashflow.usecase.FinanceAiUseCase;
import org.delcom.ifs25039springbootcashflow.usecase.FinanceUseCase;
import org.delcom.ifs25039springbootcashflow.usecase.UserUseCase;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;

import javax.sql.DataSource;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.anyString;

/** Menguji composition root tanpa menjalankan Vaadin (H2 in-memory). */
class AppConfigTest {

    @Test
    void wiresAllBeans(@TempDir Path dir) throws Exception {
        AppConfig config = new AppConfig(dir.resolve("uploads").toString());
        DataSource ds = new DriverManagerDataSource("jdbc:h2:mem:appconfig_test;DB_CLOSE_DELAY=-1", "sa", "");

        IUserRepository users = config.userRepository(ds);
        ITransactionRepository txs = config.transactionRepository(ds);
        IFinanceAiService ai = config.financeAiService("http://localhost:1", "k", "m");
        AuthUseCase auth = config.authUseCase(users);
        UserUseCase userUseCase = config.userUseCase(users);
        FinanceUseCase finance = config.financeUseCase(txs);
        FinanceAiUseCase financeAi = config.financeAiUseCase(ai, txs);
        FinancePresenter presenter = config.financePresenter();

        assertThat(ai).isNotNull();
        assertThat(userUseCase).isNotNull();
        assertThat(financeAi).isNotNull();
        assertThat(presenter).isNotNull();
        assertThat(config.fileStorage().getRoot()).exists();

        ApplicationRunner runner = config.seedRootAdmin(auth, "admin", "admin");
        runner.run(null);
        runner.run(null); // idempoten
        User admin = users.findByUsername("admin").orElseThrow();
        assertThat(admin.getRole()).isEqualTo(Role.ADMIN);

        finance.addTransaction(admin.getId(), "Tes", 100, TransactionType.INCOME, null);
        assertThat(finance.getBalance(admin.getId()).balance()).isEqualTo(100);
    }

    @Test
    void mapsUploadsResourceHandler(@TempDir Path dir) {
        AppConfig config = new AppConfig(dir.toString());
        ResourceHandlerRegistry registry = mock(ResourceHandlerRegistry.class);
        var registration = mock(org.springframework.web.servlet.config.annotation.ResourceHandlerRegistration.class);
        when(registry.addResourceHandler(anyString())).thenReturn(registration);
        config.addResourceHandlers(registry);
        verify(registry).addResourceHandler("/uploads/**");
        verify(registration).addResourceLocations(dir.toUri().toString());
    }
}
