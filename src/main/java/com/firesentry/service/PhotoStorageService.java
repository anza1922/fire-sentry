package com.firesentry.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class PhotoStorageService {

    private static final Logger log = LoggerFactory.getLogger(PhotoStorageService.class);
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");
    private final Path photoDir;

    public PhotoStorageService() {
        this(Path.of("uploads", "photos"));
    }

    public PhotoStorageService(Path photoDir) {
        this.photoDir = photoDir;
    }

    public String savePhoto(Path sourceFile, int reportId) throws IOException {
        Files.createDirectories(photoDir);
        String ext = getExtension(sourceFile.getFileName().toString());
        String fileName = "report_" + reportId + "_" + LocalDateTime.now().format(FORMAT) + ext;
        Path target = photoDir.resolve(fileName);
        Files.copy(sourceFile, target, StandardCopyOption.REPLACE_EXISTING);
        log.info("Foto tersimpan: {}", target);
        return photoDir.resolve(fileName).toString();
    }

    public Path resolvePhoto(String photoPath) {
        if (photoPath == null || photoPath.isBlank()) {
            return null;
        }
        return Path.of(photoPath);
    }

    private String getExtension(String name) {
        int dot = name.lastIndexOf('.');
        return dot >= 0 ? name.substring(dot) : ".jpg";
    }
}
