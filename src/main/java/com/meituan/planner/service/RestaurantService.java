package com.meituan.planner.service;

import com.meituan.planner.exception.NoSeatException;
import com.meituan.planner.mapper.RestaurantMapper;
import com.meituan.planner.model.entity.Restaurant;
import com.meituan.planner.model.entity.RestaurantSeat;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// @Service — Feature 分支已下线（不再依赖数据库餐厅查询）
public class RestaurantService {

    private final RestaurantMapper restaurantMapper;

    public RestaurantService(RestaurantMapper restaurantMapper) {
        this.restaurantMapper = restaurantMapper;
    }

    public List<Restaurant> findRestaurantsForScene(String sceneType, String dietConstraint) {
        List<Restaurant> restaurants = new ArrayList<>();

        if ("FAMILY".equals(sceneType)) {
            restaurants.addAll(restaurantMapper.findByCategory("family"));
            restaurants.addAll(restaurantMapper.findByCategory("dimsum"));
            if (dietConstraint != null && dietConstraint.contains("lowCalorie")) {
                restaurants.addAll(restaurantMapper.findByCategory("healthy"));
            }
        } else if ("FRIENDS".equals(sceneType)) {
            restaurants.addAll(restaurantMapper.findByTags("聚会"));
            restaurants.addAll(restaurantMapper.findByCategory("bbq"));
            restaurants.addAll(restaurantMapper.findByCategory("hotpot"));
            restaurants.addAll(restaurantMapper.findByCategory("japanese"));
        }

        if (restaurants.isEmpty()) {
            restaurants.addAll(restaurantMapper.findByCategory("chinese"));
        }

        return restaurants.stream().distinct().toList();
    }

    public RestaurantSeat checkAvailability(Long restaurantId, String timeSlot) {
        LocalDate tomorrow = LocalDate.now().plusDays(1);
        RestaurantSeat seat = restaurantMapper.findSeatAvailability(restaurantId, tomorrow, timeSlot);
        return seat;
    }

    @Transactional
    public String reserveSeat(Long restaurantId, String timeSlot, int guestCount) {
        LocalDate tomorrow = LocalDate.now().plusDays(1);

        RestaurantSeat seat = restaurantMapper.findSeatAvailability(restaurantId, tomorrow, timeSlot);
        if (seat == null) {
            throw new NoSeatException(restaurantId, timeSlot,
                    "该餐厅在 " + timeSlot + " 时段暂无座位数据",
                    "建议选择其他餐厅或联系餐厅确认");
        }

        if (seat.getAvailableSeats() < guestCount) {
            throw new NoSeatException(restaurantId, timeSlot,
                    "该时段仅剩 " + seat.getAvailableSeats() + " 个座位，无法满足 " + guestCount + " 人需求",
                    "建议尝试相邻时段或选择其他餐厅");
        }

        int updated = restaurantMapper.bookSeat(restaurantId, tomorrow, timeSlot, guestCount);
        if (updated == 0) {
            throw new NoSeatException(restaurantId, timeSlot,
                    "预订失败，座位可能已被抢走",
                    "建议立即重试或选择备选餐厅");
        }

        return "RSV-" + System.currentTimeMillis() % 100000;
    }

    public Restaurant getById(Long id) {
        return restaurantMapper.findById(id);
    }
}