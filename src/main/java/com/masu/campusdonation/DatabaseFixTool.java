package com.masu.campusdonation;

import java.sql.*;

/**
 * 数据库枚举值修复工具
 * 用于修复数据库中存储的小写枚举值为大写格式
 */
public class DatabaseFixTool {

    private static final String DB_URL = "jdbc:mysql://localhost:3306/campusdonation";
    private static final String DB_USER = "root";
    private static final String DB_PASSWORD = "123456";

    public static void main(String[] args) {
        System.out.println("========== 开始修复数据库枚举值 ==========");

        try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD)) {
            System.out.println("✓ 数据库连接成功");

            // 禁用自动提交，确保事务完整性
            conn.setAutoCommit(false);

            try {
                // 1. 修复items表
                fixItemsTable(conn);

                // 2. 修复claims表
                fixClaimsTable(conn);

                // 3. 修复users表
                fixUsersTable(conn);

                // 提交事务
                conn.commit();
                System.out.println("\n✓ 事务已提交");

                // 4. 验证修复结果（新连接）
                Thread.sleep(500);
                verifyFixes();

                System.out.println("\n========== 修复完成 ==========");
            } catch (Exception e) {
                conn.rollback();
                throw e;
            }

        } catch (SQLException e) {
            System.err.println("✗ 数据库操作失败: " + e.getMessage());
            e.printStackTrace();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static void fixItemsTable(Connection conn) throws SQLException {
        System.out.println("\n【1】修复items表...");

        String[] updateStatements = {
            "UPDATE items SET category = UPPER(category) WHERE category IS NOT NULL",
            "UPDATE items SET condition_level = UPPER(condition_level) WHERE condition_level IS NOT NULL",
            "UPDATE items SET pickup_method = UPPER(pickup_method) WHERE pickup_method IS NOT NULL",
            "UPDATE items SET status = UPPER(status) WHERE status IS NOT NULL"
        };

        int totalUpdated = 0;
        for (String sql : updateStatements) {
            try (Statement stmt = conn.createStatement()) {
                int rows = stmt.executeUpdate(sql);
                if (rows > 0) {
                    System.out.println("  ✓ " + sql.substring(0, Math.min(60, sql.length())) + "... [" + rows + " rows]");
                    totalUpdated += rows;
                }
            }
        }
        System.out.println("  总共更新了 " + totalUpdated + " 条items记录");
    }

    private static void fixClaimsTable(Connection conn) throws SQLException {
        System.out.println("\n【2】修复claims表...");

        String[] updateStatements = {
            "UPDATE claims SET status = UPPER(status) WHERE status IS NOT NULL"
        };

        int totalUpdated = 0;
        for (String sql : updateStatements) {
            try (Statement stmt = conn.createStatement()) {
                int rows = stmt.executeUpdate(sql);
                if (rows > 0) {
                    System.out.println("  ✓ " + sql.substring(0, Math.min(60, sql.length())) + "... [" + rows + " rows]");
                    totalUpdated += rows;
                }
            }
        }
        System.out.println("  总共更新了 " + totalUpdated + " 条claims记录");
    }

    private static void fixUsersTable(Connection conn) throws SQLException {
        System.out.println("\n【3】修复users表...");

        // 注意：User.UserLevel定义为小写，所以保持小写
        String[] updateStatements = {
            "UPDATE users SET user_level = LOWER(user_level) WHERE user_level IS NOT NULL"
        };

        int totalUpdated = 0;
        for (String sql : updateStatements) {
            try (Statement stmt = conn.createStatement()) {
                int rows = stmt.executeUpdate(sql);
                if (rows > 0) {
                    System.out.println("  ✓ " + sql.substring(0, Math.min(60, sql.length())) + "... [" + rows + " rows]");
                    totalUpdated += rows;
                }
            }
        }
        System.out.println("  总共更新了 " + totalUpdated + " 条users记录");
    }

    private static void verifyFixes() throws SQLException {
        System.out.println("\n【4】验证修复结果...");

        try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD)) {
            // 检查items表的枚举值
            System.out.println("\n  Items表中的枚举值：");
            String sql = "SELECT DISTINCT category, condition_level, pickup_method, status FROM items LIMIT 5";
            try (Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
                while (rs.next()) {
                    System.out.println("    - category: " + rs.getString("category") +
                                     ", condition_level: " + rs.getString("condition_level") +
                                     ", pickup_method: " + rs.getString("pickup_method") +
                                     ", status: " + rs.getString("status"));
                }
            }

            // 检查claims表的状态值
            System.out.println("\n  Claims表中的状态值：");
            sql = "SELECT DISTINCT status FROM claims";
            try (Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
                while (rs.next()) {
                    String status = rs.getString("status");
                    if (status != null) {
                        System.out.println("    - status: " + status);
                    }
                }
            }

            // 检查users表的用户等级
            System.out.println("\n  Users表中的用户等级：");
            sql = "SELECT DISTINCT user_level FROM users";
            try (Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
                while (rs.next()) {
                    System.out.println("    - user_level: " + rs.getString("user_level"));
                }
            }
        }
    }
}

