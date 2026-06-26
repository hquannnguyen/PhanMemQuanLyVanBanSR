package com.dsems.service.impl;

import com.dsems.exception.BusinessException;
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
            throw new BusinessException("File tải lên không được để trống");
        }

        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null) {
            throw new BusinessException("Tên file không hợp lệ");
        }

        String ext = "";
        int dotIndex = originalFilename.lastIndexOf('.');
        if (dotIndex > 0) {
            ext = originalFilename.substring(dotIndex + 1).toLowerCase();
        }

        if (forbiddenExtensions != null && forbiddenExtensions.contains(ext)) {
            throw new BusinessException("Định dạng file ." + ext + " bị cấm tải lên hệ thống");
        }

        try (InputStream is = file.getInputStream()) {
            String detectedMimeType = tika.detect(is, originalFilename);
            if (allowedTypes != null && !allowedTypes.contains(detectedMimeType)) {
                throw new BusinessException("Loại file không được hỗ trợ: " + detectedMimeType);
            }
        } catch (IOException e) {
            throw new BusinessException("Không thể đọc định dạng file thực tế: " + e.getMessage());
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
                throw new BusinessException("Cannot store file outside current directory");
            }

            try (InputStream inputStream = file.getInputStream()) {
                Files.copy(inputStream, destinationFile, StandardCopyOption.REPLACE_EXISTING);
            }
            return storedName;
        } catch (IOException e) {
            throw new BusinessException("Lỗi lưu file lên hệ thống: " + e.getMessage());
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
                throw new BusinessException("Không thể tìm thấy file hoặc file không thể đọc: " + storedName);
            }
        } catch (MalformedURLException e) {
            throw new BusinessException("Đường dẫn file không hợp lệ: " + e.getMessage());
        }
    }

    @Override
    public void deleteFile(String storedName) {
        try {
            Path file = rootLocation.resolve(storedName).normalize();
            Files.deleteIfExists(file);
        } catch (IOException e) {
            throw new BusinessException("Không thể xoá file vật lý: " + e.getMessage());
        }
    }
}
