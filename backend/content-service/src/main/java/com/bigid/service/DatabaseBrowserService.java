package com.bigid.service;

import com.bigid.domain.UserAccount;
import com.bigid.exception.ApiException;
import java.sql.ResultSetMetaData;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DatabaseBrowserService {

    private static final Set<String> HIDDEN_COLUMNS = Set.of(
            "password", "password_hash", "token", "token_hash", "secret", "jwt"
    );

    private final JdbcTemplate jdbc;
    private final SocialService socialService;

    public DatabaseBrowserService(JdbcTemplate jdbc, SocialService socialService) {
        this.jdbc = jdbc;
        this.socialService = socialService;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> tables(UserAccount admin) {
        requireAdmin(admin);
        return jdbc.query("""
                SELECT c.relname AS name,
                       COALESCE(s.n_live_tup, 0) AS row_estimate
                FROM pg_class c
                JOIN pg_namespace n ON n.oid = c.relnamespace
                LEFT JOIN pg_stat_user_tables s ON s.relid = c.oid
                WHERE n.nspname = 'public' AND c.relkind = 'r'
                ORDER BY c.relname
                """, (rs, rowNum) -> {
            Map<String, Object> table = new LinkedHashMap<>();
            String name = rs.getString("name");
            table.put("name", name);
            table.put("rowEstimate", rs.getLong("row_estimate"));
            table.put("rowCount", countRows(name));
            return table;
        });
    }

    @Transactional(readOnly = true)
    public Map<String, Object> table(UserAccount admin, String name, int page, int size) {
        requireAdmin(admin);
        String table = requireTable(name);
        int safeSize = Math.min(Math.max(size, 1), 100);
        int safePage = Math.max(page, 0);
        long total = countRows(table);
        List<String> columns = columns(table);
        List<Map<String, Object>> rows = jdbc.query(
                "SELECT * FROM " + quote(table) + " ORDER BY 1 LIMIT ? OFFSET ?",
                (rs, rowNum) -> readRow(rs.getMetaData(), rs),
                safeSize,
                safePage * safeSize
        );
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("name", table);
        payload.put("columns", columns);
        payload.put("rows", rows);
        payload.put("page", safePage);
        payload.put("size", safeSize);
        payload.put("totalElements", total);
        payload.put("totalPages", (int) Math.ceil(total / (double) safeSize));
        return payload;
    }

    private void requireAdmin(UserAccount admin) {
        if (!socialService.isAdmin(admin)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Admin access required");
        }
    }

    private String requireTable(String name) {
        if (name == null || !name.matches("[a-zA-Z0-9_]+")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Unknown table");
        }
        Integer found = jdbc.queryForObject("""
                SELECT COUNT(*) FROM information_schema.tables
                WHERE table_schema = 'public' AND table_name = ?
                """, Integer.class, name);
        if (found == null || found == 0) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Table not found");
        }
        return name;
    }

    private long countRows(String table) {
        Long count = jdbc.queryForObject("SELECT COUNT(*) FROM " + quote(table), Long.class);
        return count == null ? 0 : count;
    }

    private List<String> columns(String table) {
        return jdbc.query("""
                SELECT column_name FROM information_schema.columns
                WHERE table_schema = 'public' AND table_name = ?
                ORDER BY ordinal_position
                """, (rs, rowNum) -> rs.getString(1), table);
    }

    private Map<String, Object> readRow(ResultSetMetaData meta, java.sql.ResultSet rs) throws java.sql.SQLException {
        Map<String, Object> row = new LinkedHashMap<>();
        for (int i = 1; i <= meta.getColumnCount(); i++) {
            String column = meta.getColumnLabel(i);
            Object value = rs.getObject(i);
            if (HIDDEN_COLUMNS.contains(column.toLowerCase(Locale.ROOT))) {
                row.put(column, value == null ? null : "********");
            } else {
                row.put(column, value == null ? null : String.valueOf(value));
            }
        }
        return row;
    }

    private String quote(String identifier) {
        return "\"" + identifier.replace("\"", "") + "\"";
    }
}
