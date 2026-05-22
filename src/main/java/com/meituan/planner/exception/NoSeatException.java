package com.meituan.planner.exception;

public class NoSeatException extends RuntimeException {
    private final Long restaurantId;
    private final String timeSlot;
    private final String suggestion;

    public NoSeatException(Long restaurantId, String timeSlot, String message) {
        super(message);
        this.restaurantId = restaurantId;
        this.timeSlot = timeSlot;
        this.suggestion = "建议尝试其他时间段或选择附近其他餐厅";
    }

    public NoSeatException(Long restaurantId, String timeSlot, String message, String suggestion) {
        super(message);
        this.restaurantId = restaurantId;
        this.timeSlot = timeSlot;
        this.suggestion = suggestion;
    }

    public Long getRestaurantId() { return restaurantId; }
    public String getTimeSlot() { return timeSlot; }
    public String getSuggestion() { return suggestion; }
}