package com.masu.campusdonation.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AuditResult {
    private boolean pass;
    private String reason;
    private int confidence;
    private String auditType = "AI";
    private LocalDateTime auditTime = LocalDateTime.now();
    private String optimizationSuggestion;
}
