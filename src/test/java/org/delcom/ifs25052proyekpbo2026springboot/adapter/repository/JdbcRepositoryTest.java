package org.delcom.ifs25052proyekpbo2026springboot.adapter.repository;

import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.DictionaryEntry;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.FeedbackStatus;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.Role;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.Scan;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.ScanSource;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.ScanStatus;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.User;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.WasteCategory;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.WasteSubCategory;
import org.delcom.ifs25052proyekpbo2026springboot.domain.model.FeedbackRecord;
import org.delcom.ifs25052proyekpbo2026springboot.domain.model.ScanDraft;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.when;

class JdbcRepositoryTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-09T03:00:00Z"), ZoneId.of("Asia/Jakarta"));
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 9, 10, 0);

    private DataSource dataSource;
    private JdbcUserRepository userRepo;
    private JdbcScanRepository scanRepo;
    private JdbcDictionaryRepository dictRepo;

    @BeforeEach
    void setUp() {
        JdbcDataSource ds = new JdbcDataSource();
        ds.setURL("jdbc:h2:mem:repo_" + UUID.randomUUID() + ";MODE=PostgreSQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE");
        ds.setUser("sa");
        ds.setPassword("");
        this.dataSource = ds;
        SchemaInitializer.initialize(ds);
        this.userRepo = new JdbcUserRepository(ds);
        this.scanRepo = new JdbcScanRepository(ds);
        this.dictRepo = new JdbcDictionaryRepository(ds);
    }

    @Test
    void userCrudWorks() {
        User u = userRepo.saveNew("sari", "hash", "Sari Dewi", Role.USER);
        assertEquals(1, userRepo.findAll().size());
        assertTrue(userRepo.findById(u.getId()).isPresent());
        assertTrue(userRepo.findByUsername("SARI").isPresent());
        assertTrue(userRepo.findById(999).isEmpty());

        u.updateFullName("Sari Update");
        u.updatePhotoPath("profiles/sari.jpg");
        userRepo.save(u);
        assertEquals("Sari Update", userRepo.findById(u.getId()).orElseThrow().getFullName());
        assertEquals("profiles/sari.jpg", userRepo.findById(u.getId()).orElseThrow().getPhotoPath());

        userRepo.deleteById(u.getId());
        assertTrue(userRepo.findById(u.getId()).isEmpty());
    }

    @Test
    void scanCrudCascadeQuotaAndCorrectionsWork() throws Exception {
        User u1 = userRepo.saveNew("sari", "h1", "Sari", Role.USER);
        User u2 = userRepo.saveNew("dimas", "h2", "Dimas", Role.USER);

        Scan saved = scanRepo.saveNew(new ScanDraft(
                u1.getId(), "scans/a.jpg", ScanSource.AI_VISION, ScanStatus.CLASSIFIED, "catatan",
                List.of(
                        new ScanDraft.DraftItem("Botol", WasteCategory.ANORGANIK, WasteSubCategory.PLASTIK, 0.92, "PET"),
                        new ScanDraft.DraftItem("Baterai", WasteCategory.RESIDU, null, 0.55, null)
                ),
                NOW
        ));
        Scan manual = scanRepo.saveNew(new ScanDraft(
                u2.getId(), null, ScanSource.MANUAL, ScanStatus.CLASSIFIED, null,
                List.of(new ScanDraft.DraftItem("Daun", WasteCategory.ORGANIK, WasteSubCategory.DAUN_RANTING, 1.0, null)),
                NOW.minusDays(1)
        ));

        assertEquals(2, scanRepo.findAll().size());
        assertEquals(1, scanRepo.findByUserId(u1.getId()).size());
        assertTrue(scanRepo.findById(999).isEmpty());

        Scan loaded = scanRepo.findById(saved.getId()).orElseThrow();
        assertEquals(2, loaded.getItems().size());
        assertNull(loaded.getItems().get(1).getSubCategory());

        Scan updated = new Scan(saved.getId(), u1.getId(), null, saved.getSource(), saved.getStatus(), "baru", saved.getItems(), saved.getCreatedAt());
        scanRepo.save(updated);
        assertNull(scanRepo.findById(saved.getId()).orElseThrow().getImagePath());

        assertEquals(1, scanRepo.countAiScansSince(u1.getId(), NOW.minusHours(1)));
        assertEquals(0, scanRepo.countAiScansSince(u1.getId(), NOW.plusHours(1)));

        scanRepo.updateItemFeedback(saved.getId(), saved.getItems().get(0).getId(), FeedbackStatus.CONFIRMED, null);
        scanRepo.updateItemFeedback(saved.getId(), saved.getItems().get(1).getId(), FeedbackStatus.CORRECTED, WasteCategory.B3);

        Scan afterFeedback = scanRepo.findById(saved.getId()).orElseThrow();
        assertEquals(WasteCategory.B3, afterFeedback.getItems().get(1).getCorrectedCategory());

        assertEquals(Map.of(u1.getId(), 1, u2.getId(), 1), scanRepo.countByUserId());

        List<FeedbackRecord> corrections = scanRepo.findRecentCorrections(10);
        assertEquals(1, corrections.size());
        assertEquals(WasteCategory.B3, corrections.get(0).correctedCategory());

        scanRepo.deleteById(saved.getId());
        assertTrue(scanRepo.findById(saved.getId()).isEmpty());
        try (Connection c = dataSource.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT COUNT(*) FROM scan_items WHERE scan_id = ?")) {
            ps.setInt(1, saved.getId());
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                assertEquals(0, rs.getInt(1));
            }
        }
        assertTrue(scanRepo.findById(manual.getId()).isPresent());
    }

    @Test
    void scanInsertRollsBackOnItemInsertFailure() throws Exception {
        User u = userRepo.saveNew("sari", "h1", "Sari", Role.USER);

        DataSource dsSpy = spy(dataSource);
        Connection realConn = dataSource.getConnection();
        Connection connSpy = spy(realConn);
        doReturn(connSpy).when(dsSpy).getConnection();
        when(connSpy.prepareStatement(anyString(), anyInt())).thenAnswer(inv -> {
            String sql = inv.getArgument(0);
            if (sql.contains("scan_items")) {
                throw new SQLException("simulasi gagal item");
            }
            return realConn.prepareStatement(sql, (int) inv.getArgument(1));
        });

        JdbcScanRepository failingRepo = new JdbcScanRepository(dsSpy);
        ScanDraft draft = new ScanDraft(u.getId(), null, ScanSource.AI_VISION, ScanStatus.CLASSIFIED, null,
                List.of(new ScanDraft.DraftItem("Botol", WasteCategory.ANORGANIK, null, 0.9, null)), NOW);

        assertThrows(IllegalStateException.class, () -> failingRepo.saveNew(draft));
        assertTrue(scanRepo.findAll().isEmpty());
    }

    @Test
    void dictionaryCrudAndSeedWork() {
        DictionarySeed.seedIfEmpty(dictRepo, CLOCK);
        long seeded = dictRepo.count();
        assertTrue(seeded >= 60);
        DictionarySeed.seedIfEmpty(dictRepo, CLOCK);
        assertEquals(seeded, dictRepo.count());

        DictionaryEntry custom = dictRepo.saveNew(new DictionaryEntry(
                0, "Kaleng Cat", "kaleng cat baru", List.of(), WasteCategory.B3, null, "Simpan aman", NOW, NOW));
        assertTrue(dictRepo.findById(custom.getId()).isPresent());
        assertTrue(dictRepo.findById(99999).isEmpty());
        assertTrue(dictRepo.findByNameKey("kaleng cat baru").isPresent());

        DictionaryEntry edited = new DictionaryEntry(
                custom.getId(), "Kaleng Cat Bekas", "kaleng cat baru", List.of("kaleng", "cat"),
                WasteCategory.B3, WasteSubCategory.OBAT_KIMIA, "Serahkan ke B3", NOW, NOW.plusMinutes(5));
        dictRepo.save(edited);
        DictionaryEntry reloaded = dictRepo.findById(custom.getId()).orElseThrow();
        assertEquals(List.of("kaleng", "cat"), reloaded.getAliases());
        assertEquals(WasteSubCategory.OBAT_KIMIA, reloaded.getSubCategory());

        dictRepo.save(new DictionaryEntry(
                custom.getId(), "Kaleng Cat Tanpa Sub", "kaleng cat baru", List.of(),
                WasteCategory.B3, null, null, NOW, NOW.plusMinutes(10)));
        assertNull(dictRepo.findById(custom.getId()).orElseThrow().getSubCategory());
        assertTrue(dictRepo.findAll().size() >= 61);

        dictRepo.deleteById(custom.getId());
        assertTrue(dictRepo.findById(custom.getId()).isEmpty());
    }
}
