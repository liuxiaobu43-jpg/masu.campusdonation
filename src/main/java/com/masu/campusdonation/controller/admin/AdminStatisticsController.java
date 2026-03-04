package com.masu.campusdonation.controller.admin;

import com.masu.campusdonation.dto.ApiResponse;
import com.masu.campusdonation.dto.StatisticsResponse;
import com.masu.campusdonation.service.StatisticsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理员数据统计接口
 */
@RestController
@RequestMapping("/api/admin/statistics")
public class AdminStatisticsController {

    @Autowired
    private StatisticsService statisticsService;

    /**
     * 获取完整的数据统计报表
     * 包括：在线用户数、物品分类饼图、物品状态统计、认领统计、信用分分布等
     */
    @GetMapping
    public ApiResponse<StatisticsResponse> getStatistics() {
        StatisticsResponse statistics = statisticsService.getStatistics();
        return ApiResponse.success("统计数据获取成功", statistics);
    }

    /**
     * 获取物品分类饼图数据
     */
    @GetMapping("/item-category")
    public ApiResponse<?> getItemCategoryStatistics() {
        StatisticsResponse statistics = statisticsService.getStatistics();
        return ApiResponse.success("物品分类统计获取成功", statistics.getItemCategoryStats());
    }

    /**
     * 获取在线用户统计
     */
    @GetMapping("/online-users")
    public ApiResponse<?> getOnlineUserStatistics() {
        StatisticsResponse statistics = statisticsService.getStatistics();
        return ApiResponse.success("在线用户统计获取成功", new OnlineUserStats(
                statistics.getOnlineUserCount(),
                statistics.getTotalUserCount(),
                statistics.getTodayActiveUserCount()
        ));
    }

    /**
     * 在线用户统计数据
     */
    private static class OnlineUserStats {
        public Long onlineUserCount;
        public Long totalUserCount;
        public Long todayActiveUserCount;

        public OnlineUserStats(Long onlineUserCount, Long totalUserCount, Long todayActiveUserCount) {
            this.onlineUserCount = onlineUserCount;
            this.totalUserCount = totalUserCount;
            this.todayActiveUserCount = todayActiveUserCount;
        }
    }
}

