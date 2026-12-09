package org.delcom.ifs25052proyekpbo2026springboot.usecase;

import org.delcom.ifs25052proyekpbo2026springboot.domain.PasswordHasher;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.User;
import org.delcom.ifs25052proyekpbo2026springboot.domain.exception.EntityNotFoundException;
import org.delcom.ifs25052proyekpbo2026springboot.domain.exception.ForbiddenException;
import org.delcom.ifs25052proyekpbo2026springboot.domain.exception.ValidationException;
import org.delcom.ifs25052proyekpbo2026springboot.domain.model.ProcessedImage;
import org.delcom.ifs25052proyekpbo2026springboot.domain.model.UserSummary;
import org.delcom.ifs25052proyekpbo2026springboot.domain.port.IImageProcessor;
import org.delcom.ifs25052proyekpbo2026springboot.domain.port.IImageStore;
import org.delcom.ifs25052proyekpbo2026springboot.domain.repository.IScanRepository;
import org.delcom.ifs25052proyekpbo2026springboot.domain.repository.IUserRepository;

import java.util.List;
import java.util.Map;

/**
 * Use case manajemen profil pengguna dan daftar ringkasan pengguna untuk admin.
 */
public class UserUseCase {

    private final IUserRepository userRepository;
    private final IScanRepository scanRepository;
    private final IImageProcessor imageProcessor;
    private final IImageStore imageStore;

    public UserUseCase(
            IUserRepository userRepository,
            IScanRepository scanRepository,
            IImageProcessor imageProcessor,
            IImageStore imageStore
    ) {
        this.userRepository = userRepository;
        this.scanRepository = scanRepository;
        this.imageProcessor = imageProcessor;
        this.imageStore = imageStore;
    }

    public List<UserSummary> listUserSummaries(User actor) {
        if (actor == null || !actor.isAdmin()) {
            throw new ForbiddenException("Anda tidak memiliki akses ke fitur ini.");
        }
        Map<Integer, Integer> scanCounts = scanRepository.countByUserId();
        return userRepository.findAll().stream()
                .map(user -> new UserSummary(user, scanCounts.getOrDefault(user.getId(), 0)))
                .toList();
    }

    public User getUser(int userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("Pengguna tidak ditemukan."));
    }

    public User updateProfile(int userId, String fullName, String currentPassword, String newPassword) {
        User user = getUser(userId);
        user.updateFullName(fullName);

        if (newPassword != null && !newPassword.isEmpty()) {
            if (!PasswordHasher.matches(currentPassword, user.getPasswordHash())) {
                throw new ValidationException("Kata sandi lama tidak sesuai.");
            }
            if (newPassword.length() < 4) {
                throw new ValidationException("Kata sandi baru minimal 4 karakter.");
            }
            user.updatePasswordHash(PasswordHasher.hash(newPassword));
        }

        return userRepository.save(user);
    }

    public User updatePhoto(int userId, byte[] rawBytes) {
        if (rawBytes == null || rawBytes.length == 0) {
            throw new ValidationException("Pilih atau ambil foto terlebih dahulu.");
        }
        if (rawBytes.length > ScanUseCase.MAX_IMAGE_BYTES) {
            throw new ValidationException("Ukuran foto terlalu besar (maksimal 8 MB).");
        }
        User user = getUser(userId);
        ProcessedImage processed = imageProcessor.processProfile(rawBytes);
        String newPath = imageStore.storeSingle("profiles", processed.bytes());
        String oldPath = user.getPhotoPath();
        user.updatePhotoPath(newPath);
        User saved = userRepository.save(user);
        if (oldPath != null) {
            imageStore.delete(oldPath);
        }
        return saved;
    }
}
