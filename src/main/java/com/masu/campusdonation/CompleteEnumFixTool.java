package com.masu.campusdonation;

import java.sql.*;

/**
 * 完整的数据库ENUM修复工具
 * 一步到位修复：ENUM定义 + 数据转换
 */
public class CompleteEnumFixTool {

    private static final String DB_URL = "jdbc:mysql://localhost:3306/campusdonation";
    private static final String DB_USER = "root";
    private static final String DB_PASSWORD = "123456";

    public static void main(String[] args) {
        System.out.println("============================================");
        System.out.println("  完整ENUM修复工具 - 修复ENUM定义和数据");
        System.out.println("============================================\n");

        try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD)) {
            System.out.println("✓ 数据库连接成功\n");
            conn.setAutoCommit(false);

            try {
                // 步骤1：修复items表
                System.out.println("【步骤1】修复items表...");
                fixItemsTableDefinition(conn);
                fixItemsTableData(conn);

                // 步骤2：修复claims表
                System.out.println("\n【步骤2】修复claims表...");
                fixClaimsTableDefinition(conn);
                fixClaimsTableData(conn);

                // 步骤3：修复users表
                System.out.println("\n【步骤3】修复users表...");
                fixUsersTableDefinition(conn);

                // 提交所有更改
                conn.commit();
                System.out.println("\n✓ 所有更改已成功提交\n");

                // 验证
                Thread.sleep(500);
                verifyAllFixes();

            } catch (Exception e) {
                conn.rollback();
                System.err.println("\n✗ 出错，已回滚所有更改");
                throw e;
            }

        } catch (SQLException e) {
            System.err.println("✗ 数据库错误: " + e.getMessage());
            e.printStackTrace();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    // ===== ITEMS表修复 =====

    private static void fixItemsTableDefinition(Connection conn) throws SQLException {
        System.out.println("  1.1 修改items表的ENUM列定义...");

        String[] sqls = {
            "ALTER TABLE items MODIFY COLUMN category ENUM('TEXTBOOK','CLOTHING','STATIONERY','ELECTRONICS','DAILY','OTHER')",
            "ALTER TABLE items MODIFY COLUMN condition_level ENUM('NEW','LIKE_NEW','GOOD','FAIR','POOR')",
            "ALTER TABLE items MODIFY COLUMN pickup_method ENUM('SELF_PICKUP','MAIL_ON_DELIVERY')",
            "ALTER TABLE items MODIFY COLUMN status ENUM('AVAILABLE','RESERVED','DONATED','REMOVED')"
        };

        for (String sql : sqls) {
            try (Statement stmt = conn.createStatement()) {
                stmt.executeUpdate(sql);
            }
        }
        System.out.println("      ✓ 4个列的ENUM定义已更新");
    }

    private static void fixItemsTableData(Connection conn) throws SQLException {
        System.out.println("  1.2 转换items表中的数据为大写...");

        String[] sqls = {
            "UPDATE items SET category = UPPER(category) WHERE category IS NOT NULL",
            "UPDATE items SET condition_level = UPPER(condition_level) WHERE condition_level IS NOT NULL",
            "UPDATE items SET pickup_method = UPPER(pickup_method) WHERE pickup_method IS NOT NULL",
            "UPDATE items SET status = UPPER(status) WHERE status IS NOT NULL"
        };

        int totalRows = 0;
        for (String sql : sqls) {
            try (Statement stmt = conn.createStatement()) {
                int rows = stmt.executeUpdate(sql);
                totalRows += rows;
            }
        }
        System.out.println("      ✓ 共" + totalRows + "行数据已转换");
    }

    // ===== CLAIMS表修复 =====

    private static void fixClaimsTableDefinition(Connection conn) throws SQLException {
        System.out.println("  2.1 修改claims表的ENUM列定义...");

        String sql = "ALTER TABLE claims MODIFY COLUMN status ENUM('PENDING','APPROVED','REJECTED','CANCELLED')";
        try (Statement stmt = conn.createStatement()) {
            stmt.executeUpdate(sql);
        }
        System.out.println("      ✓ status列的ENUM定义已更新");
    }

    private static void fixClaimsTableData(Connection conn) throws SQLException {
        System.out.println("  2.2 转换claims表中的数据为大写...");

        String sql = "UPDATE claims SET status = UPPER(status) WHERE status IS NOT NULL";
        try (Statement stmt = conn.createStatement()) {
            int rows = stmt.executeUpdate(sql);
            System.out.println("      ✓ 共" + rows + "行数据已转换");
        }
    }

    // ===== USERS表修复 =====

    private static void fixUsersTableDefinition(Connection conn) throws SQLException {
        System.out.println("  3.1 修改users表的ENUM列定义（保持小写）...");

        String sql = "ALTER TABLE users MODIFY COLUMN user_level ENUM('frozen','observer','normal','good','excellent')";
        try (Statement stmt = conn.createStatement()) {
            stmt.executeUpdate(sql);
        }
        System.out.println("      ✓ user_level列的ENUM定义已确认");
    }

    // ===== 验证 =====

    private static void verifyAllFixes() throws SQLException {
        System.out.println("【验证修复结果】");

        try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD)) {
            // 验证items表
            System.out.println("\n  Items表数据样本：");
            String sql = "SELECT id, category, condition_level, pickup_method, status FROM items LIMIT 3";
            try (Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
                while (rs.next()) {
                    System.out.println("    ID=" + rs.getInt("id") +
                                     ", category=" + rs.getString("category") +
                                     ", condition=" + rs.getString("condition_level") +
                                     ", method=" + rs.getString("pickup_method") +
                                     ", status=" + rs.getString("status"));
                }
            }

            // 验证claims表
            System.out.println("\n  Claims表数据样本：");
            sql = "SELECT id, status FROM claims LIMIT 3";
            try (Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
                if (!rs.isBeforeFirst()) {
                    System.out.println("    （暂无数据）");
                } else {
                    while (rs.next()) {
                        System.out.println("    ID=" + rs.getInt("id") + ", status=" + rs.getString("status"));
                    }
                }
            }

            // 验证users表
            System.out.println("\n  Users表数据样本：");
            sql = "SELECT id, user_level FROM users LIMIT 3";
            try (Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
                while (rs.next()) {
                    System.out.println("    ID=" + rs.getInt("id") + ", user_level=" + rs.getString("user_level"));
                }
            }

            // 检查ENUM定义
            System.out.println("\n  ENUM定义验证：");
            sql = "SELECT COLUMN_NAME, COLUMN_TYPE FROM information_schema.COLUMNS " +
                  "WHERE TABLE_SCHEMA='campusdonation' AND TABLE_NAME='items' " +
                  "AND COLUMN_NAME IN ('category','condition_level','pickup_method','status')";
            try (Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
                while (rs.next()) {
                    System.out.println("    ✓ " + rs.getString("COLUMN_NAME") + ": " + rs.getString("COLUMN_TYPE"));
                }
            }
        }

        System.out.println("\n============================================");
        System.out.println("  ✅ 修复完成！现在可以重启应用测试接口");
        System.out.println("============================================");
    }
}

