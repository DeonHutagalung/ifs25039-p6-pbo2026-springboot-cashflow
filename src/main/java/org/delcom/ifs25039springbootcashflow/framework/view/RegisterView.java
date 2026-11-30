package org.delcom.ifs25039springbootcashflow.framework.view;

import org.delcom.ifs25039springbootcashflow.domain.exception.DomainException;
import org.delcom.ifs25039springbootcashflow.domain.exception.ValidationException;
import org.delcom.ifs25039springbootcashflow.domain.repository.IUserRepository;
import org.delcom.ifs25039springbootcashflow.framework.auth.AuthSession;
import org.delcom.ifs25039springbootcashflow.usecase.AuthUseCase;
import com.vaadin.flow.component.Key;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.orderedlayout.FlexComponent;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.router.BeforeEnterEvent;
import com.vaadin.flow.router.BeforeEnterObserver;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouterLink;

@Route("register")
@PageTitle("Daftar | Cashflow")
public class RegisterView extends VerticalLayout implements BeforeEnterObserver {

    private final IUserRepository userRepository;
    private final AuthUseCase authUseCase;

    private final TextField fullName = new TextField("Nama lengkap");
    private final TextField username = new TextField("Username");
    private final PasswordField password = new PasswordField("Password");
    private final PasswordField confirm = new PasswordField("Konfirmasi password");
    private final Button registerButton = new Button("Daftar");
    private final ProgressBar progress = DialogUi.progressBar();

    public RegisterView(IUserRepository userRepository, AuthUseCase authUseCase) {
        this.userRepository = userRepository;
        this.authUseCase = authUseCase;

        addClassName("cf-login-wrap");
        getElement().setAttribute("role", "main");
        setSizeFull();
        setAlignItems(FlexComponent.Alignment.CENTER);
        setJustifyContentMode(FlexComponent.JustifyContentMode.CENTER);

        for (com.vaadin.flow.component.HasSize field : new com.vaadin.flow.component.HasSize[]{fullName, username, password, confirm}) {
            field.setWidthFull();
        }
        registerButton.setWidthFull();
        registerButton.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        registerButton.addClickShortcut(Key.ENTER);
        registerButton.addClickListener(e -> register());

        PageCard card = new PageCard();
        card.setWidth("380px");
        card.setMaxWidth("92vw");
        VerticalLayout form = new VerticalLayout(
                new H1("Buat Akun Cashflow"),
                fullName, username, password, confirm, progress, registerButton,
                new RouterLink("Sudah punya akun? Masuk", LoginView.class));
        form.setPadding(false);
        card.add(form);
        add(card);
    }

    private void register() {
        progress.setVisible(true);
        registerButton.setEnabled(false);
        try {
            if (!password.getValue().equals(confirm.getValue())) {
                throw new ValidationException("Konfirmasi password tidak sama");
            }
            authUseCase.register(username.getValue(), password.getValue(), fullName.getValue());
            Notifier.ok("Registrasi berhasil. Silakan masuk.");
            UI.getCurrent().navigate(LoginView.class);
        } catch (DomainException e) {
            Notifier.error(e.getMessage());
        } finally {
            progress.setVisible(false);
            registerButton.setEnabled(true);
        }
    }

    @Override
    public void beforeEnter(BeforeEnterEvent event) {
        if (AuthSession.currentUser(userRepository) != null) {
            event.forwardTo(FinanceView.class);
        }
    }
}
