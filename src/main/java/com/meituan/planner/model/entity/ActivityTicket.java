package com.meituan.planner.model.entity;

import java.time.LocalDate;

public class ActivityTicket {
    private Long id;
    private Long activityId;
    private LocalDate ticketDate;
    private String timeSlot;
    private Integer totalTickets;
    private Integer soldTickets;
    private Integer availableTickets;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getActivityId() { return activityId; }
    public void setActivityId(Long activityId) { this.activityId = activityId; }
    public LocalDate getTicketDate() { return ticketDate; }
    public void setTicketDate(LocalDate ticketDate) { this.ticketDate = ticketDate; }
    public String getTimeSlot() { return timeSlot; }
    public void setTimeSlot(String timeSlot) { this.timeSlot = timeSlot; }
    public Integer getTotalTickets() { return totalTickets; }
    public void setTotalTickets(Integer totalTickets) { this.totalTickets = totalTickets; }
    public Integer getSoldTickets() { return soldTickets; }
    public void setSoldTickets(Integer soldTickets) { this.soldTickets = soldTickets; }
    public Integer getAvailableTickets() { return availableTickets; }
    public void setAvailableTickets(Integer availableTickets) { this.availableTickets = availableTickets; }
}