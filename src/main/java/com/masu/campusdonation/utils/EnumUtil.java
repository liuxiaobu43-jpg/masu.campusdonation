package com.masu.campusdonation.utils;

/**
 * 枚举转换工具类
 * 用于处理前端传入的小写下划线格式到Java枚举大写下划线格式的转换
 */
public class EnumUtil {

    /**
     * 将字符串转换为枚举
     * 支持小写、大写、驼峰等多种格式
     * 例如: "textbook" -> TEXTBOOK, "self_pickup" -> SELF_PICKUP
     *
     * @param enumClass 枚举类
     * @param value 字符串值
     * @param <E> 枚举类型
     * @return 枚举值
     */
    public static <E extends Enum<E>> E parse(Class<E> enumClass, String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }

        // 尝试直接匹配（不区分大小写）
        for (E enumConstant : enumClass.getEnumConstants()) {
            if (enumConstant.name().equalsIgnoreCase(value)) {
                return enumConstant;
            }
        }

        // 转换为大写下划线格式后匹配
        String normalized = value.toUpperCase();
        try {
            return Enum.valueOf(enumClass, normalized);
        } catch (IllegalArgumentException e) {
            // 如果失败，尝试处理驼峰转下划线
            String snakeCase = camelToSnake(value).toUpperCase();
            try {
                return Enum.valueOf(enumClass, snakeCase);
            } catch (IllegalArgumentException ex) {
                throw new IllegalArgumentException(
                    String.format("无法将 '%s' 转换为枚举 %s，有效值为: %s",
                        value,
                        enumClass.getSimpleName(),
                        String.join(", ", getEnumNames(enumClass)))
                );
            }
        }
    }

    /**
     * 将枚举转换为小写下划线格式字符串
     * 例如: SELF_PICKUP -> self_pickup, TEXTBOOK -> textbook
     *
     * @param enumValue 枚举值
     * @return 小写下划线格式字符串
     */
    public static String toSnakeCase(Enum<?> enumValue) {
        if (enumValue == null) {
            return null;
        }
        return enumValue.name().toLowerCase();
    }

    /**
     * 驼峰命名转下划线
     */
    private static String camelToSnake(String camelCase) {
        return camelCase.replaceAll("([a-z])([A-Z])", "$1_$2");
    }

    /**
     * 获取枚举所有可能的名称
     */
    private static <E extends Enum<E>> String[] getEnumNames(Class<E> enumClass) {
        E[] constants = enumClass.getEnumConstants();
        String[] names = new String[constants.length];
        for (int i = 0; i < constants.length; i++) {
            names[i] = constants[i].name().toLowerCase();
        }
        return names;
    }
}

