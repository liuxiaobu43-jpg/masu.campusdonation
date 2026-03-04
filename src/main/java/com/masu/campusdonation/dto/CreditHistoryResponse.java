package com.masu.campusdonation.dto;

import lombok.Data;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 信用分变动记录响应
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class CreditHistoryResponse {

    private Long id;
    private Integer changeAmount;      // 变动数额（正数为加分，负数为扣分）
    private Integer balanceAfter;      // 变动后余额
    private String description;        // 变动描述
    private String changeType;         // 变动类型：DONATION/CLAIM/PENALTY/REWARD
    private LocalDateTime createdAt;   // 变动时间
}

