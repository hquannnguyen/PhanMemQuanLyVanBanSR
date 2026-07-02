package com.dsems;

import com.dsems.dto.*;
import com.dsems.entity.*;
import com.dsems.exception.BusinessException;
import com.dsems.repository.CategoryRepository;
import com.dsems.repository.DocumentRepository;
import com.dsems.repository.UserRepository;
import com.dsems.service.CategoryService;
import com.dsems.service.DocumentService;
import com.dsems.service.EvaluationService;
import com.dsems.service.SchedulerService;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@SpringBootTest
@Transactional
public class BusinessLogicTest {

    @Autowired
    private CategoryService categoryService;

    @Autowired
    private DocumentService documentService;

    @Autowired
    private EvaluationService evaluationService;

    @Autowired
    private SchedulerService schedulerService;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private DocumentRepository documentRepository;

    @Autowired
    private UserRepository userRepository;

    private void authenticateAs(String username) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(username, "password", List.of())
        );
    }

    @Test
    public void testCategoryCRUDAndUniqueConstraint() {
        authenticateAs("admin");

        // 1. Tạo category cha
        CategoryRequest catReq1 = new CategoryRequest();
        catReq1.setName("Danh mục test 1");
        catReq1.setDescription("Mô tả 1");
        CategoryResponse catRes1 = categoryService.create(catReq1);
        Assertions.assertNotNull(catRes1.getId());
        Assertions.assertEquals("Danh mục test 1", catRes1.getName());

        // 2. Tạo category con
        CategoryRequest catReq2 = new CategoryRequest();
        catReq2.setName("Danh mục test con");
        catReq2.setParentId(catRes1.getId());
        CategoryResponse catRes2 = categoryService.create(catReq2);
        Assertions.assertEquals(catRes1.getId(), catRes2.getParentId());

        // 3. Test BR-03 (không cho xoá cha nếu có con active)
        Assertions.assertThrows(BusinessException.class, () -> {
            categoryService.softDelete(catRes1.getId());
        });

        // 4. Test trùng tên trong cùng cha
        CategoryRequest catReqDuplicate = new CategoryRequest();
        catReqDuplicate.setName("Danh mục test con");
        catReqDuplicate.setParentId(catRes1.getId());
        Assertions.assertThrows(BusinessException.class, () -> {
            categoryService.create(catReqDuplicate);
        });
    }

    @Test
    public void testDocumentCRUDAndBR01AndBR02() {
        authenticateAs("admin");

        // Chuẩn bị Category
        CategoryRequest catReq = new CategoryRequest();
        catReq.setName("Category For Doc");
        CategoryResponse catRes = categoryService.create(catReq);

        // 1. Tạo văn bản hợp lệ
        DocumentRequest docReq = new DocumentRequest();
        docReq.setCode("DOC-001");
        docReq.setTitle("Văn bản thử nghiệm");
        docReq.setDocumentType(DocumentType.VANBAN);
        docReq.setIssuedDate(LocalDate.now().minusDays(5));
        docReq.setEffectiveDate(LocalDate.now().minusDays(2));
        docReq.setExpirationDate(LocalDate.now().plusDays(45));
        docReq.setCategoryId(catRes.getId());

        DocumentResponse docRes = documentService.create(docReq);
        Assertions.assertNotNull(docRes.getId());
        Assertions.assertEquals(DocumentStatus.ACTIVE, docRes.getStatus());

        // 2. Test BR-01: Trùng mã văn bản (case-insensitive)
        DocumentRequest docReqDuplicate = new DocumentRequest();
        docReqDuplicate.setCode("doc-001"); // lowercase
        docReqDuplicate.setTitle("Văn bản trùng mã");
        docReqDuplicate.setDocumentType(DocumentType.VANBAN);
        docReqDuplicate.setExpirationDate(LocalDate.now().plusDays(10));
        docReqDuplicate.setCategoryId(catRes.getId());

        Assertions.assertThrows(BusinessException.class, () -> {
            documentService.create(docReqDuplicate);
        });

        // 3. Test BR-02: Ngày hết hạn <= ngày hiệu lực
        DocumentRequest docReqInvalidDates = new DocumentRequest();
        docReqInvalidDates.setCode("DOC-002");
        docReqInvalidDates.setTitle("Văn bản lỗi ngày");
        docReqInvalidDates.setDocumentType(DocumentType.VANBAN);
        docReqInvalidDates.setEffectiveDate(LocalDate.now().plusDays(5));
        docReqInvalidDates.setExpirationDate(LocalDate.now().plusDays(2)); // Hết hạn trước hiệu lực
        docReqInvalidDates.setCategoryId(catRes.getId());

        Assertions.assertThrows(BusinessException.class, () -> {
            documentService.create(docReqInvalidDates);
        });
    }

    @Test
    public void testEvaluationPermissionBR05() {
        // Chuẩn bị Category & Document
        authenticateAs("admin");
        CategoryRequest catReq = new CategoryRequest();
        catReq.setName("Category For Eval");
        CategoryResponse catRes = categoryService.create(catReq);

        User assignedUser = userRepository.findByUsername("staff").orElseThrow();

        DocumentRequest docReq = new DocumentRequest();
        docReq.setCode("DOC-EVAL-01");
        docReq.setTitle("Văn bản đánh giá");
        docReq.setDocumentType(DocumentType.VANBAN);
        docReq.setExpirationDate(LocalDate.now().plusDays(30));
        docReq.setCategoryId(catRes.getId());
        docReq.setResponsibleUserId(assignedUser.getId()); // Giao cho user phụ trách

        DocumentResponse docRes = documentService.create(docReq);

        // 1. User (người phụ trách) tạo biên bản đánh giá -> THÀNH CÔNG
        authenticateAs("staff");
        EvaluationRequest evalReq = new EvaluationRequest();
        evalReq.setDocumentId(docRes.getId());
        evalReq.setEvaluationDate(LocalDate.now());
        evalReq.setConclusion(EvaluationConclusion.PASS);
        evalReq.setContent("Đánh giá đạt chuẩn");

        EvaluationResponse evalRes = evaluationService.create(evalReq);
        Assertions.assertNotNull(evalRes.getId());

        // 2. Một user khác không phụ trách tạo biên bản -> THẤT BẠI (AccessDeniedException)
        User testUser = User.builder()
                .username("unauthorized_user")
                .passwordHash("hash")
                .email("test@dsems.local")
                .fullName("Unauthorized User")
                .enabled(true)
                .build();
        userRepository.save(testUser);

        authenticateAs("unauthorized_user");
        EvaluationRequest unauthorizedEvalReq = new EvaluationRequest();
        unauthorizedEvalReq.setDocumentId(docRes.getId());
        unauthorizedEvalReq.setEvaluationDate(LocalDate.now());
        unauthorizedEvalReq.setConclusion(EvaluationConclusion.PASS);

        Assertions.assertThrows(AccessDeniedException.class, () -> {
            evaluationService.create(unauthorizedEvalReq);
        });
    }

    @Test
    public void testSchedulerMilestonesAndStatus() {
        authenticateAs("admin");
        CategoryRequest catReq = new CategoryRequest();
        catReq.setName("Category For Scheduler");
        CategoryResponse catRes = categoryService.create(catReq);

        // 1. Tạo văn bản sắp hết hạn trong 15 ngày
        DocumentRequest docReq = new DocumentRequest();
        docReq.setCode("SCH-001");
        docReq.setTitle("Văn bản sắp hết hạn");
        docReq.setDocumentType(DocumentType.VANBAN);
        docReq.setEffectiveDate(LocalDate.now().minusDays(10));
        docReq.setExpirationDate(LocalDate.now().plusDays(15)); // 15 ngày nữa hết hạn (milestone)
        docReq.setCategoryId(catRes.getId());

        DocumentResponse docRes = documentService.create(docReq);
        
        // Trạng thái vật lý lúc tạo: ACTIVE
        Assertions.assertEquals(DocumentStatus.ACTIVE, docRes.getStatus());
        // Metadata cảnh báo động
        Assertions.assertEquals(15, docRes.getDaysLeft());
        Assertions.assertTrue(docRes.getIsExpiring());

        // 2. Chạy Scheduler kiểm tra cảnh báo
        schedulerService.checkExpiringDocuments();
        // Sẽ tạo thông báo trong hệ thống
    }
}

