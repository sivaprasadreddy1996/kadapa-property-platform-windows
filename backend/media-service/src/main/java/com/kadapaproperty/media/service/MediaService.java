package com.kadapaproperty.media.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import jakarta.annotation.PostConstruct;
import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.*;
import java.util.UUID;

@Service
@Slf4j
public class MediaService {

    @Value("${app.storage.local-dir}")
    private String storageDir;

    @Value("${app.storage.base-url}")
    private String baseUrl;

    @Value("${app.watermark.text:KadapaProperty.in}")
    private String watermarkText;

    @PostConstruct
    public void init() throws Exception {
        Files.createDirectories(Path.of(storageDir));
        log.info("Local media storage initialized at: {}", storageDir);
    }

    public String uploadPhoto(MultipartFile file, String propertyId) throws Exception {
        validateImage(file);

        BufferedImage original = ImageIO.read(file.getInputStream());
        BufferedImage processed = resizeAndWatermark(original, 1200, 900);

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(processed, "jpg", baos);
        byte[] bytes = baos.toByteArray();

        String key = "properties/" + propertyId + "/" + UUID.randomUUID() + ".jpg";
        Path filePath = Path.of(storageDir, key);
        Files.createDirectories(filePath.getParent());
        Files.write(filePath, bytes);

        String url = baseUrl + "/" + key;
        log.info("Photo uploaded: {}", url);
        return url;
    }

    public String uploadVideo(MultipartFile file, String propertyId) throws Exception {
        validateVideo(file);

        String ext = getExtension(file.getOriginalFilename());
        String key = "properties/" + propertyId + "/video-" + UUID.randomUUID() + "." + ext;
        Path filePath = Path.of(storageDir, key);
        Files.createDirectories(filePath.getParent());
        Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);

        String url = baseUrl + "/" + key;
        log.info("Video uploaded: {}", url);
        return url;
    }

    public String uploadDocument(MultipartFile file, String propertyId) throws Exception {
        if (file.getContentType() == null || !file.getContentType().equals("application/pdf")) {
            throw new IllegalArgumentException("Only PDF documents allowed");
        }
        if (file.getSize() > 10 * 1024 * 1024) {
            throw new IllegalArgumentException("Document must be under 10MB");
        }

        String key = "properties/" + propertyId + "/docs/" + UUID.randomUUID() + ".pdf";
        Path filePath = Path.of(storageDir, key);
        Files.createDirectories(filePath.getParent());
        Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);

        String url = baseUrl + "/" + key;
        log.info("Document uploaded: {}", url);
        return url;
    }

    public void deleteMedia(String key) {
        try {
            Path filePath = Path.of(storageDir, key);
            Files.deleteIfExists(filePath);
            log.info("Deleted media: {}", key);
        } catch (Exception e) {
            log.error("Failed to delete media: {}", key, e);
        }
    }

    public Path getFilePath(String key) {
        return Path.of(storageDir, key);
    }

    private BufferedImage resizeAndWatermark(BufferedImage original, int maxW, int maxH) {
        double scale = Math.min((double) maxW / original.getWidth(), (double) maxH / original.getHeight());
        if (scale > 1) scale = 1; // don't upscale
        int w = (int) (original.getWidth() * scale);
        int h = (int) (original.getHeight() * scale);

        BufferedImage resized = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = resized.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(original, 0, 0, w, h, null);

        // Add subtle watermark bottom-right
        g.setColor(new Color(255, 255, 255, 80));
        g.setFont(new Font("Arial", Font.BOLD, Math.max(14, w / 40)));
        FontMetrics fm = g.getFontMetrics();
        int textW = fm.stringWidth(watermarkText);
        g.drawString(watermarkText, w - textW - 20, h - 15);
        g.dispose();

        return resized;
    }

    private void validateImage(MultipartFile file) {
        String ct = file.getContentType();
        if (ct == null || (!ct.equals("image/jpeg") && !ct.equals("image/png") && !ct.equals("image/webp"))) {
            throw new IllegalArgumentException("Only JPEG, PNG, WEBP images allowed");
        }
        if (file.getSize() > 20 * 1024 * 1024) {
            throw new IllegalArgumentException("Image must be under 20MB");
        }
    }

    private void validateVideo(MultipartFile file) {
        String ct = file.getContentType();
        if (ct == null || !ct.startsWith("video/")) {
            throw new IllegalArgumentException("Only video files allowed");
        }
        if (file.getSize() > 200 * 1024 * 1024) {
            throw new IllegalArgumentException("Video must be under 200MB");
        }
    }

    private String getExtension(String filename) {
        if (filename == null || !filename.contains(".")) return "mp4";
        return filename.substring(filename.lastIndexOf('.') + 1);
    }
}
