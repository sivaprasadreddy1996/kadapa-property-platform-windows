package com.kadapaproperty.media.controller;

import com.kadapaproperty.media.service.MediaService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/media")
@RequiredArgsConstructor
public class MediaController {

    private final MediaService mediaService;

    @PostMapping("/photos/{propertyId}")
    public ResponseEntity<?> uploadPhotos(
            @PathVariable String propertyId,
            @RequestParam("files") List<MultipartFile> files) {
        List<String> urls = new ArrayList<>();
        List<String> errors = new ArrayList<>();

        for (MultipartFile file : files) {
            try {
                urls.add(mediaService.uploadPhoto(file, propertyId));
            } catch (Exception e) {
                errors.add(file.getOriginalFilename() + ": " + e.getMessage());
            }
        }
        return ResponseEntity.ok(Map.of("uploaded", urls, "errors", errors));
    }

    @PostMapping("/video/{propertyId}")
    public ResponseEntity<?> uploadVideo(
            @PathVariable String propertyId,
            @RequestParam("file") MultipartFile file) throws Exception {
        String url = mediaService.uploadVideo(file, propertyId);
        return ResponseEntity.ok(Map.of("url", url));
    }

    @PostMapping("/document/{propertyId}")
    public ResponseEntity<?> uploadDocument(
            @PathVariable String propertyId,
            @RequestParam("file") MultipartFile file) throws Exception {
        String url = mediaService.uploadDocument(file, propertyId);
        return ResponseEntity.ok(Map.of("url", url));
    }

    @DeleteMapping
    public ResponseEntity<?> deleteMedia(@RequestParam String key) {
        mediaService.deleteMedia(key);
        return ResponseEntity.ok(Map.of("message", "Deleted"));
    }
}
