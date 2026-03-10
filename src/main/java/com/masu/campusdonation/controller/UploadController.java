package com.masu.campusdonation.controller;

import com.masu.campusdonation.dto.ApiResponse;
import com.masu.campusdonation.dto.UploadResponse;
import com.masu.campusdonation.security.CustomUserDetails;
import com.masu.campusdonation.service.StorageService;
import com.masu.campusdonation.service.UserService;
import com.masu.campusdonation.service.ItemService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/upload")
public class UploadController {

    @Autowired
    private StorageService storageService;

    @Autowired
    private UserService userService;

    @Autowired
    private ItemService itemService;

    @Value("${upload.max-count:5}")
    private int maxUploadCount;

    @PostMapping("/avatar")
    public ApiResponse<UploadResponse> uploadAvatar(@RequestPart("file") MultipartFile file, Authentication authentication) throws Exception {
        Long userId = getCurrentUserId(authentication);
        UploadResponse resp = storageService.uploadAvatar(file, userId);
        // 绑定头像到用户
        userService.findById(userId).ifPresent(u -> {
            u.setAvatarUrl(resp.getUrl());
            userService.updateUser(u);
        });
        return ApiResponse.success("上传成功", resp);
    }

    @PostMapping("/item-image")
    public ApiResponse<UploadResponse> uploadItemImage(@RequestPart("file") MultipartFile file,
                                                       @RequestParam(value = "itemId", required = false) Long itemId,
                                                       Authentication authentication) throws Exception {
        Long userId = getCurrentUserId(authentication);
        UploadResponse resp = storageService.uploadItemImage(file, userId, itemId);
        // 如果携带 itemId，则尝试追加到物品图片列表
        if (itemId != null) {
            itemService.findById(itemId).ifPresent(item -> {
                if (item.getImages() == null) {
                    item.setImages(new java.util.ArrayList<>());
                }
                item.getImages().add(resp.getUrl());
                itemService.updateItem(itemId, item, item.getUser());
            });
        }
        return ApiResponse.success("上传成功", resp);
    }

    @PostMapping("/item-images")
    public ApiResponse<java.util.List<UploadResponse>> uploadItemImages(@RequestPart("files") java.util.List<MultipartFile> files,
                                                                        @RequestParam(value = "itemId", required = false) Long itemId,
                                                                        Authentication authentication) throws Exception {
        Long userId = getCurrentUserId(authentication);
        storageService.validateFiles(files, maxUploadCount);
        if (files == null || files.isEmpty()) {
            throw new IllegalArgumentException("文件列表不能为空");
        }
        java.util.List<UploadResponse> results = new java.util.ArrayList<>();
        for (MultipartFile file : files) {
            UploadResponse resp = storageService.uploadItemImage(file, userId, itemId);
            results.add(resp);
            if (itemId != null) {
                itemService.findById(itemId).ifPresent(item -> {
                    if (item.getImages() == null) {
                        item.setImages(new java.util.ArrayList<>());
                    }
                    item.getImages().add(resp.getUrl());
                    itemService.updateItem(itemId, item, item.getUser());
                });
            }
        }
        return ApiResponse.success("批量上传成功", results);
    }

    @PostMapping("/certificate")
    public ApiResponse<UploadResponse> uploadCertificate(@RequestPart("file") MultipartFile file,
                                                         Authentication authentication) throws Exception {
        Long userId = authentication != null ? getCurrentUserId(authentication) : null;
        UploadResponse resp = storageService.uploadCertificate(file, userId);
        return ApiResponse.success("上传成功", resp);
    }

    private Long getCurrentUserId(Authentication authentication) {
        if (authentication == null || authentication.getPrincipal() == null) {
            throw new IllegalStateException("未登录，无法获取用户信息");
        }
        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
        return userDetails.getId();
    }
}
