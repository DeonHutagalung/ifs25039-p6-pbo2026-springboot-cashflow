package org.delcom.ifs25039springbootcashflow.framework.view;

import org.delcom.ifs25039springbootcashflow.adapter.storage.FileStorage;
import org.delcom.ifs25039springbootcashflow.domain.entity.User;
import org.delcom.ifs25039springbootcashflow.domain.exception.DomainException;
import org.delcom.ifs25039springbootcashflow.domain.repository.IUserRepository;
import org.delcom.ifs25039springbootcashflow.framework.auth.AuthSession;
import org.delcom.ifs25039springbootcashflow.usecase.UserUseCase;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.avatar.Avatar;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.progressbar.ProgressBar;
import com.vaadin.flow.component.textfield.PasswordField;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.component.upload.receivers.MemoryBuffer;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.RouteAlias;
import com.vaadin.flow.router.Route;

import java.io.IOException;

/** Pengaturan profil: nama, password, foto. */
@Route(value = "profile", layout = MainLayout.class)
@RouteAlias(value = "settings", layout = MainLayout.class)
@PageTitle("Profil | Cashflow")
public class ProfileView extends VerticalLayout {

    public ProfileView(IUserRepository userRepository, UserUseCase userUseCase, FileStorage storage) {
        getElement().setAttribute("role", "main");
        User user = AuthSession.currentUser(userRepository);
        if (user == null) {
            return;
        }
        int userId = user.getId();
        String oldPhoto = user.getPhotoPath();

        Avatar avatar = new Avatar(user.getFullName());
        avatar.setHeight("96px");
        avatar.setWidth("96px");
        if (oldPhoto != null && !oldPhoto.isBlank()) {
            avatar.setImage(FileStorage.urlOf(oldPhoto));
        }

        TextField username = new TextField("Username");
        username.setValue(user.getUsername());
        username.setReadOnly(true);
        TextField fullName = new TextField("Nama lengkap");
        fullName.setValue(user.getFullName());
        PasswordField newPassword = new PasswordField("Password baru (kosongkan bila tidak diubah)");
        PasswordField confirm = new PasswordField("Konfirmasi password baru");
        for (com.vaadin.flow.component.HasSize f : new com.vaadin.flow.component.HasSize[]{username, fullName, newPassword, confirm}) {
            f.setWidthFull();
        }

        MemoryBuffer buffer = new MemoryBuffer();
        Upload upload = new Upload(buffer);
        upload.setAcceptedFileTypes("image/png", "image/jpeg", "image/gif", "image/webp");
        upload.setMaxFiles(1);
        upload.setMaxFileSize((int) FileStorage.MAX_BYTES);
        upload.setDropLabel(new Span("Seret foto profil ke sini"));
        String[] photoName = new String[1];
        byte[][] photoData = new byte[1][];
        upload.addSucceededListener(e -> {
            try {
                photoData[0] = buffer.getInputStream().readAllBytes();
                photoName[0] = e.getFileName();
            } catch (IOException ex) {
                Notifier.error("Gagal membaca file foto");
            }
        });
        upload.addFileRejectedListener(e -> Notifier.error(e.getErrorMessage()));
        upload.getElement().addEventListener("file-remove", e -> {
            photoData[0] = null;
            photoName[0] = null;
        });

        ProgressBar bar = DialogUi.progressBar();
        Button save = new Button("Simpan Perubahan");
        save.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        save.addClickListener(e -> Async.run(bar, () -> {
            userUseCase.updateProfile(userId, fullName.getValue(), newPassword.getValue(), confirm.getValue());
            if (photoData[0] != null) {
                String stored = storage.store(photoName[0], photoData[0]);
                try {
                    userUseCase.updatePhoto(userId, stored);
                } catch (DomainException ex) {
                    storage.delete(stored);
                    throw ex;
                }
                storage.delete(oldPhoto);
            }
            return userId;
        }, id -> {
            Notifier.ok("Profil berhasil diperbarui");
            UI.getCurrent().getPage().reload(); // segarkan avatar & nama di sidebar
        }, Notifier::error, save));

        PageCard card = new PageCard("Profil Saya");
        card.setMaxWidth("520px");
        VerticalLayout form = new VerticalLayout(avatar, username, fullName, newPassword, confirm,
                new Span("Foto profil (opsional)"), upload, bar, save);
        form.setPadding(false);
        card.add(form);
        add(card);
    }
}
