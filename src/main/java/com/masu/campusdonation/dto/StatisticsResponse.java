package com.masu.campusdonation.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class StatisticsResponse {

    private Long onlineUserCount;
    private Long totalUserCount;
    private Long todayActiveUserCount;
    private Long totalItemCount;
    private Long newUsersToday;
    private Long newItemsToday;
    private Long availableItemCount;
    private Long donatedItemCount;
    private List<CategoryStatistics> itemCategoryStats;
    private List<StatusStatistics> itemStatusStats;
    private ClaimStatistics claimStats;
    private List<CreditScoreDistribution> creditScoreDistribution;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CategoryStatistics {
        private String category;
        private String categoryLabel;
        private Long count;
        private Double percentage;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class StatusStatistics {
        private String status;
        private String statusLabel;
        private Long count;
        private Double percentage;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ClaimStatistics {
        private Long totalClaims;
        private Long pendingClaims;
        private Long approvedClaims;
        private Long rejectedClaims;
        private Long completedClaims;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CreditScoreDistribution {
        private String range;
        private Long count;
        private Double percentage;
    }
}
