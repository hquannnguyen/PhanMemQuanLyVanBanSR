package com.dsems.service.impl;

import com.dsems.dto.DocumentFilter;
import com.dsems.entity.Document;
import com.dsems.entity.Node;
import com.dsems.enums.NodeType;
import com.dsems.exception.BusinessException;
import com.dsems.exception.ExceptionMessages;
import com.dsems.repository.DocumentRepository;
import com.dsems.repository.NodeRepository;
import com.dsems.service.ExportService;
import jakarta.persistence.criteria.Predicate;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@Service
public class ExportServiceImpl implements ExportService {

    private final DocumentRepository documentRepository;
    private final NodeRepository nodeRepository;

    public ExportServiceImpl(DocumentRepository documentRepository, NodeRepository nodeRepository) {
        this.documentRepository = documentRepository;
        this.nodeRepository = nodeRepository;
    }

    @Override
    public byte[] exportToExcel(DocumentFilter filter) {
        Specification<Document> spec = buildSpecification(filter);
        List<Document> docs = documentRepository.findAll(spec);

        try (Workbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {

            Sheet sheet = workbook.createSheet("Danh sách văn bản");

            // Header Style
            CellStyle headerStyle = workbook.createCellStyle();
            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerStyle.setFont(headerFont);
            headerStyle.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            // Columns headers
            String[] headers = {
                    "STT", "Mã văn bản", "Tiêu đề", "Loại văn bản",
                    "Ngày ban hành", "Ngày hiệu lực", "Ngày hết hạn",
                    "Trạng thái", "Đơn vị ban hành", "Người phụ trách", "Danh mục"
            };

            Row headerRow = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
            }

            int rowIdx = 1;
            for (Document doc : docs) {
                Row row = sheet.createRow(rowIdx);

                row.createCell(0).setCellValue(rowIdx);
                row.createCell(1).setCellValue(doc.getCode());
                row.createCell(2).setCellValue(doc.getTitle());
                row.createCell(3).setCellValue(doc.getDocumentType().name());
                row.createCell(4).setCellValue(doc.getIssuedDate() != null ? doc.getIssuedDate().toString() : "");
                row.createCell(5).setCellValue(doc.getEffectiveDate() != null ? doc.getEffectiveDate().toString() : "");
                row.createCell(6).setCellValue(doc.getExpirationDate() != null ? doc.getExpirationDate().toString() : "");
                row.createCell(7).setCellValue(doc.getStatus().name());
                row.createCell(8).setCellValue(doc.getIssuingOrg() != null ? doc.getIssuingOrg() : "");
                row.createCell(9).setCellValue(doc.getResponsibleUser() != null ? doc.getResponsibleUser().getFullName() : "Không có");
                row.createCell(10).setCellValue(doc.getNode() != null && doc.getNode().getParent() != null ? doc.getNode().getParent().getName() : "");

                rowIdx++;
            }

            // Auto-size columns
            for (int i = 0; i < headers.length; i++) {
                sheet.autoSizeColumn(i);
            }

            workbook.write(out);
            return out.toByteArray();

        } catch (IOException e) {
            throw new BusinessException(String.format(ExceptionMessages.EXCEL_EXPORT_ERROR, e.getMessage()));
        }
    }

    private Specification<Document> buildSpecification(DocumentFilter filter) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            predicates.add(cb.equal(root.get("isDeleted"), false));

            if (filter.getSearch() != null && !filter.getSearch().trim().isEmpty()) {
                String searchPattern = "%" + filter.getSearch().trim().toLowerCase() + "%";
                Predicate titlePredicate = cb.like(cb.lower(root.get("title")), searchPattern);
                Predicate codePredicate = cb.like(cb.lower(root.get("code")), searchPattern);
                predicates.add(cb.or(titlePredicate, codePredicate));
            }

            if (filter.getCategoryId() != null) {
                List<Long> folderIds = new ArrayList<>();
                folderIds.add(filter.getCategoryId());
                List<Node> allFolders = nodeRepository.findByType(NodeType.FOLDER);
                collectDescendantFolderIds(filter.getCategoryId(), allFolders, folderIds);
                predicates.add(root.get("node").get("parent").get("id").in(folderIds));
            }

            if (filter.getStatus() != null) {
                predicates.add(cb.equal(root.get("status"), filter.getStatus()));
            }

            if (filter.getDocumentType() != null) {
                predicates.add(cb.equal(root.get("documentType"), filter.getDocumentType()));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private void collectDescendantFolderIds(Long parentId, List<Node> allFolders, List<Long> result) {
        for (Node folder : allFolders) {
            if (folder.getParent() != null && folder.getParent().getId().equals(parentId)) {
                result.add(folder.getId());
                collectDescendantFolderIds(folder.getId(), allFolders, result);
            }
        }
    }
}
