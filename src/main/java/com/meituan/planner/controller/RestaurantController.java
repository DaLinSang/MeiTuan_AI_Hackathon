package com.meituan.planner.controller;

import com.meituan.planner.model.entity.Restaurant;
import com.meituan.planner.model.entity.RestaurantSeat;
import com.meituan.planner.service.RestaurantService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

// @RestController — Feature 分支已下线（不再查询数据库餐厅）
@RequestMapping("/api/restaurant")
public class RestaurantController {

    private final RestaurantService restaurantService;

    public RestaurantController(RestaurantService restaurantService) {
        this.restaurantService = restaurantService;
    }

    @GetMapping("/list")
    public ResponseEntity<List<Restaurant>> listRestaurants(@RequestParam(defaultValue = "family") String category) {
        List<Restaurant> restaurants = restaurantService.findRestaurantsForScene(category.toUpperCase(), null);
        return ResponseEntity.ok(restaurants);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Restaurant> getRestaurant(@PathVariable Long id) {
        Restaurant restaurant = restaurantService.getById(id);
        if (restaurant == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(restaurant);
    }

    @GetMapping("/{id}/availability")
    public ResponseEntity<Map<String, Object>> checkAvailability(@PathVariable Long id,
                                                                  @RequestParam String timeSlot) {
        RestaurantSeat seat = restaurantService.checkAvailability(id, timeSlot);
        Map<String, Object> result = new HashMap<>();
        if (seat != null) {
            result.put("available", seat.getAvailableSeats() > 0);
            result.put("availableSeats", seat.getAvailableSeats());
            result.put("totalSeats", seat.getTotalSeats());
            result.put("timeSlot", seat.getTimeSlot());
        } else {
            result.put("available", false);
            result.put("message", "该时段无座位数据");
        }
        return ResponseEntity.ok(result);
    }

    @PostMapping("/{id}/reserve")
    public ResponseEntity<Map<String, Object>> reserveSeat(@PathVariable Long id,
                                                            @RequestParam String timeSlot,
                                                            @RequestParam(defaultValue = "3") int guestCount) {
        String confirmCode = restaurantService.reserveSeat(id, timeSlot, guestCount);
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("confirmCode", confirmCode);
        result.put("message", "餐厅订座成功！");
        return ResponseEntity.ok(result);
    }
}