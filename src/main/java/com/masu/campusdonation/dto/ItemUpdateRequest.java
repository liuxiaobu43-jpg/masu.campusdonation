package com.masu.campusdonation.dto;

import lombok.Data;

import javax.validation.constraints.Size;

@Data
public class ItemUpdateRequest {
    private String title;
    private String category;
    private String conditionLevel;
    @Size(min = 10, max = 350, message = "物品描述长度必须在10-350个字符之间")
    private String description;
    private String[] images;
    private String pickupMethod;
    private String pickupLocation;
    private Integer minCreditScore;
}
