package com.masu.campusdonation;

import java.sql.*;

public class VerifyEnumFix {
    public static void main(String[] args) {
        System.out.println("========== ENUM修复验证 ==========\n");

        try (Connection conn = DriverManager.getConnection(
            "jdbc:mysql://localhost:3306/campusdonation", "root", "123456")) {

            System.out.println("✅ 数据库连接成功\n");

            // 1. 验证ENUM定义
            System.out.println("【1】验证ENUM定义");
            String sql = "SELECT COLUMN_NAME, COLUMN_TYPE FROM information_schema.COLUMNS " +
                        "WHERE TABLE_SCHEMA='campusdonation' AND TABLE_NAME='items' " +
                        "AND COLUMN_NAME IN ('category','condition_level','pickup_method','status')";
            try (Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
                while (rs.next()) {
                    String colName = rs.getString("COLUMN_NAME");
                    String colType = rs.getString("COLUMN_TYPE");
                    // 检查是否包含大写值
                    boolean isFixed = colType.contains("'TEXTBOOK'") ||
                                     colType.contains("'NEW'") ||
                                     colType.contains("'SELF_PICKUP'") ||
                                     colType.contains("'AVAILABLE'");
                    System.out.println("  " + colName + ": " + (isFixed ? "✅ 已修复" : "⚠️ 未修复"));
                    System.out.println("      类型: " + colType.substring(0, Math.min(60, colType.length())) + "...\n");
                }
            }

            // 2. 验证数据格式
            System.out.println("【2】验证数据格式（样本）");
            sql = "SELECT id, category, condition_level, pickup_method, status FROM items LIMIT 3";
            try (Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
                int count = 0;
                while (rs.next()) {
                    System.out.println("  样本 " + (++count) + ":");
                    System.out.println("    category: " + rs.getString("category"));
                    System.out.println("    condition_level: " + rs.getString("condition_level"));
                    System.out.println("    pickup_method: " + rs.getString("pickup_method"));
                    System.out.println("    status: " + rs.getString("status"));
                }
            }

            // 3. 统计数据
            System.out.println("\n【3】数据统计");
            sql = "SELECT COUNT(*) as total FROM items";
            try (Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(sql)) {
                if (rs.next()) {
                    System.out.println("  物品总数: " + rs.getInt("total"));
                }
            }

            System.out.println("\n========== 验证完成 ==========");
            System.out.println("✅ 如果上面显示的都是大写值（TEXTBOOK, GOOD等），说明ENUM修复成功!");

        } catch (SQLException e) {
            System.err.println("❌ 错误: " + e.getMessage());
            e.printStackTrace();
        }
    }
}

