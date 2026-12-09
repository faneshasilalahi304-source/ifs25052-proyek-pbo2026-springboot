package org.delcom.ifs25052proyekpbo2026springboot.adapter.repository;

import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.DictionaryEntry;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.WasteCategory;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.WasteSubCategory;
import org.delcom.ifs25052proyekpbo2026springboot.domain.repository.IDictionaryRepository;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

public class JdbcDictionaryRepository implements IDictionaryRepository {

    private final DataSource dataSource;

    public JdbcDictionaryRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public DictionaryEntry saveNew(DictionaryEntry draft) {
        String sql = "INSERT INTO waste_dictionary (name, name_key, aliases, category, sub_category, tip, created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, draft.getName());
            ps.setString(2, draft.getNameKey());
            ps.setString(3, String.join(",", draft.getAliases()));
            ps.setString(4, draft.getCategory().name());
            ps.setString(5, draft.getSubCategory() != null ? draft.getSubCategory().name() : null);
            ps.setString(6, draft.getTip());
            ps.setTimestamp(7, Timestamp.valueOf(draft.getCreatedAt()));
            ps.setTimestamp(8, Timestamp.valueOf(draft.getUpdatedAt()));
            ps.executeUpdate();
            int id = JdbcHelper.readGeneratedId(ps);
            return new DictionaryEntry(id, draft.getName(), draft.getNameKey(), draft.getAliases(),
                    draft.getCategory(), draft.getSubCategory(), draft.getTip(),
                    draft.getCreatedAt(), draft.getUpdatedAt());
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal menyimpan entri kamus", e);
        }
    }

    @Override
    public DictionaryEntry save(DictionaryEntry entity) {
        String sql = "UPDATE waste_dictionary SET name = ?, name_key = ?, aliases = ?, category = ?, sub_category = ?, tip = ?, updated_at = ? WHERE id = ?";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, entity.getName());
            ps.setString(2, entity.getNameKey());
            ps.setString(3, String.join(",", entity.getAliases()));
            ps.setString(4, entity.getCategory().name());
            ps.setString(5, entity.getSubCategory() != null ? entity.getSubCategory().name() : null);
            ps.setString(6, entity.getTip());
            ps.setTimestamp(7, Timestamp.valueOf(entity.getUpdatedAt()));
            ps.setInt(8, entity.getId());
            ps.executeUpdate();
            return entity;
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal memperbarui entri kamus", e);
        }
    }

    @Override
    public Optional<DictionaryEntry> findById(Integer id) {
        String sql = "SELECT id, name, name_key, aliases, category, sub_category, tip, created_at, updated_at FROM waste_dictionary WHERE id = ?";
        return queryOptional(sql, ps -> ps.setInt(1, id));
    }

    @Override
    public Optional<DictionaryEntry> findByNameKey(String nameKey) {
        String sql = "SELECT id, name, name_key, aliases, category, sub_category, tip, created_at, updated_at FROM waste_dictionary WHERE name_key = ?";
        return queryOptional(sql, ps -> ps.setString(1, nameKey));
    }

    @Override
    public List<DictionaryEntry> findAll() {
        String sql = "SELECT id, name, name_key, aliases, category, sub_category, tip, created_at, updated_at FROM waste_dictionary ORDER BY name";
        List<DictionaryEntry> entries = new ArrayList<>();
        try (Connection connection = dataSource.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                entries.add(mapRow(rs));
            }
            return entries;
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal mengambil daftar kamus", e);
        }
    }

    @Override
    public void deleteById(Integer id) {
        String sql = "DELETE FROM waste_dictionary WHERE id = ?";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal menghapus entri kamus", e);
        }
    }

    @Override
    public long count() {
        String sql = "SELECT COUNT(*) FROM waste_dictionary";
        try (Connection connection = dataSource.getConnection();
             PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getLong(1);
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal menghitung entri kamus", e);
        }
    }

    private Optional<DictionaryEntry> queryOptional(String sql, JdbcUserRepository.StatementBinder binder) {
        Connection connection = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            connection = dataSource.getConnection();
            ps = connection.prepareStatement(sql);
            binder.bind(ps);
            rs = ps.executeQuery();
            if (rs.next()) {
                return Optional.of(mapRow(rs));
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new IllegalStateException("Gagal mencari entri kamus", e);
        } finally {
            JdbcHelper.closeQuietly(rs);
            JdbcHelper.closeQuietly(ps);
            JdbcHelper.closeQuietly(connection);
        }
    }

    private DictionaryEntry mapRow(ResultSet rs) throws SQLException {
        String rawAliases = rs.getString("aliases");
        List<String> aliases = rawAliases.isBlank()
                ? List.of()
                : Arrays.stream(rawAliases.split(",")).map(String::trim).toList();
        String sub = rs.getString("sub_category");
        return new DictionaryEntry(
                rs.getInt("id"),
                rs.getString("name"),
                rs.getString("name_key"),
                aliases,
                WasteCategory.valueOf(rs.getString("category")),
                sub != null ? WasteSubCategory.valueOf(sub) : null,
                rs.getString("tip"),
                rs.getTimestamp("created_at").toLocalDateTime(),
                rs.getTimestamp("updated_at").toLocalDateTime()
        );
    }
}
