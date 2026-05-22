package com.meituan.planner.model.dto;

import java.math.BigDecimal;
import java.util.List;

public class PlanResponse {
    private Long planId;
    private String planName;
    private String sceneType;
    private String sceneTypeDesc;
    private String userInput;
    private Integer totalDurationMinutes;
    private String durationDisplay;
    private String startTime;
    private String endTime;
    private BigDecimal totalPrice;
    private String totalPriceDisplay;
    private String status;
    private String shareCode;
    private String shareUrl;
    private List<PlanItemResponse> items;
    private List<String> warnings;
    private String summaryText;
    private long generationTimeMs;

    public Long getPlanId() { return planId; }
    public void setPlanId(Long planId) { this.planId = planId; }
    public String getPlanName() { return planName; }
    public void setPlanName(String planName) { this.planName = planName; }
    public String getSceneType() { return sceneType; }
    public void setSceneType(String sceneType) { this.sceneType = sceneType; }
    public String getSceneTypeDesc() { return sceneTypeDesc; }
    public void setSceneTypeDesc(String sceneTypeDesc) { this.sceneTypeDesc = sceneTypeDesc; }
    public String getUserInput() { return userInput; }
    public void setUserInput(String userInput) { this.userInput = userInput; }
    public Integer getTotalDurationMinutes() { return totalDurationMinutes; }
    public void setTotalDurationMinutes(Integer totalDurationMinutes) { this.totalDurationMinutes = totalDurationMinutes; }
    public String getDurationDisplay() { return durationDisplay; }
    public void setDurationDisplay(String durationDisplay) { this.durationDisplay = durationDisplay; }
    public String getStartTime() { return startTime; }
    public void setStartTime(String startTime) { this.startTime = startTime; }
    public String getEndTime() { return endTime; }
    public void setEndTime(String endTime) { this.endTime = endTime; }
    public BigDecimal getTotalPrice() { return totalPrice; }
    public void setTotalPrice(BigDecimal totalPrice) { this.totalPrice = totalPrice; }
    public String getTotalPriceDisplay() { return totalPriceDisplay; }
    public void setTotalPriceDisplay(String totalPriceDisplay) { this.totalPriceDisplay = totalPriceDisplay; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getShareCode() { return shareCode; }
    public void setShareCode(String shareCode) { this.shareCode = shareCode; }
    public String getShareUrl() { return shareUrl; }
    public void setShareUrl(String shareUrl) { this.shareUrl = shareUrl; }
    public List<PlanItemResponse> getItems() { return items; }
    public void setItems(List<PlanItemResponse> items) { this.items = items; }
    public List<String> getWarnings() { return warnings; }
    public void setWarnings(List<String> warnings) { this.warnings = warnings; }
    public String getSummaryText() { return summaryText; }
    public void setSummaryText(String summaryText) { this.summaryText = summaryText; }
    public long getGenerationTimeMs() { return generationTimeMs; }
    public void setGenerationTimeMs(long generationTimeMs) { this.generationTimeMs = generationTimeMs; }
}