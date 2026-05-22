package com.meituan.planner.model.enums;

public enum PlanItemType {
    ACTIVITY("活动"),
    RESTAURANT("餐厅"),
    TRANSPORT("交通"),
    OTHER("其他");

    private final String description;

    PlanItemType(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}