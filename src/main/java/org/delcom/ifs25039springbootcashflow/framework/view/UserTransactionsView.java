package org.delcom.ifs25039springbootcashflow.framework.view;

import org.delcom.ifs25039springbootcashflow.adapter.presenter.FinancePresenter;
import org.delcom.ifs25039springbootcashflow.adapter.storage.FileStorage;
import org.delcom.ifs25039springbootcashflow.domain.entity.Role;
import org.delcom.ifs25039springbootcashflow.domain.entity.User;
import org.delcom.ifs25039springbootcashflow.domain.exception.DomainException;
import org.delcom.ifs25039springbootcashflow.domain.repository.IUserRepository;
import org.delcom.ifs25039springbootcashflow.framework.auth.AuthSession;
import org.delcom.ifs25039springbootcashflow.usecase.FinanceAiUseCase;
import org.delcom.ifs25039springbootcashflow.usecase.FinanceUseCase;
import org.delcom.ifs25039springbootcashflow.usecase.UserUseCase;
import com.vaadin.flow.component.combobox.ComboBox;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.BeforeEvent;
import com.vaadin.flow.router.HasUrlParameter;
import com.vaadin.flow.router.OptionalParameter;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;

import java.util.List;

/** (ADMIN) Peninjauan transaksi pengguna lain, read-only. URL: /user-transactions[/{userId}] */
@Route(value = "user-transactions", layout = MainLayout.class)
@PageTitle("Transaksi Pengguna | Cashflow")
public class UserTransactionsView extends VerticalLayout implements HasUrlParameter<Integer>, BeforeEnterObserver {

    private final User viewer;
    private final UserUseCase userUseCase;
    private final FinanceUseCase finance;
    private final FinanceAiUseCase financeAi;
    private final FinancePresenter presenter;
    private final FileStorage storage;

    public UserTransactionsView(IUserRepository userRepository, UserUseCase userUseCase, FinanceUseCase finance,
                                FinanceAiUseCase financeAi, FinancePresenter presenter, FileStorage storage) {
        this.viewer = AuthSession.currentUser(userRepository);
        this.userUseCase = userUseCase;
        this.finance = finance;
        this.financeAi = financeAi;
        this.presenter = presenter;
        this.storage = storage;
        setSizeFull();
        getElement().setAttribute("role", "main");
    }

    private boolean isAdmin() {
        return viewer != null && viewer.getRole() == Role.ADMIN;
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (!isAdmin()) {
            event.forwardTo(FinanceView.class);
        }
    }

    @Override
    public void setParameter(BeforeEvent event, @OptionalParameter Integer userId) {
        removeAll();
        if (!isAdmin()) {
            return;
        }
        try {
            List<User> users = userUseCase.listUsers();
            ComboBox<User> picker = new ComboBox<>("Pengguna");
            picker.setItems(users);
            picker.setItemLabelGenerator(u -> u.getFullName() + " (" + u.getUsername() + ")");
            picker.setWidth("360px");
            picker.addValueChangeListener(e -> {
                if (e.isFromClient() && e.getValue() != null) {
                    getUI().ifPresent(ui -> ui.navigate(UserTransactionsView.class, e.getValue().getId()));
                }
            });
            add(picker);

            if (userId == null) {
                add(new PageCard("Pilih pengguna untuk melihat transaksinya (read-only)."));
                return;
            }
            User target = userUseCase.getUser(userId);
            picker.setValue(target);
            add(new Span("Transaksi milik " + target.getFullName() + " (read-only)"),
                    new TransactionBoard(target.getId(), true, finance, financeAi, presenter, storage));
        } catch (DomainException e) {
            Notifier.error(e.getMessage());
        }
    }
}
