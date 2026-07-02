package com.dsems.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NextMilestoneDto {
    private int value;
    private String unit; // "DAY" | "HOUR"
}
