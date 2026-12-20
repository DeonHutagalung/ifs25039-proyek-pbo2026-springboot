package org.delcom.ifs25039springbootjam.usecase;

import org.delcom.ifs25039springbootjam.domain.PasswordHasher;
import org.delcom.ifs25039springbootjam.domain.entity.Chronotype;
import org.delcom.ifs25039springbootjam.domain.entity.User;
import org.delcom.ifs25039springbootjam.domain.exception.DomainException;
import org.delcom.ifs25039springbootjam.domain.exception.EntityNotFoundException;
import org.delcom.ifs25039springbootjam.domain.exception.ValidationException;
import org.delcom.ifs25039springbootjam.domain.repository.IUserRepository;

import java.util.Comparator;
import java.util.List;

/** Use case manajemen pengguna dan profil (termasuk chronotype dan nilai waktu). */
public class UserUseCase {

    private static final int MIN_PASSWORD = 8;
    private static final int MIN_WORK_HOURS = 1;
    private static final int MAX_WORK_HOURS = 744;

    private final IUserRepository users;
    private final PasswordHasher passwordHasher;

    public UserUseCase(IUserRepository users, PasswordHasher passwordHasher) {
        this.users = users;
        this.passwordHasher = passwordHasher;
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

    /** Memperbarui profil; newPassword kosong/null berarti password tidak diubah. */
    public User updateProfile(int id, String fullName, String newPassword, String confirmPassword,
                              Chronotype chronotype, Long monthlyTarget, Integer workHoursPerMonth)
            throws DomainException {
        User user = getUser(id);
        if (fullName == null || fullName.isBlank()) {
            throw new ValidationException("Nama lengkap tidak boleh kosong");
        }
        if (monthlyTarget != null && monthlyTarget < 0) {
            throw new ValidationException("Target bulanan tidak boleh negatif");
        }
        if (workHoursPerMonth != null && (workHoursPerMonth < MIN_WORK_HOURS || workHoursPerMonth > MAX_WORK_HOURS)) {
            throw new ValidationException("Jam kerja per bulan harus antara 1 sampai 744");
        }
        user.setFullName(fullName.trim());
        user.setChronotype(chronotype);
        user.setMonthlyTarget(monthlyTarget);
        user.setWorkHoursPerMonth(workHoursPerMonth);
        if (newPassword != null && !newPassword.isEmpty()) {
            if (newPassword.length() < MIN_PASSWORD) {
                throw new ValidationException("Password minimal " + MIN_PASSWORD + " karakter");
            }
            if (!newPassword.equals(confirmPassword)) {
                throw new ValidationException("Konfirmasi password tidak sama");
            }
            user.setPasswordHash(passwordHasher.hash(newPassword));
        }
        return users.update(user);
    }

    public User updatePhoto(int id, String photoPath) throws DomainException {
        User user = getUser(id);
        user.setPhotoPath(photoPath);
        return users.update(user);
    }
}
