package com.meituan.planner.model.dto;

public class ShareRequest {
    private Long planId;
    private String sharedTo;
    private String sharedByName;

    public Long getPlanId() { return planId; }
    public void setPlanId(Long planId) { this.planId = planId; }
    public String getSharedTo() { return sharedTo; }
    public void setSharedTo(String sharedTo) { this.sharedTo = sharedTo; }
    public String getSharedByName() { return sharedByName; }
    public void setSharedByName(String sharedByName) { this.sharedByName = sharedByName; }
}