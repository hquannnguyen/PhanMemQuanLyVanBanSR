package com.dsems;

import com.dsems.dto.*;
import com.dsems.entity.*;
import com.dsems.enums.*;
import com.dsems.exception.BusinessException;
import com.dsems.repository.DocumentRepository;
import com.dsems.repository.UserRepository;
import com.dsems.repository.NotificationRepository;
import com.dsems.repository.AlertConfigRepository;
import com.dsems.service.CategoryService;
import com.dsems.service.DocumentService;
import com.dsems.service.EvaluationService;
import com.dsems.service.SchedulerService;
import com.dsems.service.NotificationService;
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
    private DocumentRepository documentRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private AlertConfigRepository alertConfigRepository;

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

    @Test
    public void testDocumentExpirationNotificationSystem() {
        authenticateAs("admin");
        CategoryRequest catReq = new CategoryRequest();
        catReq.setName("Category For Expiration System");
        CategoryResponse catRes = categoryService.create(catReq);

        User staff = userRepository.findByUsername("staff").orElseThrow();

        // 1. Tạo văn bản sắp hết hạn trong 15 ngày (chọn 14 ngày để hoursLeft rơi vào khoảng (336, 360])
        DocumentRequest docReq1 = new DocumentRequest();
        docReq1.setCode("EXP-MIL-001");
        docReq1.setTitle("Văn bản test mốc cảnh báo");
        docReq1.setDocumentType(DocumentType.VANBAN);
        docReq1.setEffectiveDate(LocalDate.now().minusDays(10));
        docReq1.setExpirationDate(LocalDate.now().plusDays(14)); 
        docReq1.setCategoryId(catRes.getId());
        docReq1.setResponsibleUserId(staff.getId());
        docReq1.setAlertDays(30);

        DocumentResponse docRes1 = documentService.create(docReq1);
        Assertions.assertEquals(DocumentStatus.ACTIVE, docRes1.getStatus());

        // Bật thông báo qua email cho cấu hình cảnh báo của văn bản này
        AlertConfig config1 = alertConfigRepository.findByDocumentId(docRes1.getId()).orElseThrow();
        config1.setEmailNotify(true);
        config1.setInAppNotify(true);
        alertConfigRepository.save(config1);

        // Chạy Scheduler kiểm tra cảnh báo
        schedulerService.checkExpiringDocuments();

        // Kiểm tra xem đã tạo thông báo trong hệ thống chưa
        List<Notification> staffNotifications = notificationService.getNotificationsForUser(staff.getId());
        Assertions.assertFalse(staffNotifications.isEmpty(), "Danh sách thông báo của staff không được rỗng");
        
        Notification expiringNotif = staffNotifications.stream()
                .filter(n -> n.getDocument().getId().equals(docRes1.getId()))
                .findFirst()
                .orElse(null);
        
        Assertions.assertNotNull(expiringNotif, "Phải có thông báo cho văn bản EXP-MIL-001");
        Assertions.assertEquals(NotificationType.EXPIRING, expiringNotif.getType());
        Assertions.assertEquals(NotificationMilestone.M_15D, expiringNotif.getMilestone());
        Assertions.assertTrue(
            expiringNotif.getStatus() == NotificationStatus.SENT || 
            expiringNotif.getStatus() == NotificationStatus.FAILED ||
            expiringNotif.getStatus() == NotificationStatus.PENDING,
            "Trạng thái gửi thông báo không hợp lệ: " + expiringNotif.getStatus()
        );

        // 2. Test quá hạn văn bản (EXPIRED)
        // Tạo văn bản hết hạn
        DocumentRequest docReq2 = new DocumentRequest();
        docReq2.setCode("EXP-DUE-001");
        docReq2.setTitle("Văn bản test quá hạn");
        docReq2.setDocumentType(DocumentType.VANBAN);
        docReq2.setEffectiveDate(LocalDate.now().minusDays(10));
        docReq2.setExpirationDate(LocalDate.now().plusDays(2)); // Còn hạn 2 ngày
        docReq2.setCategoryId(catRes.getId());
        docReq2.setResponsibleUserId(staff.getId());
        docReq2.setAlertDays(30);

        DocumentResponse docRes2 = documentService.create(docReq2);
        Assertions.assertEquals(DocumentStatus.ACTIVE, docRes2.getStatus());

        // Trực tiếp thay đổi ngày hết hạn về quá khứ và đặt trạng thái hoạt động để mô phỏng hết hạn qua đêm
        Document doc2 = documentRepository.findById(docRes2.getId()).orElseThrow();
        doc2.setExpirationDate(LocalDate.now().minusDays(1));
        doc2.setStatus(DocumentStatus.ACTIVE);
        documentRepository.saveAndFlush(doc2);

        // Bật email notify cho doc2
        AlertConfig config2 = alertConfigRepository.findByDocumentId(docRes2.getId()).orElseThrow();
        config2.setEmailNotify(true);
        config2.setInAppNotify(true);
        alertConfigRepository.save(config2);

        // Chạy Scheduler cập nhật trạng thái toàn bộ văn bản
        schedulerService.updateAllDocumentStatuses();

        // Kiểm tra xem trạng thái văn bản đã chuyển sang EXPIRED chưa
        Document doc2Updated = documentRepository.findById(docRes2.getId()).orElseThrow();
        Assertions.assertEquals(DocumentStatus.EXPIRED, doc2Updated.getStatus());

        // Kiểm tra xem đã tạo thông báo đã hết hạn chưa
        List<Notification> staffNotificationsAfter = notificationService.getNotificationsForUser(staff.getId());
        Notification expiredNotif = staffNotificationsAfter.stream()
                .filter(n -> n.getDocument().getId().equals(docRes2.getId()))
                .findFirst()
                .orElse(null);

        Assertions.assertNotNull(expiredNotif, "Phải có thông báo cho văn bản hết hạn EXP-DUE-001");
        Assertions.assertEquals(NotificationType.EXPIRED, expiredNotif.getType());
        Assertions.assertEquals(NotificationMilestone.EXPIRED, expiredNotif.getMilestone());
    }
}

