package org.delcom.ifs25039springbootjam.usecase;

import org.delcom.ifs25039springbootjam.domain.PasswordHasher;
import org.delcom.ifs25039springbootjam.domain.entity.Role;
import org.delcom.ifs25039springbootjam.domain.entity.User;
import org.delcom.ifs25039springbootjam.domain.exception.DomainException;
import org.delcom.ifs25039springbootjam.domain.exception.ValidationException;
import org.delcom.ifs25039springbootjam.domain.repository.IUserRepository;

import java.util.Locale;
import java.util.regex.Pattern;

/** Use case autentikasi: registrasi, login, dan seeding admin awal. */
public class AuthUseCase {

    private static final Pattern USERNAME = Pattern.compile("^[a-z0-9._-]{3,50}$");
    private static final int MIN_PASSWORD = 8;

    private final IUserRepository users;
    private final PasswordHasher passwordHasher;

    public AuthUseCase(IUserRepository users, PasswordHasher passwordHasher) {
        this.users = users;
        this.passwordHasher = passwordHasher;
    }

    public User register(String username, String password, String fullName) throws DomainException {
        String normalized = normalize(username);
        if (!USERNAME.matcher(normalized).matches()) {
            throw new ValidationException(
                    "Username 3-50 karakter: huruf kecil, angka, titik, garis bawah, atau strip");
        }
        if (password == null || password.length() < MIN_PASSWORD) {
            throw new ValidationException("Password minimal " + MIN_PASSWORD + " karakter");
        }
        if (fullName == null || fullName.isBlank()) {
            throw new ValidationException("Nama lengkap tidak boleh kosong");
        }
        if (users.findByUsername(normalized).isPresent()) {
            throw new ValidationException("Username sudah dipakai");
        }
        return users.save(normalized, passwordHasher.hash(password), fullName.trim(), Role.USER);
    }

    public User login(String username, String password) throws DomainException {
        String normalized = normalize(username);
        if (normalized.isEmpty() || password == null || password.isEmpty()) {
            throw new ValidationException("Username dan password wajib diisi");
        }
        User user = users.findByUsername(normalized).orElse(null);
        if (user == null || !passwordHasher.matches(password, user.getPasswordHash())) {
            throw new ValidationException("Username atau password salah");
        }
        return user;
    }

    /** Seed admin dari ROOT_USERNAME / ROOT_PASSWORD secara idempoten. */
    public User ensureRootAdmin(String username, String password) throws DomainException {
        String normalized = normalize(username);
        if (normalized.isEmpty() || password == null || password.isEmpty()) {
            throw new ValidationException("ROOT_USERNAME dan ROOT_PASSWORD wajib diisi");
        }
        User existing = users.findByUsername(normalized).orElse(null);
        if (existing != null) {
            return existing;
        }
        return users.save(normalized, passwordHasher.hash(password), "Administrator", Role.ADMIN);
    }

    private static String normalize(String username) {
        return username == null ? "" : username.trim().toLowerCase(Locale.ROOT);
    }
}
