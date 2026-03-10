package com.masu.campusdonation.service;

import com.masu.campusdonation.dto.StatisticsResponse;
import com.masu.campusdonation.entity.Claim;
import com.masu.campusdonation.entity.Item;
import com.masu.campusdonation.entity.User;
import com.masu.campusdonation.repository.ClaimRepository;
import com.masu.campusdonation.repository.ItemRepository;
import com.masu.campusdonation.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 数据统计服务
 */
@Service
public class StatisticsService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ItemRepository itemRepository;

    @Autowired
    private ClaimRepository claimRepository;

    /**
     * 获取完整的统计数据
     */
    public StatisticsResponse getStatistics() {
        StatisticsResponse response = new StatisticsResponse();

        // 1. 用户统计
        response.setTotalUserCount(userRepository.count());
        response.setOnlineUserCount(getOnlineUserCount());
        response.setTodayActiveUserCount(getTodayActiveUserCount());
        LocalDateTime todayStart = LocalDateTime.now().withHour(0).withMinute(0).withSecond(0).withNano(0);
        response.setNewUsersToday(userRepository.countByCreatedAtAfter(todayStart));

        // 2. 物品统计
        response.setTotalItemCount(itemRepository.count());
        response.setNewItemsToday(itemRepository.countByCreatedAtAfter(todayStart));
        response.setAvailableItemCount(itemRepository.countByStatus(Item.Status.AVAILABLE));
        response.setDonatedItemCount(itemRepository.countByStatus(Item.Status.DONATED));

        // 3. 物品分类统计（饼图数据）
        response.setItemCategoryStats(getItemCategoryStatistics());

        // 4. 物品状态统计
        response.setItemStatusStats(getItemStatusStatistics());

        // 5. 认领申请统计
        response.setClaimStats(getClaimStatistics());

        // 6. 信用分分布统计
        response.setCreditScoreDistribution(getCreditScoreDistribution());

        return response;
    }

    /**
     * 获取在线用户数（最近15分钟有活动）
     */
    private Long getOnlineUserCount() {
        LocalDateTime fifteenMinutesAgo = LocalDateTime.now().minusMinutes(15);
        return userRepository.countByLastLoginAtAfter(fifteenMinutesAgo);
    }

    /**
     * 获取今日活跃用户数
     */
    private Long getTodayActiveUserCount() {
        LocalDateTime todayStart = LocalDateTime.now().withHour(0).withMinute(0).withSecond(0);
        return userRepository.countByLastLoginAtAfter(todayStart);
    }

    /**
     * 获取物品分类统计（饼图数据）
     */
    private List<StatisticsResponse.CategoryStatistics> getItemCategoryStatistics() {
        List<Object[]> results = itemRepository.countByCategory();
        long totalCount = itemRepository.count();

        return results.stream().map(result -> {
            Item.Category category = (Item.Category) result[0];
            Long count = (Long) result[1];
            Double percentage = totalCount > 0 ? (count * 100.0 / totalCount) : 0.0;

            return new StatisticsResponse.CategoryStatistics(
                    category.name(),
                    getCategoryLabel(category),
                    count,
                    Math.round(percentage * 100.0) / 100.0
            );
        }).collect(Collectors.toList());
    }

    /**
     * 获取物品状态统计
     */
    private List<StatisticsResponse.StatusStatistics> getItemStatusStatistics() {
        List<Object[]> results = itemRepository.countByStatus();
        long totalCount = itemRepository.count();

        return results.stream().map(result -> {
            Item.Status status = (Item.Status) result[0];
            Long count = (Long) result[1];
            Double percentage = totalCount > 0 ? (count * 100.0 / totalCount) : 0.0;

            return new StatisticsResponse.StatusStatistics(
                    status.name(),
                    getStatusLabel(status),
                    count,
                    Math.round(percentage * 100.0) / 100.0
            );
        }).collect(Collectors.toList());
    }

    /**
     * 获取认领申请统计
     */
    private StatisticsResponse.ClaimStatistics getClaimStatistics() {
        long total = claimRepository.count();
        long pending = claimRepository.countByStatus(Claim.Status.PENDING);
        long approved = claimRepository.countByStatus(Claim.Status.APPROVED);
        long rejected = claimRepository.countByStatus(Claim.Status.REJECTED);
        long completed = claimRepository.countByStatus(Claim.Status.COMPLETED);

        return new StatisticsResponse.ClaimStatistics(
                total, pending, approved, rejected, completed
        );
    }

    /**
     * 获取信用分分布统计
     */
    private List<StatisticsResponse.CreditScoreDistribution> getCreditScoreDistribution() {
        List<User> allUsers = userRepository.findAll();
        long totalUsers = allUsers.size();

        // 定义信用分区间
        Map<String, Long> distribution = new LinkedHashMap<>();
        distribution.put("0-30", 0L);
        distribution.put("31-50", 0L);
        distribution.put("51-70", 0L);
        distribution.put("71-90", 0L);
        distribution.put("91-100", 0L);

        // 统计每个区间的人数
        for (User user : allUsers) {
            int score = user.getCreditScore();
            if (score <= 30) {
                distribution.put("0-30", distribution.get("0-30") + 1);
            } else if (score <= 50) {
                distribution.put("31-50", distribution.get("31-50") + 1);
            } else if (score <= 70) {
                distribution.put("51-70", distribution.get("51-70") + 1);
            } else if (score <= 90) {
                distribution.put("71-90", distribution.get("71-90") + 1);
            } else {
                distribution.put("91-100", distribution.get("91-100") + 1);
            }
        }

        return distribution.entrySet().stream().map(entry -> {
            Double percentage = totalUsers > 0 ? (entry.getValue() * 100.0 / totalUsers) : 0.0;
            return new StatisticsResponse.CreditScoreDistribution(
                    entry.getKey(),
                    entry.getValue(),
                    Math.round(percentage * 100.0) / 100.0
            );
        }).collect(Collectors.toList());
    }

    /**
     * 获取分类中文标签
     */
    private String getCategoryLabel(Item.Category category) {
        switch (category) {
            case TEXTBOOK: return "教材书籍";
            case CLOTHING: return "衣物";
            case ELECTRONICS: return "电子设备";
            case DAILY: return "生活用品";
            case STATIONERY: return "学习用品";
            default: return "其他";
        }
    }

    /**
     * 获取状态中文标签
     */
    private String getStatusLabel(Item.Status status) {
        switch (status) {
            case AVAILABLE: return "可认领";
            case RESERVED: return "已预约";
            case DONATED: return "已捐赠";
            case REMOVED: return "已下架";
            default: return status.name();
        }
    }
}

