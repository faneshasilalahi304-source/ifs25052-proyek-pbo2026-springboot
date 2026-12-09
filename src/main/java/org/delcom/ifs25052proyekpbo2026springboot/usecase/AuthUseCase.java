package org.delcom.ifs25052proyekpbo2026springboot.usecase;

import org.delcom.ifs25052proyekpbo2026springboot.domain.PasswordHasher;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.Role;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.User;
import org.delcom.ifs25052proyekpbo2026springboot.domain.exception.ValidationException;
import org.delcom.ifs25052proyekpbo2026springboot.domain.repository.IUserRepository;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Use case autentikasi: registrasi, login, dan seeding admin awal.
 */
public class AuthUseCase {

    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[a-z0-9._]{3,30}$");
    private static final String GENERIC_LOGIN_ERROR = "Username atau kata sandi salah.";

    private final IUserRepository userRepository;

    public AuthUseCase(IUserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public User register(String username, String password, String fullName) {
        String normalizedUsername = normalizeUsername(username);
        if (!USERNAME_PATTERN.matcher(normalizedUsername).matches()) {
            throw new ValidationException("Username harus 3 sampai 30 karakter huruf kecil, angka, titik, atau garis bawah.");
        }
        if (password == null || password.length() < 4) {
            throw new ValidationException("Kata sandi minimal 4 karakter.");
        }
        if (fullName == null || fullName.isBlank() || fullName.trim().length() > 100) {
            throw new ValidationException("Nama lengkap harus antara 1 sampai 100 karakter.");
        }
        if (userRepository.findByUsername(normalizedUsername).isPresent()) {
            throw new ValidationException("Username sudah digunakan.");
        }
        String hash = PasswordHasher.hash(password);
        return userRepository.saveNew(normalizedUsername, hash, fullName.trim(), Role.USER);
    }

    public User login(String username, String password) {
        if (username == null || username.isBlank() || password == null || password.isEmpty()) {
            throw new ValidationException(GENERIC_LOGIN_ERROR);
        }
        String normalized = normalizeUsername(username);
        User user = userRepository.findByUsername(normalized)
                .orElseThrow(() -> new ValidationException(GENERIC_LOGIN_ERROR));
        if (!PasswordHasher.matches(password, user.getPasswordHash())) {
            throw new ValidationException(GENERIC_LOGIN_ERROR);
        }
        return user;
    }

    public void ensureRootAdmin(String username, String password) {
        String normalized = normalizeUsername(username);
        if (userRepository.findByUsername(normalized).isPresent()) {
            return;
        }
        String hash = PasswordHasher.hash(password);
        userRepository.saveNew(normalized, hash, "Administrator", Role.ADMIN);
    }

    private static String normalizeUsername(String username) {
        return username == null ? "" : username.trim().toLowerCase(Locale.ROOT);
    }
}
