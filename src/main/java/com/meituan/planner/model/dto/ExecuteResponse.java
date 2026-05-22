package com.meituan.planner.model.dto;

import java.util.List;

public class ExecuteResponse {
    private Long planId;
    private Boolean success;
    private Integer totalOrders;
    private Integer successOrders;
    private Integer failedOrders;
    private List<OrderResult> orderResults;
    private String summaryMessage;
    private String shareMessage;

    public static class OrderResult {
        private String itemName;
        private String orderType;
        private Boolean success;
        private String confirmCode;
        private String errorMsg;
        private String retryHint;

        public String getItemName() { return itemName; }
        public void setItemName(String itemName) { this.itemName = itemName; }
        public String getOrderType() { return orderType; }
        public void setOrderType(String orderType) { this.orderType = orderType; }
        public Boolean getSuccess() { return success; }
        public void setSuccess(Boolean success) { this.success = success; }
        public String getConfirmCode() { return confirmCode; }
        public void setConfirmCode(String confirmCode) { this.confirmCode = confirmCode; }
        public String getErrorMsg() { return errorMsg; }
        public void setErrorMsg(String errorMsg) { this.errorMsg = errorMsg; }
        public String getRetryHint() { return retryHint; }
        public void setRetryHint(String retryHint) { this.retryHint = retryHint; }
    }

    public Long getPlanId() { return planId; }
    public void setPlanId(Long planId) { this.planId = planId; }
    public Boolean getSuccess() { return success; }
    public void setSuccess(Boolean success) { this.success = success; }
    public Integer getTotalOrders() { return totalOrders; }
    public void setTotalOrders(Integer totalOrders) { this.totalOrders = totalOrders; }
    public Integer getSuccessOrders() { return successOrders; }
    public void setSuccessOrders(Integer successOrders) { this.successOrders = successOrders; }
    public Integer getFailedOrders() { return failedOrders; }
    public void setFailedOrders(Integer failedOrders) { this.failedOrders = failedOrders; }
    public List<OrderResult> getOrderResults() { return orderResults; }
    public void setOrderResults(List<OrderResult> orderResults) { this.orderResults = orderResults; }
    public String getSummaryMessage() { return summaryMessage; }
    public void setSummaryMessage(String summaryMessage) { this.summaryMessage = summaryMessage; }
    public String getShareMessage() { return shareMessage; }
    public void setShareMessage(String shareMessage) { this.shareMessage = shareMessage; }
}