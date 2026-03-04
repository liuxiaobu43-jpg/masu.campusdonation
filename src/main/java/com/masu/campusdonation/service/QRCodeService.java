package com.masu.campusdonation.service;

import java.awt.image.BufferedImage;

public interface QRCodeService {

    BufferedImage generateQRCode(String content, int width, int height);

    byte[] generateQRCodeBytes(String content, int width, int height);

    String generateItemShareUrl(Long itemId);

    String generateQRCodeBase64(String content, int width, int height);
}
