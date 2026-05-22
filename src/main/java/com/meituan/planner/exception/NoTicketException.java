package com.meituan.planner.exception;

public class NoTicketException extends RuntimeException {
    private final Long activityId;
    private final String timeSlot;
    private final String suggestion;

    public NoTicketException(Long activityId, String timeSlot, String message) {
        super(message);
        this.activityId = activityId;
        this.timeSlot = timeSlot;
        this.suggestion = "建议尝试其他时间段或选择其他活动";
    }

    public NoTicketException(Long activityId, String timeSlot, String message, String suggestion) {
        super(message);
        this.activityId = activityId;
        this.timeSlot = timeSlot;
        this.suggestion = suggestion;
    }

    public Long getActivityId() { return activityId; }
    public String getTimeSlot() { return timeSlot; }
    public String getSuggestion() { return suggestion; }
}