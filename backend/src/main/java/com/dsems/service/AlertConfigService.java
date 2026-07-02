package com.dsems.service;

import com.dsems.entity.Document;
import com.dsems.entity.AlertMilestone;
import java.util.List;

public interface AlertConfigService {
    int getEffectiveAlertDays(Document doc);
    boolean isEmailNotifyEnabled(Document doc);
    boolean isInAppNotifyEnabled(Document doc);
    boolean isContinuousNotifyEnabled(Document doc);
    String getEffectiveNotifyInterval(Document doc);
    List<AlertMilestone> getEffectiveMilestones(Document doc);
    com.dsems.entity.AlertConfig getGlobalConfigCached();
    com.dsems.entity.AlertConfig getCategoryConfigCached(Long categoryId);
}


