package org.delcom.ifs25039springbootcashflow.usecase;

import org.delcom.ifs25039springbootcashflow.domain.PasswordHasher;
import org.delcom.ifs25039springbootcashflow.domain.entity.User;
import org.delcom.ifs25039springbootcashflow.domain.exception.DomainException;
import org.delcom.ifs25039springbootcashflow.domain.exception.EntityNotFoundException;
import org.delcom.ifs25039springbootcashflow.domain.exception.ValidationException;
import org.delcom.ifs25039springbootcashflow.domain.repository.IUserRepository;

import java.util.Comparator;
import java.util.List;

public class UserUseCase {

    private static final int MIN_PASSWORD = 6;

    private final IUserRepository users;

    public UserUseCase(IUserRepository users) {
        this.users = users;
    }

    public List<User> listUsers() throws DomainException {
        return users.findAll().stream()
                .sorted(Comparator.comparing(User::getId))
                .toList();
    }

    public User getUser(int id) throws DomainException {
        if (id <= 0) {
            throw new ValidationException("ID pengguna tidak valid");
        }
        return users.findById(id).orElseThrow(() -> new EntityNotFoundException("Pengguna", id));
    }

    /** newPassword kosong/null = password tidak diubah. */
    public User updateProfile(int id, String fullName, String newPassword, String confirmPassword)
            throws DomainException {
        User user = getUser(id);
        if (fullName == null || fullName.isBlank()) {
            throw new ValidationException("Nama lengkap tidak boleh kosong");
        }
        user.setFullName(fullName.trim());
        if (newPassword != null && !newPassword.isEmpty()) {
            if (newPassword.length() < MIN_PASSWORD) {
                throw new ValidationException("Password minimal " + MIN_PASSWORD + " karakter");
            }
            if (!newPassword.equals(confirmPassword)) {
                throw new ValidationException("Konfirmasi password tidak sama");
            }
            user.setPasswordHash(PasswordHasher.hash(newPassword));
        }
        return users.update(user);
    }

    public User updatePhoto(int id, String photoPath) throws DomainException {
        User user = getUser(id);
        user.setPhotoPath(photoPath);
        return users.update(user);
    }
}
