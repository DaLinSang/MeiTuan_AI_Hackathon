package com.meituan.planner.mapper;

import com.meituan.planner.model.entity.Restaurant;
import com.meituan.planner.model.entity.RestaurantSeat;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

// @Mapper — Feature 分支已下线（不再使用 MyBatis）
public interface RestaurantMapper {
    List<Restaurant> findByCategory(@Param("category") String category);
    List<Restaurant> findByTags(@Param("tags") String tags);
    List<Restaurant> findNearby(@Param("latitude") Double latitude, @Param("longitude") Double longitude);
    Restaurant findById(@Param("id") Long id);

    RestaurantSeat findSeatAvailability(@Param("restaurantId") Long restaurantId,
                                         @Param("seatDate") LocalDate seatDate,
                                         @Param("timeSlot") String timeSlot);

    int bookSeat(@Param("restaurantId") Long restaurantId,
                 @Param("seatDate") LocalDate seatDate,
                 @Param("timeSlot") String timeSlot,
                 @Param("count") Integer count);

    List<RestaurantSeat> findSeatsByRestaurantAndDate(@Param("restaurantId") Long restaurantId,
                                                       @Param("seatDate") LocalDate seatDate);
}