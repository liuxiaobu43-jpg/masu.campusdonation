package com.masu.campusdonation.dto;

import lombok.Data;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Size;

@Data
public class ItemCreateRequest {

    @NotBlank(message = "物品标题不能为空")
    @Size(min = 1, max = 100, message = "物品标题长度必须在1-100个字符之间")
    private String title;

    @NotNull(message = "物品分类不能为空")
    private String category;

    @NotNull(message = "物品新旧程度不能为空")
    private String conditionLevel;

    @NotBlank(message = "物品描述不能为空")
    @Size(min = 10, max = 350, message = "物品描述长度必须在10-350个字符之间")
    private String description;

    @Size(min = 1, max = 9, message = "图片数量必须在1-9张之间")
    private String[] images;

    @NotNull(message = "领取方式不能为空")
    private String pickupMethod;

    private String pickupLocation;

    private Integer minCreditScore = 0;
}