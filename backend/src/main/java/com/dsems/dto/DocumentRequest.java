package com.dsems.dto;

import com.dsems.enums.DocumentType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import java.time.LocalDate;

@Data
public class DocumentRequest {

    @NotBlank(message = "Mã văn bản không được để trống")
    @Size(max = 50, message = "Mã văn bản không được vượt quá 50 ký tự")
    private String code;

    @NotBlank(message = "Tiêu đề không được để trống")
    @Size(max = 500, message = "Tiêu đề không được vượt quá 500 ký tự")
    private String title;

    @NotNull(message = "Loại văn bản không được để trống")
    private DocumentType documentType;

    private LocalDate issuedDate;

    private LocalDate effectiveDate;

    @NotNull(message = "Ngày hết hạn không được để trống")
    private LocalDate expirationDate;

    @Size(max = 200, message = "Cơ quan ban hành không được vượt quá 200 ký tự")
    private String issuingOrg;

    private String notes;

    @NotNull(message = "Danh mục không được để trống")
    private Long categoryId;

    private Long responsibleUserId;

    private Integer alertDays;

    private String signUser;
    private String effectiveType;

    private String attachmentFileName;
    private String attachmentStoredName;
    private Long attachmentFileSize;
    private String attachmentMimeType;

    @lombok.Data
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    @lombok.Builder
    public static class AttachmentDto {
        private String fileName;
        private String storedName;
        private Long fileSize;
        private String mimeType;
    }
    private java.util.List<AttachmentDto> attachments;
}
