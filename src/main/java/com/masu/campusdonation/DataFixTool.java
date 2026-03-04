package com.masu.campusdonation;

import com.masu.campusdonation.entity.Item;
import com.masu.campusdonation.repository.ItemRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/**
 * 数据库数据修复工具
 * 用于修复枚举值大小写不一致的问题
 */
@Configuration
@Profile("fix-data")
public class DataFixTool implements CommandLineRunner {

    @Autowired
    private ItemRepository itemRepository;

    @Override
    public void run(String... args) throws Exception {
        System.out.println("\n===== 开始修复数据库枚举值 =====\n");

        long itemCount = itemRepository.count();
        System.out.println("当前物品总数: " + itemCount);

        // 获取所有物品并修复
        long fixed = 0;
        for (Item item : itemRepository.findAll()) {
            boolean needSave = false;

            // 修复category
            if (item.getCategory() != null) {
                String categoryName = item.getCategory().name();
                try {
                    Item.Category.valueOf(categoryName);
                } catch (Exception e) {
                    System.out.println("修复物品 " + item.getId() + " 的category: " + item.getCategory() + " -> 需要修复");
                    needSave = true;
                }
            }

            // 修复condition_level
            if (item.getConditionLevel() != null) {
                String conditionName = item.getConditionLevel().name();
                try {
                    Item.ConditionLevel.valueOf(conditionName);
                } catch (Exception e) {
                    System.out.println("修复物品 " + item.getId() + " 的condition_level: " + item.getConditionLevel() + " -> 需要修复");
                    needSave = true;
                }
            }

            if (needSave) {
                itemRepository.save(item);
                fixed++;
            }
        }

        System.out.println("\n已修复 " + fixed + " 条记录");
        System.out.println("===== 数据修复完成 =====\n");
    }
}

