package com.dsems.service.extractor.impl;

import com.dsems.service.extractor.FileTextExtractor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

@Component
@Slf4j
@RequiredArgsConstructor
public class PdfTextExtractor implements FileTextExtractor {

    private final OcrTextExtractor ocrTextExtractor;

    @Override
    public boolean supports(String ext, String contentType) {
        return "pdf".equals(ext) || (contentType != null && contentType.toLowerCase().contains("pdf"));
    }

    @Override
    public String extractText(MultipartFile file) {
        String extractedText = "";
        try (InputStream is = file.getInputStream();
             PDDocument doc = PDDocument.load(is)) {
            
            try {
                PDFTextStripper stripper = new PDFTextStripper();
                extractedText = stripper.getText(doc);
            } catch (Exception te) {
                log.error("PDF Extractor: Lỗi trích xuất văn bản từ PDF", te);
            }

            // Fallback to OCR if extracted text is empty or very short
            if (extractedText == null || extractedText.trim().length() < 50) {
                log.info("PDF Extractor: Text layer quá ngắn ({}) hoặc rỗng. Bắt đầu render PDF sang ảnh để chạy OCR.",
                        extractedText == null ? 0 : extractedText.trim().length());
                
                extractedText = performOcrOnPdf(doc);
            }

        } catch (Exception e) {
            log.error("PDF Extractor: Lỗi trích xuất metadata/text từ PDF", e);
        }
        return extractedText;
    }

    private String performOcrOnPdf(PDDocument doc) {
        int maxPages = Math.min(doc.getNumberOfPages(), 5);
        log.info("PDF Extractor: Tiến hành render {} trang đầu của PDF sang PNG cho OCR.", maxPages);
        PDFRenderer renderer = new PDFRenderer(doc);
        StringBuilder sb = new StringBuilder();
        List<Path> tempImages = new ArrayList<>();

        try {
            for (int i = 0; i < maxPages; i++) {
                Path tempPagePath = null;
                try {
                    BufferedImage image = renderer.renderImageWithDPI(i, 150, ImageType.RGB);
                    tempPagePath = Files.createTempFile("dsems_pdf_page_" + i + "_", ".png");
                    tempImages.add(tempPagePath);
                    
                    File outputfile = tempPagePath.toFile();
                    ImageIO.write(image, "png", outputfile);
                    
                    String pageText = ocrTextExtractor.extractTextFromFilePath(tempPagePath);
                    if (pageText != null && !pageText.trim().isEmpty()) {
                        sb.append(pageText).append("\n");
                    }
                } catch (Exception pe) {
                    log.error("PDF Extractor: Lỗi render/OCR trang {}", i, pe);
                }
            }
        } finally {
            // Clean up temporary image files
            for (Path path : tempImages) {
                try {
                    Files.deleteIfExists(path);
                } catch (Exception e) {
                    log.warn("PDF Extractor: Không thể xóa file tạm trang PDF: {}", path, e);
                }
            }
        }
        return sb.toString();
    }
}
