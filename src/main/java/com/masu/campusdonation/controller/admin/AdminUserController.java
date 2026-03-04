package com.masu.campusdonation.controller.admin;

import com.masu.campusdonation.dto.ApiResponse;
import com.masu.campusdonation.entity.User;
import com.masu.campusdonation.service.AdminUserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/users")
public class AdminUserController {

    @Autowired
    private AdminUserService adminUserService;

    @GetMapping
    public ApiResponse<Page<User>> list(@RequestParam(value = "page", defaultValue = "0") int page,
                                        @RequestParam(value = "size", defaultValue = "20") int size,
                                        @RequestParam(value = "keyword", required = false) String keyword,
                                        @RequestParam(value = "role", required = false) User.Role role) {
        Page<User> result = adminUserService.searchUsers(keyword, role, PageRequest.of(page, size));
        return ApiResponse.success("查询成功", result);
    }

    @GetMapping("/pending")
    public ApiResponse<Page<User>> pending(@RequestParam(value = "page", defaultValue = "0") int page,
                                           @RequestParam(value = "size", defaultValue = "20") int size,
                                           @RequestParam(value = "keyword", required = false) String keyword) {
        Page<User> result = adminUserService.findPendingUsers(keyword, PageRequest.of(page, size));
        return ApiResponse.success("查询成功", result);
    }

    @PostMapping("/{id}/freeze")
    public ApiResponse<?> freeze(@PathVariable Long id) {
        adminUserService.freezeUser(id);
        return ApiResponse.success("已冻结", null);
    }

    @PostMapping("/{id}/unfreeze")
    public ApiResponse<?> unfreeze(@PathVariable Long id) {
        adminUserService.unfreezeUser(id);
        return ApiResponse.success("已解冻", null);
    }

    @PostMapping("/{id}/verify")
    public ApiResponse<?> verify(@PathVariable Long id) {
        adminUserService.verifyUser(id);
        return ApiResponse.success("已标记认证", null);
    }

    @PostMapping("/{id}/credit")
    public ApiResponse<?> adjustCredit(@PathVariable Long id,
                                       @RequestParam Integer delta,
                                       @RequestParam(required = false, defaultValue = "管理员调整") String reason) {
        adminUserService.adjustCredit(id, delta, reason);
        return ApiResponse.success("信用分已调整", null);
    }

    @PostMapping("/{id}/approve")
    public ApiResponse<?> approve(@PathVariable Long id,
                                  @RequestParam(value = "adminId", required = false) Long adminId) {
        adminUserService.approveRegistration(id, adminId);
        return ApiResponse.success("审核通过", null);
    }

    @PostMapping("/{id}/reject")
    public ApiResponse<?> reject(@PathVariable Long id,
                                 @RequestParam(value = "reason", required = false) String reason,
                                 @RequestParam(value = "adminId", required = false) Long adminId) {
        adminUserService.rejectRegistration(id, adminId, reason);
        return ApiResponse.success("已拒绝", null);
    }
}
