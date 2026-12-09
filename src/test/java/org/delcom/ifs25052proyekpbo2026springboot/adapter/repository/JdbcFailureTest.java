package org.delcom.ifs25052proyekpbo2026springboot.adapter.repository;

import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.DictionaryEntry;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.FeedbackStatus;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.Role;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.Scan;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.ScanSource;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.ScanStatus;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.User;
import org.delcom.ifs25052proyekpbo2026springboot.domain.entity.WasteCategory;
import org.delcom.ifs25052proyekpbo2026springboot.domain.model.ScanDraft;
import org.junit.jupiter.api.Test;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class JdbcFailureTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 9, 10, 0);

    @Test
    void wrapsSqlExceptionsAcrossAllJdbcRepositories() throws Exception {
        DataSource broken = mock(DataSource.class);
        when(broken.getConnection()).thenThrow(new SQLException("boom"));

        assertThrows(IllegalStateException.class, () -> SchemaInitializer.initialize(broken));

        JdbcUserRepository userRepo = new JdbcUserRepository(broken);
        assertThrows(IllegalStateException.class, () -> userRepo.saveNew("a", "h", "A", Role.USER));
        assertThrows(IllegalStateException.class, () -> userRepo.save(new User(1, "a", "h", "A", Role.USER, null)));
        assertThrows(IllegalStateException.class, () -> userRepo.deleteById(1));
        assertThrows(IllegalStateException.class, () -> userRepo.findById(1));
        assertThrows(IllegalStateException.class, () -> userRepo.findByUsername("a"));
        assertThrows(IllegalStateException.class, userRepo::findAll);

        JdbcScanRepository scanRepo = new JdbcScanRepository(broken);
        ScanDraft draft = new ScanDraft(1, null, ScanSource.MANUAL, ScanStatus.CLASSIFIED, null,
                List.of(new ScanDraft.DraftItem("Daun", WasteCategory.ORGANIK, null, 1.0, null)), NOW);
        Scan scan = new Scan(1, 1, null, ScanSource.MANUAL, ScanStatus.NOT_WASTE, null, List.of(), NOW);
        assertThrows(IllegalStateException.class, () -> scanRepo.saveNew(draft));
        assertThrows(IllegalStateException.class, () -> scanRepo.save(scan));
        assertThrows(IllegalStateException.class, () -> scanRepo.findById(1));
        assertThrows(IllegalStateException.class, scanRepo::findAll);
        assertThrows(IllegalStateException.class, () -> scanRepo.findByUserId(1));
        assertThrows(IllegalStateException.class, () -> scanRepo.deleteById(1));
        assertThrows(IllegalStateException.class, () -> scanRepo.countAiScansSince(1, NOW));
        assertThrows(IllegalStateException.class, () -> scanRepo.updateItemFeedback(1, 1, FeedbackStatus.CONFIRMED, null));
        assertThrows(IllegalStateException.class, scanRepo::countByUserId);
        assertThrows(IllegalStateException.class, () -> scanRepo.findRecentCorrections(5));

        JdbcDictionaryRepository dictRepo = new JdbcDictionaryRepository(broken);
        DictionaryEntry entry = new DictionaryEntry(1, "Botol", "botol", List.of(), WasteCategory.ANORGANIK, null, null, NOW, NOW);
        assertThrows(IllegalStateException.class, () -> dictRepo.saveNew(entry));
        assertThrows(IllegalStateException.class, () -> dictRepo.save(entry));
        assertThrows(IllegalStateException.class, () -> dictRepo.findById(1));
        assertThrows(IllegalStateException.class, () -> dictRepo.findByNameKey("botol"));
        assertThrows(IllegalStateException.class, dictRepo::findAll);
        assertThrows(IllegalStateException.class, () -> dictRepo.deleteById(1));
        assertThrows(IllegalStateException.class, dictRepo::count);
    }

    @Test
    void jdbcHelperHandlesEmptyGeneratedKeysRollbackAndCloseExceptions() throws Exception {
        PreparedStatement ps = mock(PreparedStatement.class);
        ResultSet emptyKeys = mock(ResultSet.class);
        when(ps.getGeneratedKeys()).thenReturn(emptyKeys);
        when(emptyKeys.next()).thenReturn(false);

        assertThrows(SQLException.class, () -> JdbcHelper.readGeneratedId(ps));

        JdbcHelper.rollbackQuietly(null);
        Connection failingRollbackConn = mock(Connection.class);
        doThrow(new SQLException("rollback failed")).when(failingRollbackConn).rollback();
        JdbcHelper.rollbackQuietly(failingRollbackConn);

        JdbcHelper.closeQuietly(null);
        AutoCloseable failingClose = () -> {
            throw new SQLException("close failed");
        };
        JdbcHelper.closeQuietly(failingClose);

        DataSource ds = mock(DataSource.class);
        Connection conn = mock(Connection.class);
        PreparedStatement insertPs = mock(PreparedStatement.class);
        when(ds.getConnection()).thenReturn(conn);
        when(conn.prepareStatement(anyString(), anyInt())).thenReturn(insertPs);
        when(insertPs.getGeneratedKeys()).thenReturn(emptyKeys);

        assertThrows(IllegalStateException.class,
                () -> new JdbcUserRepository(ds).saveNew("u", "h", "U", Role.USER));
    }
}
