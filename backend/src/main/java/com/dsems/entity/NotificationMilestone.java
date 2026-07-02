package com.dsems.entity;

public enum NotificationMilestone {
    M_30D("30D"),
    M_15D("15D"),
    M_7D("7D"),
    M_1D("1D"),
    M_24H("24H"),
    M_18H("18H"),
    M_12H("12H"),
    M_6H("6H"),
    M_1H("1H"),
    EXPIRED("EXPIRED"),
    SYSTEM("SYSTEM");

    private final String value;

    NotificationMilestone(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static NotificationMilestone fromValue(String value) {
        for (NotificationMilestone milestone : values()) {
            if (milestone.value.equalsIgnoreCase(value)) {
                return milestone;
            }
        }
        return null;
    }
}
