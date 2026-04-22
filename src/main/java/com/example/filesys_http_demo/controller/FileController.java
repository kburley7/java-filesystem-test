package com.example.filesys_http_demo.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import jakarta.annotation.PostConstruct;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.regex.Pattern;

@RestController
@RequestMapping("/files/{code:\\d{7}}")
public class FileController {

    private static final String SUBDIR = "unnanet-to-excel";
    private static final Pattern FILENAME = Pattern.compile("^\\d{7} - ProjectProperties\\.xlsx$");

    @Value("${app.upload-dir}")
    private String uploadDir;

    private Path uploadRoot;

    @PostConstruct
    void init() throws IOException {
        Path raw = Path.of(uploadDir);
        if (!raw.isAbsolute()) {
            throw new IllegalStateException(
                    "app.upload-dir must be an absolute path, got: " + uploadDir);
        }
        uploadRoot = raw.normalize();
        Files.createDirectories(uploadRoot);
        System.out.println("[FileController] upload root: " + uploadRoot);
    }

    @PostMapping("/upload")
    public ResponseEntity<?> upload(@PathVariable String code,
                                    @RequestParam("file") MultipartFile file) throws IOException {
        String original = file.getOriginalFilename();
        if (original == null || !FILENAME.matcher(original).matches()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Filename must match '<7-digit-code> - ProjectProperties.xlsx'"));
        }
        if (!original.startsWith(code + " ")) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "Filename code does not match URL code"));
        }

        Path dir = codeDir(code);
        Files.createDirectories(dir);
        Path target = dir.resolve(original);

        if (Files.exists(target)) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("error", "File already exists", "path", target.toString()));
        }

        try (var in = file.getInputStream()) {
            Files.copy(in, target);
        }

        return ResponseEntity.ok(Map.of(
                "filename", target.getFileName().toString(),
                "path", target.toString()
        ));
    }

    @GetMapping("/exists")
    public ResponseEntity<?> exists(@PathVariable String code) {
        Path target = codeDir(code).resolve(code + " - ProjectProperties.xlsx");
        boolean exists = Files.isRegularFile(target);
        return ResponseEntity.ok(Map.of(
                "code", code,
                "exists", exists,
                "path", target.toString()
        ));
    }

    private Path codeDir(String code) {
        return uploadRoot.resolve(code).resolve(SUBDIR).normalize();
    }
}
