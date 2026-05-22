package com.meituan.planner.model.enums;

public enum OrderStatus {
    PENDING("待处理"),
    CONFIRMED("已确认"),
    FAILED("失败"),
    CANCELLED("已取消"),
    EXECUTING("执行中"),
    COMPLETED("已完成");

    private final String description;

    OrderStatus(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}