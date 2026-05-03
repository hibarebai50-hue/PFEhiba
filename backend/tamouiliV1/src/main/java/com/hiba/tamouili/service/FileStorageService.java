package com.hiba.tamouili.service;

import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

public interface FileStorageService {
    String store(MultipartFile file, String subDir);
    Resource load(String filePath);
    void validateFile(MultipartFile file);
}
