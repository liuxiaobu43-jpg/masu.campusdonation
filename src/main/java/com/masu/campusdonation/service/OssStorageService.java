package com.masu.campusdonation.service;

import com.aliyun.oss.OSS;
import com.aliyun.oss.model.ObjectMetadata;
import com.masu.campusdonation.config.OssProperties;
import com.masu.campusdonation.config.UploadProperties;
import com.masu.campusdonation.dto.UploadResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@Service
@ConditionalOnExpression("'${aliyun.oss.access-key-id:}'.length() > 0")
public class OssStorageService implements StorageService {

    @Autowired
    private OSS ossClient;

    @Autowired
    private OssProperties props;

    @Autowired
    private UploadProperties uploadProps;

    private static final DateTimeFormatter DATE_PATH = DateTimeFormatter.ofPattern("yyyy/MM/dd");

    @Override
    public UploadResponse uploadAvatar(MultipartFile file, Long userId) throws IOException {
        return upload(file, props.getAvatarDir(), "avatar-" + userId + "-");
    }

    @Override
    public UploadResponse uploadItemImage(MultipartFile file, Long userId, Long itemId) throws IOException {
        String prefix = props.getItemDir();
        String namePrefix = "item-" + (itemId != null ? itemId + "-" : "new-") + userId + "-";
        return upload(file, prefix, namePrefix);
    }

    @Override
    public UploadResponse uploadCertificate(MultipartFile file, Long userId) throws IOException {
        String prefix = props.getCertificateDir();
        String namePrefix = "certificate-" + (userId != null ? userId + "-" : "anon-");
        return upload(file, prefix, namePrefix);
    }

    private UploadResponse upload(MultipartFile file, String dirPrefix, String namePrefix) throws IOException {
        validateFile(file);
        // 尝试获取图片尺寸，但不强制要求所有图片类型都支持
        int width = 0;
        int height = 0;
        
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
        String objectName = dirPrefix + datePath + "/" + namePrefix + UUID.randomUUID() + ext;

        ObjectMetadata meta = new ObjectMetadata();
        meta.setContentType(file.getContentType());
        meta.setContentLength(file.getSize());

        try (InputStream is = file.getInputStream()) {
            ossClient.putObject(props.getBucket(), objectName, is, meta);
        }

        UploadResponse resp = new UploadResponse();
        resp.setUrl(buildPublicUrl(objectName));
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
        long maxSize = uploadProps.getMaxSizeBytes();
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
    public void validateFiles(java.util.List<MultipartFile> files, int maxCount) {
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

    private String buildPublicUrl(String objectName) {
        if (props.getPublicDomain() != null && !props.getPublicDomain().isEmpty()) {
            return props.getPublicDomain().replaceAll("/$", "") + "/" + objectName;
        }
        return String.format("https://%s.%s/%s", props.getBucket(), props.getEndpoint().replaceFirst("https?://", ""), objectName);
    }

    private String getExtension(String filename) {
        if (filename == null || !filename.contains(".")) {
            return "";
        }
        return filename.substring(filename.lastIndexOf('.'));
    }
}
