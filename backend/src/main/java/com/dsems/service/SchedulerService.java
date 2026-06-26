package com.dsems.service;

import com.dsems.entity.Document;

public interface SchedulerService {
    void updateAllDocumentStatuses();
    void checkExpiringDocuments();
    void processNotificationMilestone(Document doc);
}
