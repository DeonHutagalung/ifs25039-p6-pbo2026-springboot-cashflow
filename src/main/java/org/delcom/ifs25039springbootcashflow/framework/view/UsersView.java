package org.delcom.ifs25039springbootcashflow.framework.view;

import org.delcom.ifs25039springbootcashflow.domain.entity.Role;
import org.delcom.ifs25039springbootcashflow.domain.entity.User;
import org.delcom.ifs25039springbootcashflow.domain.exception.DomainException;
import org.delcom.ifs25039springbootcashflow.domain.repository.IUserRepository;
import org.delcom.ifs25039springbootcashflow.framework.auth.AuthSession;
import org.delcom.ifs25039springbootcashflow.usecase.UserUseCase;
import com.vaadin.flow.component.avatar.Avatar;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import org.delcom.ifs25039springbootcashflow.adapter.storage.FileStorage;

/** (ADMIN) Daftar seluruh pengguna sistem. */
@Route(value = "users", layout = MainLayout.class)
@PageTitle("Pengguna | Cashflow")
public class UsersView extends VerticalLayout implements BeforeEnterObserver {

    private final User viewer;

    public UsersView(IUserRepository userRepository, UserUseCase userUseCase) {
        this.viewer = AuthSession.currentUser(userRepository);
        setSizeFull();
        getElement().setAttribute("role", "main");
        if (viewer == null || viewer.getRole() != Role.ADMIN) {
            return;
        }

        Grid<User> grid = new Grid<>();
        GridStyles.apply(grid);
        grid.addComponentColumn(u -> {
            Avatar avatar = new Avatar(u.getFullName());
            if (u.getPhotoPath() != null) {
                avatar.setImage(FileStorage.urlOf(u.getPhotoPath()));
            }
            return avatar;
        }).setHeader("").setAutoWidth(true).setFlexGrow(0);
        grid.addColumn(User::getId).setHeader("ID").setSortable(true).setAutoWidth(true).setFlexGrow(0);
        grid.addColumn(User::getUsername).setHeader("Username").setSortable(true);
        grid.addColumn(User::getFullName).setHeader("Nama lengkap").setSortable(true).setFlexGrow(1);
        grid.addColumn(u -> u.getRole().label()).setHeader("Role").setSortable(true).setAutoWidth(true);
        grid.addComponentColumn(u -> {
            Button open = new Button("Lihat Transaksi", VaadinIcon.EYE.create(),
                    e -> getUI().ifPresent(ui -> ui.navigate(UserTransactionsView.class, u.getId())));
            open.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
            return open;
        }).setHeader("Aksi").setAutoWidth(true).setFlexGrow(0);

        try {
            grid.setItems(userUseCase.listUsers());
        } catch (DomainException e) {
            Notifier.error(e.getMessage());
        }
        add(new PageCard("Daftar Pengguna"), grid);
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (viewer == null || viewer.getRole() != Role.ADMIN) {
            event.forwardTo(FinanceView.class);
        }
    }
}
