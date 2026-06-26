package com.dsems.service;

import com.dsems.entity.Document;

public interface AlertConfigService {
    int getEffectiveAlertDays(Document doc);
    boolean isEmailNotifyEnabled(Document doc);
    boolean isInAppNotifyEnabled(Document doc);
    boolean isContinuousNotifyEnabled(Document doc);
    String getEffectiveNotifyInterval(Document doc);
}
