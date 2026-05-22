package com.meituan.planner.model.entity;

import java.time.LocalDate;

public class RestaurantSeat {
    private Long id;
    private Long restaurantId;
    private LocalDate seatDate;
    private String timeSlot;
    private Integer totalSeats;
    private Integer bookedSeats;
    private Integer availableSeats;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getRestaurantId() { return restaurantId; }
    public void setRestaurantId(Long restaurantId) { this.restaurantId = restaurantId; }
    public LocalDate getSeatDate() { return seatDate; }
    public void setSeatDate(LocalDate seatDate) { this.seatDate = seatDate; }
    public String getTimeSlot() { return timeSlot; }
    public void setTimeSlot(String timeSlot) { this.timeSlot = timeSlot; }
    public Integer getTotalSeats() { return totalSeats; }
    public void setTotalSeats(Integer totalSeats) { this.totalSeats = totalSeats; }
    public Integer getBookedSeats() { return bookedSeats; }
    public void setBookedSeats(Integer bookedSeats) { this.bookedSeats = bookedSeats; }
    public Integer getAvailableSeats() { return availableSeats; }
    public void setAvailableSeats(Integer availableSeats) { this.availableSeats = availableSeats; }
}