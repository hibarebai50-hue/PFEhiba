package com.hiba.tamouili.service.impl;

import com.hiba.tamouili.exception.InvalidFileException;
import com.hiba.tamouili.exception.ResourceNotFoundException;
import com.hiba.tamouili.service.FileStorageService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Set;
import java.util.UUID;

@Service
public class FileStorageServiceImpl implements FileStorageService {

    private static final long MAX_SIZE = 5L * 1024 * 1024; // 5 Mo
    private static final Set<String> ALLOWED_TYPES = Set.of("application/pdf", "image/jpeg", "image/png");

    @Value("${upload.dir:uploads}")
    private String uploadDir;

    @Override
    public void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidFileException("Le fichier est vide.");
        }
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_TYPES.contains(contentType)) {
            throw new InvalidFileException("Type de fichier non accepté. Formats autorisés : PDF, JPEG, PNG");
        }
        if (file.getSize() > MAX_SIZE) {
            throw new InvalidFileException("Fichier trop volumineux. Taille maximale : 5 Mo");
        }
    }

    @Override
    public String store(MultipartFile file, String subDir) {
        validateFile(file);
        try {
            String filename = UUID.randomUUID() + "_" + file.getOriginalFilename();
            Path dir = Paths.get(uploadDir, "recus", subDir);
            Files.createDirectories(dir);
            Path target = dir.resolve(filename);
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
            return "recus/" + subDir + "/" + filename;
        } catch (IOException e) {
            throw new RuntimeException("Erreur lors du stockage du fichier", e);
        }
    }

    @Override
    public Resource load(String filePath) {
        try {
            Path path = Paths.get(uploadDir).resolve(filePath).normalize();
            Resource resource = new UrlResource(path.toUri());
            if (!resource.exists()) {
                throw new ResourceNotFoundException("Reçu non trouvé");
            }
            return resource;
        } catch (MalformedURLException e) {
            throw new ResourceNotFoundException("Reçu non trouvé");
        }
    }
}
