package com.dsems.dto;

import com.dsems.entity.AlertConfigType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AlertConfigDTO {
    private Long id;
    private AlertConfigType configType;
    private Long categoryId;
    private Long documentId;
    private int alertDays;
    private boolean emailNotify;
    private boolean inAppNotify;
    private boolean isInherited;
    private boolean continuousNotify;
    private String notifyInterval;
}
