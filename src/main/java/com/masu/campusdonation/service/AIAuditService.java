package com.masu.campusdonation.service;

import com.masu.campusdonation.dto.AuditResult;
import com.masu.campusdonation.entity.Item;

public interface AIAuditService {
    /**
     * 审核物品内容
     */
    AuditResult auditItem(Item item);


    /**
     * 审核图片内容
     */
    AuditResult auditImage(String imageUrl);

    /**
     * 审核评论内容
     */
    AuditResult auditComment(String comment);
}
