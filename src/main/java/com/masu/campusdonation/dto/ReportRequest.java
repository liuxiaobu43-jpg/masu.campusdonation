package com.masu.campusdonation.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.util.List;

@Data
public class ReportRequest {
    @NotNull
    private String targetType; // USER / ITEM
    @NotNull
    private Long targetId;
    @NotBlank
    private String reasonCode;
    private String reasonText;
    private List<String> evidenceUrls;
}

