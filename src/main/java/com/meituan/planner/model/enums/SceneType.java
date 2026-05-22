package com.meituan.planner.model.enums;

public enum SceneType {
    FAMILY("家庭场景"),
    FRIENDS("朋友场景");

    private final String description;

    SceneType(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}