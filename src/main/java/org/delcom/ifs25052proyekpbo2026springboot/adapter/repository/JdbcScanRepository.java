package org.delcom.ifs25052proyekpbo2026springboot.adapter.repository;

import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.FeedbackStatus;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.Scan;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.ScanItem;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.ScanSource;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.ScanStatus;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.WasteCategory;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.WasteSubCategory;
import org.delcom.ifs25052proyekpbo2026springboot.domain.model.FeedbackRecord;
import org.delcom.ifs25052proyekpbo2026springboot.domain.model.ScanDraft;
import org.delcom.ifs25052proyekpbo2026springboot.domain.repository.IScanRepository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class JdbcScanRepository implements IScanRepository {

    private final DataSource dataSource;

    public JdbcScanRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Scan saveNew(ScanDraft draft) {
        String insertScanSql = "INSERT INTO scans (user_id, image_path, source, status, note, created_at) VALUES (?, ?, ?, ?, ?, ?)";
        String insertItemSql = "INSERT INTO scan_items (scan_id, label, category, sub_category, confidence, reason, feedback, corrected_category) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        Connection connection = null;
        try {
            connection = dataSource.getConnection();
            connection.setAutoCommit(false);

            int scanId;
            try (PreparedStatement scanPs = connection.prepareStatement(insertScanSql, Statement.RETURN_GENERATED_KEYS)) {
                scanPs.setInt(1, draft.userId());
                scanPs.setString(2, draft.imagePath());
                scanPs.setString(3, draft.source().name());
                scanPs.setString(4, draft.status().name());
                scanPs.setString(5, draft.note());
                scanPs.setTimestamp(6, Timestamp.valueOf(draft.createdAt()));
                scanPs.executeUpdate();
                scanId = JdbcHelper.readGeneratedId(scanPs);
            }

            List<ScanItem> savedItems = new ArrayList<>();
            try (PreparedStatement itemPs = connection.prepareStatement(insertItemSql, Statement.RETURN_GENERATED_KEYS)) {
                for (ScanDraft.DraftItem item : draft.items()) {
                    itemPs.setInt(1, scanId);
                    itemPs.setString(2, item.label());
                    itemPs.setString(3, item.category().name());
                    itemPs.setString(4, item.subCategory() != null ? item.subCategory().name() : null);
                    itemPs.setDouble(5, item.confidence());
                    itemPs.setString(6, item.reason());
                    itemPs.setString(7, FeedbackStatus.NONE.name());
                    itemPs.setString(8, null);
                    itemPs.executeUpdate();
                    int itemId = JdbcHelper.readGeneratedId(itemPs);
                    savedItems.add(new ScanItem(
                            itemId, item.label(), item.category(), item.subCategory(),
                            item.confidence(), item.reason(), FeedbackStatus.NONE, null
                    ));
                }
            }

            connection.commit();
            return new Scan(scanId, draft.userId(), draft.imagePath(), draft.source(),
                    draft.status(), draft.note(), savedItems, draft.createdAt());
        } catch (SQLException e) {
            JdbcHelper.rollbackQuietly(connection);
            throw new IllegalStateException("Gagal menyimpan hasil pindai", e);
        } finally {
            JdbcHelper.closeQuietly(connection);
        }
    }

    @Override
    public Scan save(Scan entity) {
        String sql = "UPDATE scans SET image_path = ?, note = ? WHERE id = ?";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, entity.getImagePath());
            ps.setString(2, entity.getNote());
            ps.setInt(3, entity.getId());
            ps.executeUpdate();
            return entity;
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal memperbarui data pindai", e);
        }
    }

    @Override
    public Optional<Scan> findById(Integer id) {
        String sql = "SELECT id, user_id, image_path, source, status, note, created_at FROM scans WHERE id = ?";
        Connection connection = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            connection = dataSource.getConnection();
            ps = connection.prepareStatement(sql);
            ps.setInt(1, id);
            rs = ps.executeQuery();
            if (rs.next()) {
                return Optional.of(mapScanRow(connection, rs));
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal mencari data pindai", e);
        } finally {
            JdbcHelper.closeQuietly(rs);
            JdbcHelper.closeQuietly(ps);
            JdbcHelper.closeQuietly(connection);
        }
    }

    @Override
    public List<Scan> findAll() {
        String sql = "SELECT id, user_id, image_path, source, status, note, created_at FROM scans ORDER BY id";
        return queryScans(sql, ps -> {
        });
    }

    @Override
    public List<Scan> findByUserId(int userId) {
        String sql = "SELECT id, user_id, image_path, source, status, note, created_at FROM scans WHERE user_id = ? ORDER BY created_at DESC, id DESC";
        return queryScans(sql, ps -> ps.setInt(1, userId));
    }

    @Override
    public void deleteById(Integer id) {
        String sql = "DELETE FROM scans WHERE id = ?";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal menghapus data pindai", e);
        }
    }

    @Override
    public int countAiScansSince(int userId, LocalDateTime since) {
        String sql = "SELECT COUNT(*) FROM scans WHERE user_id = ? AND source IN ('AI_VISION', 'AI_TEXT') AND created_at >= ?";
        Connection connection = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            connection = dataSource.getConnection();
            ps = connection.prepareStatement(sql);
            ps.setInt(1, userId);
            ps.setTimestamp(2, Timestamp.valueOf(since));
            rs = ps.executeQuery();
            rs.next();
            return rs.getInt(1);
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal menghitung kuota pindai AI", e);
        } finally {
            JdbcHelper.closeQuietly(rs);
            JdbcHelper.closeQuietly(ps);
            JdbcHelper.closeQuietly(connection);
        }
    }

    @Override
    public void updateItemFeedback(int scanId, int itemId, FeedbackStatus feedback, WasteCategory correctedCategory) {
        String sql = "UPDATE scan_items SET feedback = ?, corrected_category = ? WHERE id = ? AND scan_id = ?";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, feedback.name());
            ps.setString(2, correctedCategory != null ? correctedCategory.name() : null);
            ps.setInt(3, itemId);
            ps.setInt(4, scanId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal menyimpan umpan balik pindai", e);
        }
    }

    @Override
    public Map<Integer, Integer> countByUserId() {
        String sql = "SELECT user_id, COUNT(*) AS total FROM scans GROUP BY user_id";
        Map<Integer, Integer> counts = new HashMap<>();
        try (Connection connection = dataSource.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                counts.put(rs.getInt("user_id"), rs.getInt("total"));
            }
            return counts;
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal menghitung jumlah pindai per pengguna", e);
        }
    }

    @Override
    public List<FeedbackRecord> findRecentCorrections(int limit) {
        String sql = """
                SELECT i.label, i.category, i.corrected_category, i.confidence, s.created_at
                FROM scan_items i
                JOIN scans s ON s.id = i.scan_id
                WHERE s.source IN ('AI_VISION', 'AI_TEXT') AND i.feedback = 'CORRECTED'
                ORDER BY s.created_at DESC, i.id DESC
                LIMIT ?
                """;
        List<FeedbackRecord> records = new ArrayList<>();
        Connection connection = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            connection = dataSource.getConnection();
            ps = connection.prepareStatement(sql);
            ps.setInt(1, limit);
            rs = ps.executeQuery();
            while (rs.next()) {
                records.add(new FeedbackRecord(
                        rs.getString("label"),
                        WasteCategory.valueOf(rs.getString("category")),
                        WasteCategory.valueOf(rs.getString("corrected_category")),
                        rs.getDouble("confidence"),
                        rs.getTimestamp("created_at").toLocalDateTime()
                ));
            }
            return records;
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal mengambil daftar koreksi pindai", e);
        } finally {
            JdbcHelper.closeQuietly(rs);
            JdbcHelper.closeQuietly(ps);
            JdbcHelper.closeQuietly(connection);
        }
    }

    private List<Scan> queryScans(String sql, JdbcUserRepository.StatementBinder binder) {
        List<Scan> scans = new ArrayList<>();
        Connection connection = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            connection = dataSource.getConnection();
            ps = connection.prepareStatement(sql);
            binder.bind(ps);
            rs = ps.executeQuery();
            while (rs.next()) {
                scans.add(mapScanRow(connection, rs));
            }
            return scans;
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal mengambil daftar pindai", e);
        } finally {
            JdbcHelper.closeQuietly(rs);
            JdbcHelper.closeQuietly(ps);
            JdbcHelper.closeQuietly(connection);
        }
    }

    private Scan mapScanRow(Connection connection, ResultSet rs) throws SQLException {
        int scanId = rs.getInt("id");
        List<ScanItem> items = loadItems(connection, scanId);
        return new Scan(
                scanId,
                rs.getInt("user_id"),
                rs.getString("image_path"),
                ScanSource.valueOf(rs.getString("source")),
                ScanStatus.valueOf(rs.getString("status")),
                rs.getString("note"),
                items,
                rs.getTimestamp("created_at").toLocalDateTime()
        );
    }

    private List<ScanItem> loadItems(Connection connection, int scanId) throws SQLException {
        String sql = "SELECT id, label, category, sub_category, confidence, reason, feedback, corrected_category FROM scan_items WHERE scan_id = ? ORDER BY id";
        List<ScanItem> items = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, scanId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String sub = rs.getString("sub_category");
                    String corrected = rs.getString("corrected_category");
                    items.add(new ScanItem(
                            rs.getInt("id"),
                            rs.getString("label"),
                            WasteCategory.valueOf(rs.getString("category")),
                            sub != null ? WasteSubCategory.valueOf(sub) : null,
                            rs.getDouble("confidence"),
                            rs.getString("reason"),
                            FeedbackStatus.valueOf(rs.getString("feedback")),
                            corrected != null ? WasteCategory.valueOf(corrected) : null
                    ));
                }
            }
        }
        return items;
    }
}
