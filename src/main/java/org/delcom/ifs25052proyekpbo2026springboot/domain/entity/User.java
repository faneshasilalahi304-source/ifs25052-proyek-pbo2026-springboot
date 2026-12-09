package org.delcom.ifs25052proyekpbo2026springboot.domain.entity;

import org.delcom.ifs25052proyekpbo2026springboot.domain.exception.ValidationException;

/**
 * Entitas pengguna PilahPintar.
 */
public class User {

    private final int id;
    private final String username;
    private String passwordHash;
    private String fullName;
    private final Role role;
    private String photoPath;

    public User(int id, String username, String passwordHash, String fullName, Role role, String photoPath) {
        if (username == null || username.isBlank()) {
            throw new ValidationException("Username tidak boleh kosong.");
        }
        if (passwordHash == null || passwordHash.isBlank()) {
            throw new ValidationException("Hash kata sandi tidak boleh kosong.");
        }
        if (fullName == null || fullName.isBlank()) {
            throw new ValidationException("Nama lengkap tidak boleh kosong.");
        }
        if (role == null) {
            throw new ValidationException("Peran pengguna wajib diisi.");
        }
        this.id = id;
        this.username = username;
        this.passwordHash = passwordHash;
        this.fullName = fullName.trim();
        this.role = role;
        this.photoPath = photoPath;
    }

    public int getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getFullName() {
        return fullName;
    }

    public Role getRole() {
        return role;
    }

    public String getPhotoPath() {
        return photoPath;
    }

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }

    public void updateFullName(String newFullName) {
        if (newFullName == null || newFullName.isBlank() || newFullName.trim().length() > 100) {
            throw new ValidationException("Nama lengkap harus antara 1 sampai 100 karakter.");
        }
        this.fullName = newFullName.trim();
    }

    public void updatePasswordHash(String newPasswordHash) {
        if (newPasswordHash == null || newPasswordHash.isBlank()) {
            throw new ValidationException("Hash kata sandi tidak boleh kosong.");
        }
        this.passwordHash = newPasswordHash;
    }

    public void updatePhotoPath(String newPhotoPath) {
        this.photoPath = newPhotoPath;
    }
}
