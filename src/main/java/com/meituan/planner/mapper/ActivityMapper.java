package com.meituan.planner.mapper;

import com.meituan.planner.model.entity.Activity;
import com.meituan.planner.model.entity.ActivityTicket;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

// @Mapper — Feature 分支已下线（不再使用 MyBatis）
public interface ActivityMapper {
    List<Activity> findBySceneTags(@Param("sceneTags") String sceneTags);
    List<Activity> findByCategory(@Param("category") String category);
    Activity findById(@Param("id") Long id);

    ActivityTicket findTicketAvailability(@Param("activityId") Long activityId,
                                           @Param("ticketDate") LocalDate ticketDate,
                                           @Param("timeSlot") String timeSlot);

    int bookTicket(@Param("activityId") Long activityId,
                   @Param("ticketDate") LocalDate ticketDate,
                   @Param("timeSlot") String timeSlot,
                   @Param("count") Integer count);

    List<ActivityTicket> findTicketsByActivityAndDate(@Param("activityId") Long activityId,
                                                       @Param("ticketDate") LocalDate ticketDate);
}