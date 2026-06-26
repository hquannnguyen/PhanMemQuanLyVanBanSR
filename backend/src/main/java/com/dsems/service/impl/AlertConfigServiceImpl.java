package com.dsems.service.impl;

import com.dsems.entity.AlertConfig;
import com.dsems.entity.AlertConfigType;
import com.dsems.entity.Document;
import com.dsems.repository.AlertConfigRepository;
import com.dsems.service.AlertConfigService;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class AlertConfigServiceImpl implements AlertConfigService {

    private final AlertConfigRepository alertConfigRepository;

    public AlertConfigServiceImpl(AlertConfigRepository alertConfigRepository) {
        this.alertConfigRepository = alertConfigRepository;
    }

    @Override
    public int getEffectiveAlertDays(Document doc) {
        AlertConfig config = getEffectiveConfig(doc);
        return config != null ? config.getAlertDays() : 30;
    }

    @Override
    public boolean isEmailNotifyEnabled(Document doc) {
        AlertConfig config = getEffectiveConfig(doc);
        return config != null && config.isEmailNotify();
    }

    @Override
    public boolean isInAppNotifyEnabled(Document doc) {
        AlertConfig config = getEffectiveConfig(doc);
        return config == null || config.isInAppNotify();
    }

    @Override
    public boolean isContinuousNotifyEnabled(Document doc) {
        AlertConfig config = getEffectiveConfig(doc);
        return config != null && config.isContinuousNotify();
    }

    @Override
    public String getEffectiveNotifyInterval(Document doc) {
        AlertConfig config = getEffectiveConfig(doc);
        return config != null ? config.getNotifyInterval() : "1d";
    }

    private AlertConfig getEffectiveConfig(Document doc) {
        if (doc == null) {
            return null;
        }

        // 1. Document config
        if (doc.getId() != null) {
            Optional<AlertConfig> docConfig = alertConfigRepository.findByDocumentId(doc.getId());
            if (docConfig.isPresent()) {
                return docConfig.get();
            }
        }

        // 2. Category config
        if (doc.getCategory() != null && doc.getCategory().getId() != null) {
            Optional<AlertConfig> catConfig = alertConfigRepository.findByCategoryId(doc.getCategory().getId());
            if (catConfig.isPresent()) {
                return catConfig.get();
            }
        }

        // 3. Global config
        Optional<AlertConfig> globalConfig = alertConfigRepository.findByConfigType(AlertConfigType.GLOBAL);
        if (globalConfig.isPresent()) {
            return globalConfig.get();
        }

        return null;
    }
}
