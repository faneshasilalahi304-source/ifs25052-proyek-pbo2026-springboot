package org.delcom.ifs25052proyekpbo2026springboot.adapter.repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

final class JdbcHelper {

    private JdbcHelper() {
    }

    static int readGeneratedId(PreparedStatement ps) throws SQLException {
        ResultSet keys = ps.getGeneratedKeys();
        try {
            if (!keys.next()) {
                throw new SQLException("ID baru tidak dikembalikan database");
            }
            return keys.getInt(1);
        } finally {
            keys.close();
        }
    }

    static void rollbackQuietly(Connection connection) {
        if (connection == null) {
            return;
        }
        try {
            connection.rollback();
        } catch (SQLException ignored) {
        }
    }

    static void closeQuietly(AutoCloseable resource) {
        if (resource == null) {
            return;
        }
        try {
            resource.close();
        } catch (Exception ignored) {
        }
    }
}
