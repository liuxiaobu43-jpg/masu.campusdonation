package com.masu.campusdonation.controller.admin;

import com.masu.campusdonation.dto.ApiResponse;
import com.masu.campusdonation.dto.ReportResponse;
import com.masu.campusdonation.entity.Report;
import com.masu.campusdonation.security.CustomUserDetails;
import com.masu.campusdonation.service.ReportService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/reports")
public class AdminReportController {

    @Autowired
    private ReportService reportService;

    @GetMapping
    public ApiResponse<Page<ReportResponse>> list(@RequestParam(defaultValue = "0") int page,
                                                  @RequestParam(defaultValue = "20") int size,
                                                  @RequestParam(required = false) Report.Status status) {
        Page<ReportResponse> res = reportService.list(status, PageRequest.of(page, size));
        return ApiResponse.success("查询成功", res);
    }

    @PostMapping("/{id}/approve")
    public ApiResponse<ReportResponse> approve(@PathVariable Long id,
                                               @RequestParam(required = false) String auditNote,
                                               Authentication authentication) {
        CustomUserDetails principal = authentication != null ? (CustomUserDetails) authentication.getPrincipal() : null;
        Long adminId = principal != null ? principal.getId() : null;
        ReportResponse res = reportService.approve(id, adminId, auditNote);
        return ApiResponse.success("审核通过", res);
    }

    @PostMapping("/{id}/reject")
    public ApiResponse<ReportResponse> reject(@PathVariable Long id,
                                              @RequestParam(required = false) String auditNote,
                                              Authentication authentication) {
        CustomUserDetails principal = authentication != null ? (CustomUserDetails) authentication.getPrincipal() : null;
        Long adminId = principal != null ? principal.getId() : null;
        ReportResponse res = reportService.reject(id, adminId, auditNote);
        return ApiResponse.success("已拒绝", res);
    }
}
