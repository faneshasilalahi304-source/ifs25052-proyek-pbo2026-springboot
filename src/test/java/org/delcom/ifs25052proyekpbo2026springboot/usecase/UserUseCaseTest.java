package org.delcom.ifs25052proyekpbo2026springboot.usecase;

import org.delcom.ifs25052proyekpbo2026springboot.adapter.repository.ScanRepository;
import org.delcom.ifs25052proyekpbo2026springboot.adapter.repository.UserRepository;
import org.delcom.ifs25052proyekpbo2026springboot.domain.PasswordHasher;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.Role;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.ScanSource;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.ScanStatus;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.User;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.WasteCategory;
import org.delcom.ifs25052proyekpbo2026springboot.domain.exception.EntityNotFoundException;
import org.delcom.ifs25052proyekpbo2026springboot.domain.exception.ForbiddenException;
import org.delcom.ifs25052proyekpbo2026springboot.domain.exception.ValidationException;
import org.delcom.ifs25052proyekpbo2026springboot.domain.model.ProcessedImage;
import org.delcom.ifs25052proyekpbo2026springboot.domain.model.ScanDraft;
import org.delcom.ifs25052proyekpbo2026springboot.domain.model.UserSummary;
import org.delcom.ifs25052proyekpbo2026springboot.domain.port.IImageProcessor;
import org.delcom.ifs25052proyekpbo2026springboot.domain.port.IImageStore;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UserUseCaseTest {

    private UserRepository userRepository;
    private ScanRepository scanRepository;
    private List<String> deletedPhotos;
    private UserUseCase userUseCase;

    @BeforeEach
    void setUp() {
        userRepository = new UserRepository();
        scanRepository = new ScanRepository();
        deletedPhotos = new ArrayList<>();
        AtomicInteger photoSeq = new AtomicInteger(1);

        IImageProcessor processor = new IImageProcessor() {
            @Override
            public ProcessedImage process(byte[] raw) {
                return null;
            }

            @Override
            public ProcessedImage processProfile(byte[] raw) {
                return new ProcessedImage(new byte[]{1, 2}, "image/jpeg", 200, 200);
            }

            @Override
            public ProcessedImage thumbnail(ProcessedImage image, int maxSide) {
                return null;
            }
        };
        IImageStore store = new IImageStore() {
            @Override
            public String store(String subDir, byte[] jpegBytes, byte[] thumbnailBytes) {
                return null;
            }

            @Override
            public String storeSingle(String subDir, byte[] jpegBytes) {
                return subDir + "/p" + photoSeq.getAndIncrement() + ".jpg";
            }

            @Override
            public void delete(String relativePath) {
                deletedPhotos.add(relativePath);
            }
        };
        userUseCase = new UserUseCase(userRepository, scanRepository, processor, store);
    }

    @Test
    void listUserSummariesEnforcesAdminAndIncludesCounts() {
        User admin = userRepository.saveNew("admin", PasswordHasher.hash("admin"), "Admin", Role.ADMIN);
        User sari = userRepository.saveNew("sari", PasswordHasher.hash("1234"), "Sari", Role.USER);
        scanRepository.saveNew(new ScanDraft(sari.getId(), null, ScanSource.MANUAL, ScanStatus.CLASSIFIED, null,
                List.of(new ScanDraft.DraftItem("Daun", WasteCategory.ORGANIK, null, 1.0, null)),
                LocalDateTime.of(2026, 12, 9, 10, 0)));

        assertThrows(ForbiddenException.class, () -> userUseCase.listUserSummaries(null));
        assertThrows(ForbiddenException.class, () -> userUseCase.listUserSummaries(sari));

        List<UserSummary> summaries = userUseCase.listUserSummaries(admin);
        assertEquals(2, summaries.size());
        assertEquals(0, summaries.get(0).scanCount());
        assertEquals(1, summaries.get(1).scanCount());
    }

    @Test
    void updateProfileAndPhotoWorkWithValidation() {
        User sari = userRepository.saveNew("sari", PasswordHasher.hash("lama123"), "Sari", Role.USER);
        assertThrows(EntityNotFoundException.class, () -> userUseCase.getUser(999));

        // Update name only (null & empty newPassword)
        assertEquals("Sari Dewi", userUseCase.updateProfile(sari.getId(), "Sari Dewi", null, null).getFullName());
        assertEquals("Sari Dua", userUseCase.updateProfile(sari.getId(), "Sari Dua", null, "").getFullName());

        // Password validation
        assertThrows(ValidationException.class, () -> userUseCase.updateProfile(sari.getId(), "Sari Dua", "salah", "baru123"));
        assertThrows(ValidationException.class, () -> userUseCase.updateProfile(sari.getId(), "Sari Dua", "lama123", "123"));

        User updated = userUseCase.updateProfile(sari.getId(), "Sari Tiga", "lama123", "baru123");
        assertTrue(PasswordHasher.matches("baru123", updated.getPasswordHash()));

        // Photo validation & old photo deletion
        assertThrows(ValidationException.class, () -> userUseCase.updatePhoto(sari.getId(), null));
        assertThrows(ValidationException.class, () -> userUseCase.updatePhoto(sari.getId(), new byte[0]));
        assertThrows(ValidationException.class, () -> userUseCase.updatePhoto(sari.getId(), new byte[ScanUseCase.MAX_IMAGE_BYTES + 1]));

        User withPhoto1 = userUseCase.updatePhoto(sari.getId(), new byte[]{1, 2});
        assertEquals("profiles/p1.jpg", withPhoto1.getPhotoPath());
        assertTrue(deletedPhotos.isEmpty());

        User withPhoto2 = userUseCase.updatePhoto(sari.getId(), new byte[]{3, 4});
        assertEquals("profiles/p2.jpg", withPhoto2.getPhotoPath());
        assertEquals(List.of("profiles/p1.jpg"), deletedPhotos);
    }
}
