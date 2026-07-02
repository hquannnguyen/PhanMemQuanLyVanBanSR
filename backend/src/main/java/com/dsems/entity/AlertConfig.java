package com.dsems.entity;

import com.dsems.enums.AlertConfigType;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "alert_configs", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"config_type"}),
    @UniqueConstraint(columnNames = {"node_id"}),
    @UniqueConstraint(columnNames = {"document_id"})
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AlertConfig {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "config_type", nullable = false, length = 10)
    private AlertConfigType configType;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "node_id")
    private Node node;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "document_id")
    private Document document;

    @Column(name = "alert_days", nullable = false)
    @Builder.Default
    private int alertDays = 30;

    @Column(name = "email_notify", nullable = false)
    @Builder.Default
    private boolean emailNotify = false;

    @Column(name = "in_app_notify", nullable = false)
    @Builder.Default
    private boolean inAppNotify = true;

    @Column(name = "continuous_notify", nullable = false)
    @Builder.Default
    private boolean continuousNotify = false;

    @Column(name = "notify_interval", nullable = false, length = 50)
    @Builder.Default
    private String notifyInterval = "1d";

    @OneToMany(mappedBy = "alertConfig", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sortOrder ASC")
    @Builder.Default
    private java.util.List<AlertMilestone> milestones = new java.util.ArrayList<>();
}
