package com.masu.campusdonation.service;

import com.masu.campusdonation.dto.UploadResponse;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

public interface StorageService {
    UploadResponse uploadAvatar(MultipartFile file, Long userId) throws IOException;

    UploadResponse uploadItemImage(MultipartFile file, Long userId, Long itemId) throws IOException;

    UploadResponse uploadCertificate(MultipartFile file, Long userId) throws IOException;

    void validateFiles(List<MultipartFile> files, int maxCount);
}
