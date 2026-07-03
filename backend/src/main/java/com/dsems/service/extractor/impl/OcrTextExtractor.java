package com.dsems.service.extractor.impl;

import com.dsems.service.extractor.FileTextExtractor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Component
@Slf4j
public class OcrTextExtractor implements FileTextExtractor {

    public static final ThreadLocal<Boolean> OCR_THREAD_LOCAL = ThreadLocal.withInitial(() -> false);

    @Override
    public boolean supports(String ext, String contentType) {
        if (contentType != null && contentType.toLowerCase().startsWith("image/")) {
            return true;
        }
        if (ext != null) {
            String lowerExt = ext.toLowerCase();
            return "png".equals(lowerExt) || "jpg".equals(lowerExt) || "jpeg".equals(lowerExt);
        }
        return false;
    }

    @Override
    public String extractText(MultipartFile file) {
        Path tempFile = null;
        try {
            tempFile = Files.createTempFile("dsems_ocr_", "_" + file.getOriginalFilename());
            file.transferTo(tempFile.toFile());
            return extractTextFromFilePath(tempFile);
        } catch (Exception e) {
            log.error("OCR: Lỗi khi xử lý file upload", e);
            return "";
        } finally {
            if (tempFile != null) {
                try {
                    Files.deleteIfExists(tempFile);
                } catch (IOException e) {
                    log.warn("OCR: Không thể xóa file tạm: {}", tempFile, e);
                }
            }
        }
    }

    public String extractTextFromFilePath(Path filePath) {
        long startTime = System.currentTimeMillis();
        log.info("OCR: Bắt đầu OCR cho file: {}", filePath.getFileName());

        // Check if tesseract binary is available
        if (!isTesseractAvailable()) {
            log.warn("OCR: Tesseract binary không được cài đặt trên hệ thống. Bỏ qua OCR.");
            return "";
        }

        OCR_THREAD_LOCAL.set(true);

        List<String> command = new ArrayList<>();
        command.add("tesseract");
        command.add(filePath.toAbsolutePath().toString());
        command.add("stdout");
        command.add("-l");
        command.add("vie+eng");
        command.add("--psm");
        command.add("6");

        ProcessBuilder pb = new ProcessBuilder(command);
        Process process = null;
        try {
            process = pb.start();

            // Read stdout and stderr asynchronously
            StreamGobbler outputGobbler = new StreamGobbler(process.getInputStream());
            StreamGobbler errorGobbler = new StreamGobbler(process.getErrorStream());
            outputGobbler.start();
            errorGobbler.start();

            boolean finished = process.waitFor(30, TimeUnit.SECONDS);
            if (!finished) {
                log.error("OCR: Quá thời gian chờ (30 giây). Hủy tiến trình Tesseract.");
                process.destroyForcibly();
                return "";
            }

            int exitCode = process.exitValue();
            outputGobbler.join(5000);
            errorGobbler.join(5000);

            long duration = System.currentTimeMillis() - startTime;
            log.info("OCR: Hoàn thành OCR sau {} ms. Exit code: {}", duration, exitCode);

            if (exitCode == 0) {
                return outputGobbler.getResult();
            } else {
                log.error("OCR: Tesseract trả về lỗi: {}", errorGobbler.getResult());
                return "";
            }
        } catch (Exception e) {
            log.error("OCR: Lỗi khi thực hiện lệnh Tesseract", e);
            if (process != null) {
                process.destroyForcibly();
            }
            return "";
        }
    }

    private boolean isTesseractAvailable() {
        try {
            Process process = new ProcessBuilder("tesseract", "--version").start();
            boolean finished = process.waitFor(2, TimeUnit.SECONDS);
            return finished && process.exitValue() == 0;
        } catch (Exception e) {
            return false;
        }
    }

    private static class StreamGobbler extends Thread {
        private final InputStream is;
        private final StringBuilder sb = new StringBuilder();

        public StreamGobbler(InputStream is) {
            this.is = is;
        }

        @Override
        public void run() {
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line).append("\n");
                }
            } catch (IOException e) {
                log.error("OCR Gobbler: Lỗi đọc luồng", e);
            }
        }

        public String getResult() {
            return sb.toString();
        }
    }
}
