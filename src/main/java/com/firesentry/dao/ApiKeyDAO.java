package com.firesentry.dao;

import com.firesentry.config.DatabaseConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Akses data untuk tabel api_keys.
 * Mengelola API key yang digunakan oleh REST API Fire Sentry.
 */
public class ApiKeyDAO {

    public record ApiKey(int id, String key, String name, boolean active, String createdAt) {}

    /** Buat API key baru. */
    public void create(String apiKey, String keyName) throws SQLException {
        String sql = "INSERT INTO api_keys (api_key, key_name, is_active) VALUES (?, ?, TRUE)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, apiKey);
            ps.setString(2, keyName);
            ps.executeUpdate();
        }
    }

    /** Ambil semua API key. */
    public List<ApiKey> getAll() throws SQLException {
        List<ApiKey> result = new ArrayList<>();
        String sql = "SELECT id, api_key, key_name, is_active, created_at FROM api_keys ORDER BY created_at DESC";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                result.add(new ApiKey(
                        rs.getInt("id"),
                        rs.getString("api_key"),
                        rs.getString("key_name"),
                        rs.getBoolean("is_active"),
                        rs.getString("created_at")
                ));
            }
        }
        return result;
    }

    /** Aktifkan / nonaktifkan API key. */
    public void setActive(int id, boolean active) throws SQLException {
        String sql = "UPDATE api_keys SET is_active = ? WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, active);
            ps.setInt(2, id);
            ps.executeUpdate();
        }
    }

    /** Hapus API key. */
    public void delete(int id) throws SQLException {
        String sql = "DELETE FROM api_keys WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    /** Cek apakah key ini valid (aktif). */
    public boolean isValid(String apiKey) throws SQLException {
        String sql = "SELECT 1 FROM api_keys WHERE api_key = ? AND is_active = TRUE";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, apiKey);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }
}
