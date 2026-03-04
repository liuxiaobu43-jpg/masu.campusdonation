package com.masu.campusdonation.dto;

import com.masu.campusdonation.entity.AuditRecord;
import com.masu.campusdonation.entity.Item;
import lombok.Data;

import java.util.List;

/**
 * 管理员查看的物品详情（包含审核记录）
 */
@Data
public class AdminItemDetailDTO {
    private Item item;
    private List<AuditRecord> auditRecords;
    private UserBasicInfo publisher;
    private ItemStats stats;

    @Data
    public static class UserBasicInfo {
        private Long id;
        private String username;
        private String email;
        private String studentId;
        private Integer creditScore;
        private String userLevel;
    }

    @Data
    public static class ItemStats {
        private Integer viewCount;
        private Integer likeCount;
        private Integer shareCount;
        private Integer claimCount; // 认领申请数量
        private Integer commentCount; // 评论数量
    }
}

