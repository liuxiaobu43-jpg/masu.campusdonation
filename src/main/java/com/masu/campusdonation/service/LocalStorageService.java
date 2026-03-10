package com.masu.campusdonation.service;

import com.masu.campusdonation.config.UploadProperties;
import com.masu.campusdonation.dto.UploadResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.PostConstruct;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@Service
public class LocalStorageService implements StorageService {

    @Autowired
    private UploadProperties props;

    private static final DateTimeFormatter DATE_PATH = DateTimeFormatter.ofPattern("yyyy/MM/dd");

    @PostConstruct
    public void init() throws IOException {
        Path root = Paths.get(props.getLocalDir());
        if (!Files.exists(root)) {
            Files.createDirectories(root);
        }
    }

    @Override
    public UploadResponse uploadAvatar(MultipartFile file, Long userId) throws IOException {
        return upload(file, "avatar", "avatar-" + userId + "-");
    }

    @Override
    public UploadResponse uploadItemImage(MultipartFile file, Long userId, Long itemId) throws IOException {
        String prefix = "item";
        String namePrefix = "item-" + (itemId != null ? itemId + "-" : "new-") + userId + "-";
        return upload(file, prefix, namePrefix);
    }

    @Override
    public UploadResponse uploadCertificate(MultipartFile file, Long userId) throws IOException {
        String prefix = "certificate";
        String namePrefix = "certificate-" + (userId != null ? userId + "-" : "anon-");
        return upload(file, prefix, namePrefix);
    }

    private UploadResponse upload(MultipartFile file, String dirPrefix, String namePrefix) throws IOException {
        validateFile(file);
        int width = 0;
        int height = 0;
        
        // 尝试获取图片尺寸，但不强制要求所有图片类型都支持
        try {
            BufferedImage img = ImageIO.read(file.getInputStream());
            if (img != null) {
                width = img.getWidth();
                height = img.getHeight();
            }
        } catch (IOException e) {
            // 忽略无法获取尺寸的图片，继续上传
        }

        String datePath = LocalDateTime.now().format(DATE_PATH);
        String ext = getExtension(file.getOriginalFilename());
        String filename = namePrefix + UUID.randomUUID() + ext;
        Path dir = Paths.get(props.getLocalDir(), dirPrefix, datePath);
        Files.createDirectories(dir);
        Path target = dir.resolve(filename);
        try (FileOutputStream fos = new FileOutputStream(target.toFile())) {
            fos.write(file.getBytes());
        }

        UploadResponse resp = new UploadResponse();
        resp.setUrl(buildPublicUrl(Paths.get(dirPrefix, datePath, filename).toString().replace('\\','/')));
        resp.setWidth(width);
        resp.setHeight(height);
        resp.setSize(file.getSize());
        resp.setOriginalName(file.getOriginalFilename());
        return resp;
    }

    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("文件不能为空");
        }
        long maxSize = props.getMaxSizeBytes();
        if (file.getSize() > maxSize) {
            throw new IllegalArgumentException("文件大小不能超过" + (maxSize / 1024 / 1024) + "MB");
        }
        
        // 检查文件类型，支持更多图片类型
        String contentType = file.getContentType();
        String originalFilename = file.getOriginalFilename();
        
        // 检查Content-Type是否为图片类型
        if (contentType != null && contentType.startsWith("image/")) {
            return;
        }
        
        // 检查文件扩展名
        if (originalFilename != null) {
            String ext = originalFilename.substring(originalFilename.lastIndexOf('.') + 1).toLowerCase();
            List<String> allowedExtensions = Arrays.asList("png", "jpg", "jpeg", "gif", "bmp", "webp", "svg", "tiff", "tif", "ico");
            if (allowedExtensions.contains(ext)) {
                return;
            }
        }
        
        // 如果都不匹配，抛出异常
        throw new IllegalArgumentException("仅支持图片格式");
    }

    @Override
    public void validateFiles(List<MultipartFile> files, int maxCount) {
        if (CollectionUtils.isEmpty(files)) {
            throw new IllegalArgumentException("文件列表不能为空");
        }
        if (files.size() > maxCount) {
            throw new IllegalArgumentException("单次最多上传" + maxCount + "个文件");
        }
        for (MultipartFile f : files) {
            validateFile(f);
        }
    }

    private String buildPublicUrl(String relativePath) {
        String base = props.getPublicBase();
        if (base == null) {
            base = "";
        }
        // 去掉末尾斜杠，拼接
        base = base.replaceAll("/$", "");
        if (!StringUtils.hasText(relativePath)) {
            return base;
        }
        return base + "/" + relativePath;
    }

    private String getExtension(String filename) {
        if (filename == null || !filename.contains(".")) {
            return "";
        }
        return filename.substring(filename.lastIndexOf('.'));
    }
}

