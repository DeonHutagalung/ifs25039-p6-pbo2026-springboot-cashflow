package org.delcom.ifs25039springbootcashflow.framework.view;

import org.delcom.ifs25039springbootcashflow.adapter.presenter.FinancePresenter;
import org.delcom.ifs25039springbootcashflow.adapter.storage.FileStorage;
import org.delcom.ifs25039springbootcashflow.domain.entity.User;
import org.delcom.ifs25039springbootcashflow.domain.repository.IUserRepository;
import org.delcom.ifs25039springbootcashflow.framework.auth.AuthSession;
import org.delcom.ifs25039springbootcashflow.usecase.FinanceAiUseCase;
import org.delcom.ifs25039springbootcashflow.usecase.FinanceUseCase;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.RouteAlias;
import com.vaadin.flow.router.Route;

/** Dashboard transaksi milik akun yang login (USER & ADMIN). */
@Route(value = "", layout = MainLayout.class)
@RouteAlias(value = "dashboard", layout = MainLayout.class)
@PageTitle("Transaksi | Cashflow")
public class FinanceView extends VerticalLayout {

    public FinanceView(IUserRepository userRepository, FinanceUseCase finance, FinanceAiUseCase financeAi,
                       FinancePresenter presenter, FileStorage storage) {
        setSizeFull();
        getElement().setAttribute("role", "main");
        User user = AuthSession.currentUser(userRepository);
        if (user == null) {
            return; // MainLayout.beforeEnter akan mengalihkan ke /login
        }
        add(new TransactionBoard(user.getId(), false, finance, financeAi, presenter, storage));
    }
}
