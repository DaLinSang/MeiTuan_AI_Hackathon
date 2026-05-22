package com.meituan.planner.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(NoSeatException.class)
    public ResponseEntity<Map<String, Object>> handleNoSeat(NoSeatException ex) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", LocalDateTime.now().toString());
        body.put("error", "NO_SEAT_AVAILABLE");
        body.put("message", ex.getMessage());
        body.put("restaurantId", ex.getRestaurantId());
        body.put("timeSlot", ex.getTimeSlot());
        body.put("suggestion", ex.getSuggestion());
        body.put("retryable", true);
        return ResponseEntity.status(HttpStatus.CONFLICT).body(body);
    }

    @ExceptionHandler(NoTicketException.class)
    public ResponseEntity<Map<String, Object>> handleNoTicket(NoTicketException ex) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", LocalDateTime.now().toString());
        body.put("error", "NO_TICKET_AVAILABLE");
        body.put("message", ex.getMessage());
        body.put("activityId", ex.getActivityId());
        body.put("timeSlot", ex.getTimeSlot());
        body.put("suggestion", ex.getSuggestion());
        body.put("retryable", true);
        return ResponseEntity.status(HttpStatus.CONFLICT).body(body);
    }

    @ExceptionHandler(TimeConflictException.class)
    public ResponseEntity<Map<String, Object>> handleTimeConflict(TimeConflictException ex) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", LocalDateTime.now().toString());
        body.put("error", "TIME_CONFLICT");
        body.put("message", ex.getMessage());
        body.put("itemA", ex.getItemA());
        body.put("itemB", ex.getItemB());
        body.put("conflictTime", ex.getConflictTime());
        body.put("retryable", true);
        return ResponseEntity.status(HttpStatus.CONFLICT).body(body);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleGeneral(Exception ex) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", LocalDateTime.now().toString());
        body.put("error", "INTERNAL_ERROR");
        body.put("message", ex.getMessage());
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(body);
    }
}