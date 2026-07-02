package com.dsems.service.impl;

import com.dsems.exception.BusinessException;
import com.dsems.exception.ExceptionMessages;
import com.dsems.service.FileStorageService;
import jakarta.annotation.PostConstruct;
import lombok.Getter;
import lombok.Setter;
import org.apache.tika.Tika;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.UUID;

@Service
@ConfigurationProperties(prefix = "app.file")
@Getter
@Setter
public class FileStorageServiceImpl implements FileStorageService {

    private String storagePath = "./uploads";
    private List<String> allowedTypes;
    private List<String> forbiddenExtensions;

    private Path rootLocation;
    private final Tika tika = new Tika();

    @PostConstruct
    public void init() {
        try {
            this.rootLocation = Paths.get(storagePath).toAbsolutePath().normalize();
            Files.createDirectories(this.rootLocation);
        } catch (IOException e) {
            throw new RuntimeException("Could not initialize storage directory", e);
        }
    }

    @Override
    public void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ExceptionMessages.FILE_EMPTY);
        }

        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null) {
            throw new BusinessException(ExceptionMessages.FILE_INVALID_NAME);
        }

        String ext = "";
        int dotIndex = originalFilename.lastIndexOf('.');
        if (dotIndex > 0) {
            ext = originalFilename.substring(dotIndex + 1).toLowerCase();
        }

        if (forbiddenExtensions != null && forbiddenExtensions.contains(ext)) {
            throw new BusinessException(String.format(ExceptionMessages.FILE_FORBIDDEN_EXT, ext));
        }

        try (InputStream is = file.getInputStream()) {
            String detectedMimeType = tika.detect(is, originalFilename);
            if (allowedTypes != null && !allowedTypes.contains(detectedMimeType)) {
                throw new BusinessException(String.format(ExceptionMessages.FILE_UNSUPPORTED_TYPE, detectedMimeType));
            }
        } catch (IOException e) {
            throw new BusinessException(String.format(ExceptionMessages.FILE_UNREADABLE, e.getMessage()));
        }
    }

    @Override
    public String storeFile(MultipartFile file) {
        validateFile(file);

        String originalFilename = file.getOriginalFilename();
        String ext = "";
        int dotIndex = originalFilename.lastIndexOf('.');
        if (dotIndex > 0) {
            ext = originalFilename.substring(dotIndex);
        }

        String storedName = UUID.randomUUID().toString() + ext;
        try {
            Path destinationFile = this.rootLocation.resolve(Paths.get(storedName))
                    .normalize().toAbsolutePath();

            if (!destinationFile.getParent().equals(this.rootLocation)) {
                throw new BusinessException(ExceptionMessages.FILE_PATH_TRAVERSAL);
            }

            try (InputStream inputStream = file.getInputStream()) {
                Files.copy(inputStream, destinationFile, StandardCopyOption.REPLACE_EXISTING);
            }
            return storedName;
        } catch (IOException e) {
            throw new BusinessException(String.format(ExceptionMessages.FILE_STORE_ERROR, e.getMessage()));
        }
    }

    @Override
    public Resource getFile(String storedName) {
        try {
            Path file = rootLocation.resolve(storedName).normalize();
            Resource resource = new UrlResource(file.toUri());
            if (resource.exists() || resource.isReadable()) {
                return resource;
            } else {
                throw new BusinessException(String.format(ExceptionMessages.FILE_NOT_FOUND, storedName));
            }
        } catch (MalformedURLException e) {
            throw new BusinessException(String.format(ExceptionMessages.FILE_PATH_INVALID, e.getMessage()));
        }
    }

    @Override
    public void deleteFile(String storedName) {
        try {
            Path file = rootLocation.resolve(storedName).normalize();
            Files.deleteIfExists(file);
        } catch (IOException e) {
            throw new BusinessException(String.format(ExceptionMessages.FILE_DELETE_ERROR, e.getMessage()));
        }
    }
}
