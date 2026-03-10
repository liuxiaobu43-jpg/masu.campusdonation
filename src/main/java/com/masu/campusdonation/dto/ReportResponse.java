package com.masu.campusdonation.dto;

import com.masu.campusdonation.entity.Report;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ReportResponse {
    private Long id;
    private Report.TargetType targetType;
    private Long targetId;
    private Long reporterId;
    // 展示用名称
    private String reporterName;
    private String targetName;
    private String reasonCode;
    private String reasonText;
    private List<String> evidenceUrls;
    private Report.Status status;
    private Integer penaltyScore;
    private String auditNote;
    private Long auditedBy;
    private LocalDateTime auditedAt;
    private LocalDateTime createdAt;
}
