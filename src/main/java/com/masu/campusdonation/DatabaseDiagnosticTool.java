package com.masu.campusdonation;

import java.sql.*;

/**
 * 检查数据库列的配置和实际数据
 */
public class DatabaseDiagnosticTool {

    private static final String DB_URL = "jdbc:mysql://localhost:3306/campusdonation";
    private static final String DB_USER = "root";
    private static final String DB_PASSWORD = "123456";

    public static void main(String[] args) {
        System.out.println("========== 数据库诊断 ==========\n");

        try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD)) {
            // 1. 检查表的 COLLATION
            checkTableCollation(conn);

            // 2. 检查列的类型和 COLLATION
            checkColumnInfo(conn);

            // 3. 查看实际数据
            checkActualData(conn);

        } catch (SQLException e) {
            System.err.println("✗ 数据库操作失败: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private static void checkTableCollation(Connection conn) throws SQLException {
        System.out.println("【1】表的 COLLATION 信息：");
        String sql = "SELECT TABLE_NAME, TABLE_COLLATION FROM information_schema.TABLES WHERE TABLE_SCHEMA = 'campusdonation'";
        try (Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                System.out.println("  - " + rs.getString("TABLE_NAME") + ": " + rs.getString("TABLE_COLLATION"));
            }
        }
    }

    private static void checkColumnInfo(Connection conn) throws SQLException {
        System.out.println("\n【2】items表列的类型和COLLATION：");
        String sql = "SELECT COLUMN_NAME, COLUMN_TYPE, COLLATION_NAME FROM information_schema.COLUMNS " +
                    "WHERE TABLE_SCHEMA = 'campusdonation' AND TABLE_NAME = 'items' " +
                    "AND COLUMN_NAME IN ('category', 'condition_level', 'pickup_method', 'status')";
        try (Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                System.out.println("  - " + rs.getString("COLUMN_NAME") + ": " + rs.getString("COLUMN_TYPE") +
                                 " (COLLATION: " + rs.getString("COLLATION_NAME") + ")");
            }
        }
    }

    private static void checkActualData(Connection conn) throws SQLException {
        System.out.println("\n【3】items表实际数据（原始字节）：");
        String sql = "SELECT id, HEX(category) as category_hex, category, HEX(condition_level) as condition_hex, condition_level FROM items LIMIT 3";
        try (Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                System.out.println("  ID: " + rs.getInt("id"));
                System.out.println("    - category: " + rs.getString("category") + " [HEX: " + rs.getString("category_hex") + "]");
                System.out.println("    - condition_level: " + rs.getString("condition_level") + " [HEX: " + rs.getString("condition_hex") + "]");
            }
        }
    }
}

