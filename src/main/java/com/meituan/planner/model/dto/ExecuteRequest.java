package com.meituan.planner.model.dto;

public class ExecuteRequest {
    private Long planId;
    private Boolean confirmActivity = true;
    private Boolean confirmRestaurant = true;
    private Boolean confirmAll = true;

    public Long getPlanId() { return planId; }
    public void setPlanId(Long planId) { this.planId = planId; }
    public Boolean getConfirmActivity() { return confirmActivity; }
    public void setConfirmActivity(Boolean confirmActivity) { this.confirmActivity = confirmActivity; }
    public Boolean getConfirmRestaurant() { return confirmRestaurant; }
    public void setConfirmRestaurant(Boolean confirmRestaurant) { this.confirmRestaurant = confirmRestaurant; }
    public Boolean getConfirmAll() { return confirmAll; }
    public void setConfirmAll(Boolean confirmAll) { this.confirmAll = confirmAll; }
}