package com.dsems.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "alert_milestones", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"alert_config_id", "value", "unit"})
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AlertMilestone {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "alert_config_id", nullable = false)
    private AlertConfig alertConfig;

    @Column(nullable = false)
    private int value;

    @Column(nullable = false, length = 10)
    private String unit; // "DAY" | "HOUR"

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @Column(nullable = false)
    @Builder.Default
    private boolean enabled = true;
}
