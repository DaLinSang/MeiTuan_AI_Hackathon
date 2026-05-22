package com.meituan.planner.model.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Restaurant {
    private Long id;
    private String name;
    private String category;
    private String cuisine;
    private BigDecimal avgPrice;
    private BigDecimal rating;
    private String address;
    private Double latitude;
    private Double longitude;
    private String tags;
    private String imageUrl;
    private String openingTime;
    private String closingTime;
    private Boolean hasQueue;
    private Integer queueWaitMinutes;
    private LocalDateTime createdAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getCuisine() { return cuisine; }
    public void setCuisine(String cuisine) { this.cuisine = cuisine; }
    public BigDecimal getAvgPrice() { return avgPrice; }
    public void setAvgPrice(BigDecimal avgPrice) { this.avgPrice = avgPrice; }
    public BigDecimal getRating() { return rating; }
    public void setRating(BigDecimal rating) { this.rating = rating; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public Double getLatitude() { return latitude; }
    public void setLatitude(Double latitude) { this.latitude = latitude; }
    public Double getLongitude() { return longitude; }
    public void setLongitude(Double longitude) { this.longitude = longitude; }
    public String getTags() { return tags; }
    public void setTags(String tags) { this.tags = tags; }
    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
    public String getOpeningTime() { return openingTime; }
    public void setOpeningTime(String openingTime) { this.openingTime = openingTime; }
    public String getClosingTime() { return closingTime; }
    public void setClosingTime(String closingTime) { this.closingTime = closingTime; }
    public Boolean getHasQueue() { return hasQueue; }
    public void setHasQueue(Boolean hasQueue) { this.hasQueue = hasQueue; }
    public Integer getQueueWaitMinutes() { return queueWaitMinutes; }
    public void setQueueWaitMinutes(Integer queueWaitMinutes) { this.queueWaitMinutes = queueWaitMinutes; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}