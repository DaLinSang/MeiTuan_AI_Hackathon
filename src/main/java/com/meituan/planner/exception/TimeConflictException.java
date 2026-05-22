package com.meituan.planner.exception;

public class TimeConflictException extends RuntimeException {
    private final String itemA;
    private final String itemB;
    private final String conflictTime;

    public TimeConflictException(String itemA, String itemB, String conflictTime, String message) {
        super(message);
        this.itemA = itemA;
        this.itemB = itemB;
        this.conflictTime = conflictTime;
    }

    public String getItemA() { return itemA; }
    public String getItemB() { return itemB; }
    public String getConflictTime() { return conflictTime; }
}