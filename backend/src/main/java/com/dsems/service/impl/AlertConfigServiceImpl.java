package com.dsems.service.impl;

import com.dsems.entity.AlertConfig;
import com.dsems.enums.AlertConfigType;
import com.dsems.entity.AlertMilestone;
import com.dsems.entity.Document;
import com.dsems.repository.AlertConfigRepository;
import com.dsems.service.AlertConfigService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

@Service
public class AlertConfigServiceImpl implements AlertConfigService {

    private final AlertConfigRepository alertConfigRepository;
    private AlertConfigService self;

    public AlertConfigServiceImpl(AlertConfigRepository alertConfigRepository) {
        this.alertConfigRepository = alertConfigRepository;
    }

    @Autowired
    public void setSelf(@Lazy AlertConfigService self) {
        this.self = self;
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

    @Override
    public List<AlertMilestone> getEffectiveMilestones(Document doc) {
        AlertConfig config = getEffectiveConfig(doc);
        if (config != null && config.getMilestones() != null && !config.getMilestones().isEmpty()) {
            return config.getMilestones().stream().filter(AlertMilestone::isEnabled).toList();
        }
        // Fallback to global config milestones if effective config has no milestones
        AlertConfig globalConfig = self.getGlobalConfigCached();
        if (globalConfig != null && globalConfig.getMilestones() != null && !globalConfig.getMilestones().isEmpty()) {
            return globalConfig.getMilestones().stream().filter(AlertMilestone::isEnabled).toList();
        }
        return Collections.emptyList();
    }

    @Override
    @Cacheable(value = "globalAlertConfig")
    public AlertConfig getGlobalConfigCached() {
        return alertConfigRepository.findByConfigType(AlertConfigType.GLOBAL).orElse(null);
    }

    @Override
    @Cacheable(value = "categoryAlertConfig", key = "#categoryId")
    public AlertConfig getCategoryConfigCached(Long categoryId) {
        return alertConfigRepository.findByNodeId(categoryId).orElse(null);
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

        // 2. Folder Node parent config (recursively walks up the parent tree)
        if (doc.getNode() != null && doc.getNode().getParent() != null) {
            com.dsems.entity.Node parent = doc.getNode().getParent();
            while (parent != null) {
                AlertConfig parentConfig = self.getCategoryConfigCached(parent.getId());
                if (parentConfig != null) {
                    return parentConfig;
                }
                parent = parent.getParent();
            }
        }

        // 3. Global config
        return self.getGlobalConfigCached();
    }
}
