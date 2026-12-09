package org.delcom.ifs25052proyekpbo2026springboot.usecase;

import org.delcom.ifs25052proyekpbo2026springboot.adapter.repository.UserRepository;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.Role;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.User;
import org.delcom.ifs25052proyekpbo2026springboot.domain.exception.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthUseCaseTest {

    private UserRepository userRepository;
    private AuthUseCase authUseCase;

    @BeforeEach
    void setUp() {
        userRepository = new UserRepository();
        authUseCase = new AuthUseCase(userRepository);
    }

    @Test
    void registersAndLogsInUser() {
        User registered = authUseCase.register("  Sari.Dewi_1 ", "rahasia", "  Sari Dewi  ");
        assertEquals("sari.dewi_1", registered.getUsername());
        assertEquals("Sari Dewi", registered.getFullName());
        assertEquals(Role.USER, registered.getRole());

        User loggedIn = authUseCase.login("SARI.DEWI_1", "rahasia");
        assertEquals(registered.getId(), loggedIn.getId());
    }

    @Test
    void validatesRegisterInputsAndDuplicates() {
        assertThrows(ValidationException.class, () -> authUseCase.register(null, "abcd", "Sari"));
        assertThrows(ValidationException.class, () -> authUseCase.register("ab", "abcd", "Sari"));
        assertThrows(ValidationException.class, () -> authUseCase.register("bad user!", "abcd", "Sari"));
        assertThrows(ValidationException.class, () -> authUseCase.register("sari", null, "Sari"));
        assertThrows(ValidationException.class, () -> authUseCase.register("sari", "123", "Sari"));
        assertThrows(ValidationException.class, () -> authUseCase.register("sari", "1234", null));
        assertThrows(ValidationException.class, () -> authUseCase.register("sari", "1234", " "));
        assertThrows(ValidationException.class, () -> authUseCase.register("sari", "1234", "a".repeat(101)));

        authUseCase.register("sari", "1234", "Sari");
        assertThrows(ValidationException.class, () -> authUseCase.register("SARI", "1234", "Sari Lain"));
    }

    @Test
    void rejectsInvalidLoginWithGenericMessage() {
        authUseCase.register("sari", "1234", "Sari");
        String expected = "Username atau kata sandi salah.";

        assertEquals(expected, assertThrows(ValidationException.class, () -> authUseCase.login(null, "1234")).getMessage());
        assertEquals(expected, assertThrows(ValidationException.class, () -> authUseCase.login(" ", "1234")).getMessage());
        assertEquals(expected, assertThrows(ValidationException.class, () -> authUseCase.login("sari", null)).getMessage());
        assertEquals(expected, assertThrows(ValidationException.class, () -> authUseCase.login("sari", "")).getMessage());
        assertEquals(expected, assertThrows(ValidationException.class, () -> authUseCase.login("unknown", "1234")).getMessage());
        assertEquals(expected, assertThrows(ValidationException.class, () -> authUseCase.login("sari", "salah")).getMessage());
    }

    @Test
    void ensuresRootAdminIdempotently() {
        authUseCase.ensureRootAdmin("Admin", "admin123");
        User admin = userRepository.findByUsername("admin").orElseThrow();
        assertTrue(admin.isAdmin());

        authUseCase.ensureRootAdmin("admin", "otherpass");
        assertEquals(1, userRepository.findAll().size());
    }
}
