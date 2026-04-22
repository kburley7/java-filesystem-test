package com.example.filesys_http_demo.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import jakarta.annotation.PostConstruct;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;

@RestController
@RequestMapping("/files")
public class FileController {

    @Value("${app.upload-dir}")
    private String uploadDir;

    private Path uploadRoot;

    @PostConstruct
    void init() throws IOException {
        uploadRoot = Path.of(uploadDir).toAbsolutePath().normalize();
        Files.createDirectories(uploadRoot);
    }

    @PostMapping("/upload")
    public ResponseEntity<?> upload(@RequestParam("file") MultipartFile file,
                                    @RequestParam(value = "overwrite", defaultValue = "false") boolean overwrite) throws IOException {
        String original = file.getOriginalFilename();
        if (original == null || !original.toLowerCase().endsWith(".xlsx")) {
            return ResponseEntity.badRequest().body(Map.of("error", "Only .xlsx files are accepted"));
        }

        Path target = resolveSafe(original);
        if (target == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "Invalid filename"));
        }

        boolean exists = Files.exists(target);
        if (exists && !overwrite) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("error", "File already exists", "path", target.toString()));
        }

        try (var in = file.getInputStream()) {
            Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
        }

        return ResponseEntity.ok(Map.of(
                "filename", target.getFileName().toString(),
                "path", target.toString(),
                "overwritten", exists
        ));
    }

    @GetMapping("/exists")
    public ResponseEntity<?> exists(@RequestParam("filename") String filename) {
        Path target = resolveSafe(filename);
        if (target == null) {
            return ResponseEntity.badRequest().body(Map.of("error", "Invalid filename"));
        }
        boolean exists = Files.exists(target) && Files.isRegularFile(target);
        return ResponseEntity.ok(Map.of(
                "filename", filename,
                "exists", exists,
                "path", target.toString()
        ));
    }

    private Path resolveSafe(String filename) {
        Path resolved = uploadRoot.resolve(filename).normalize();
        if (!resolved.startsWith(uploadRoot)) {
            return null;
        }
        return resolved;
    }
}
