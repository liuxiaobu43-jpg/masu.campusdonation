package com.masu.campusdonation;

import org.springframework.boot.context.event.ApplicationStartedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import java.sql.*;

/**
 * 应用启动时自动执行ENUM修复
 */
@Component
public class EnumFixInitializer {

    private static final String DB_URL = "jdbc:mysql://localhost:3306/campusdonation";
    private static final String DB_USER = "root";
    private static final String DB_PASSWORD = "123456";

    @EventListener(ApplicationStartedEvent.class)
    public void fixEnumOnStartup() {
        System.out.println("\n============================================");
        System.out.println("  应用启动检测 - 检查ENUM定义是否需要修复");
        System.out.println("============================================\n");

        try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD)) {
            // 检查是否需要修复
            if (needsEnumFix(conn)) {
                System.out.println("⚠️  检测到ENUM定义与代码不匹配，开始修复...\n");

                conn.setAutoCommit(false);
                try {
                    fixItemsTable(conn);
                    fixClaimsTable(conn);
                    fixUsersTable(conn);

                    conn.commit();
                    System.out.println("\n✅ ENUM修复完成！\n");
                } catch (Exception e) {
                    conn.rollback();
                    System.err.println("修复失败: " + e.getMessage());
                }
            } else {
                System.out.println("✓ ENUM定义已正确，无需修复\n");
            }
        } catch (SQLException e) {
            System.err.println("无法检测ENUM状态: " + e.getMessage());
        }
    }

    private boolean needsEnumFix(Connection conn) throws SQLException {
        String sql = "SELECT COLUMN_TYPE FROM information_schema.COLUMNS " +
                    "WHERE TABLE_SCHEMA='campusdonation' AND TABLE_NAME='items' " +
                    "AND COLUMN_NAME='category'";
        try (Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
            if (rs.next()) {
                String columnType = rs.getString("COLUMN_TYPE");
                // 检查是否是小写定义
                return columnType.contains("'textbook'") || columnType.contains("'clothing'");
            }
        }
        return false;
    }

    private void fixItemsTable(Connection conn) throws SQLException {
        System.out.println("  修复items表...");

        String[] sqls = {
            "ALTER TABLE items MODIFY COLUMN category ENUM('TEXTBOOK','CLOTHING','STATIONERY','ELECTRONICS','DAILY','OTHER')",
            "ALTER TABLE items MODIFY COLUMN condition_level ENUM('NEW','LIKE_NEW','GOOD','FAIR','POOR')",
            "ALTER TABLE items MODIFY COLUMN pickup_method ENUM('SELF_PICKUP','MAIL_ON_DELIVERY')",
            "ALTER TABLE items MODIFY COLUMN status ENUM('AVAILABLE','RESERVED','DONATED','REMOVED')",
            "UPDATE items SET category = UPPER(category) WHERE category IS NOT NULL",
            "UPDATE items SET condition_level = UPPER(condition_level) WHERE condition_level IS NOT NULL",
            "UPDATE items SET pickup_method = UPPER(pickup_method) WHERE pickup_method IS NOT NULL",
            "UPDATE items SET status = UPPER(status) WHERE status IS NOT NULL"
        };

        for (String sql : sqls) {
            try (Statement stmt = conn.createStatement()) {
                stmt.executeUpdate(sql);
            }
        }
        System.out.println("    ✓ items表修复完成");
    }

    private void fixClaimsTable(Connection conn) throws SQLException {
        System.out.println("  修复claims表...");

        String[] sqls = {
            "ALTER TABLE claims MODIFY COLUMN status ENUM('pending','approved','rejected','cancelled')",
            "UPDATE claims SET status = UPPER(status) WHERE status IS NOT NULL"
        };

        for (String sql : sqls) {
            try (Statement stmt = conn.createStatement()) {
                stmt.executeUpdate(sql);
            }
        }
        System.out.println("    ✓ claims表修复完成");
    }

    private void fixUsersTable(Connection conn) throws SQLException {
        System.out.println("  修复users表...");

        String sql = "ALTER TABLE users MODIFY COLUMN user_level ENUM('frozen','observer','normal','good','excellent')";
        try (Statement stmt = conn.createStatement()) {
            stmt.executeUpdate(sql);
        }
        System.out.println("    ✓ users表修复完成");
    }
}

