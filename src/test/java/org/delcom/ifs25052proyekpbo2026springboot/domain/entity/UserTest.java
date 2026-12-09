package org.delcom.ifs25052proyekpbo2026springboot.domain.entity;

import org.delcom.ifs25052proyekpbo2026springboot.domain.exception.ValidationException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UserTest {

    @Test
    void createsAndUpdatesValidUser() {
        User admin = new User(1, "admin", "hash", "Pengelola PilahPintar", Role.ADMIN, "profiles/a.jpg");
        assertEquals(1, admin.getId());
        assertEquals("admin", admin.getUsername());
        assertEquals("hash", admin.getPasswordHash());
        assertEquals("Pengelola PilahPintar", admin.getFullName());
        assertEquals(Role.ADMIN, admin.getRole());
        assertEquals("profiles/a.jpg", admin.getPhotoPath());
        assertTrue(admin.isAdmin());

        admin.updateFullName("  Admin Baru  ");
        assertEquals("Admin Baru", admin.getFullName());
        admin.updatePasswordHash("newhash");
        assertEquals("newhash", admin.getPasswordHash());
        admin.updatePhotoPath(null);
        assertNull(admin.getPhotoPath());

        User regular = new User(2, "sari", "hash", "Sari", Role.USER, null);
        assertFalse(regular.isAdmin());
    }

    @Test
    void validatesInvariantsOnConstructionAndUpdates() {
        assertThrows(ValidationException.class, () -> new User(1, null, "h", "N", Role.USER, null));
        assertThrows(ValidationException.class, () -> new User(1, " ", "h", "N", Role.USER, null));
        assertThrows(ValidationException.class, () -> new User(1, "u", null, "N", Role.USER, null));
        assertThrows(ValidationException.class, () -> new User(1, "u", " ", "N", Role.USER, null));
        assertThrows(ValidationException.class, () -> new User(1, "u", "h", null, Role.USER, null));
        assertThrows(ValidationException.class, () -> new User(1, "u", "h", " ", Role.USER, null));
        assertThrows(ValidationException.class, () -> new User(1, "u", "h", "N", null, null));

        User user = new User(1, "u", "h", "N", Role.USER, null);
        assertThrows(ValidationException.class, () -> user.updateFullName(null));
        assertThrows(ValidationException.class, () -> user.updateFullName(" "));
        assertThrows(ValidationException.class, () -> user.updateFullName("a".repeat(101)));
        assertThrows(ValidationException.class, () -> user.updatePasswordHash(null));
        assertThrows(ValidationException.class, () -> user.updatePasswordHash(" "));
    }
}
