package com.masu.campusdonation.controller;

import com.masu.campusdonation.dto.ApiResponse;
import com.masu.campusdonation.dto.ReportRequest;
import com.masu.campusdonation.dto.ReportResponse;
import com.masu.campusdonation.security.CustomUserDetails;
import com.masu.campusdonation.service.ReportService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/reports")
public class ReportController {

    @Autowired
    private ReportService reportService;

    @PostMapping
    public ApiResponse<ReportResponse> submit(@Validated @RequestBody ReportRequest request, Authentication authentication) {
        CustomUserDetails principal = authentication != null ? (CustomUserDetails) authentication.getPrincipal() : null;
        if (principal == null) {
            throw new IllegalArgumentException("未登录");
        }
        ReportResponse res = reportService.submit(principal.getId(), request);
        return ApiResponse.success("举报已提交，等待审核", res);
    }
}
