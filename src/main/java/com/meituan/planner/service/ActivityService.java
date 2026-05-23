package com.meituan.planner.service;

import com.meituan.planner.exception.NoTicketException;
import com.meituan.planner.mapper.ActivityMapper;
import com.meituan.planner.model.entity.Activity;
import com.meituan.planner.model.entity.ActivityTicket;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// @Service — Feature 分支已下线（不再依赖数据库活动查询）
public class ActivityService {

    private final ActivityMapper activityMapper;

    public ActivityService(ActivityMapper activityMapper) {
        this.activityMapper = activityMapper;
    }

    public List<Activity> findActivitiesForScene(String sceneType) {
        List<Activity> activities = new ArrayList<>();

        if ("FAMILY".equals(sceneType)) {
            activities.addAll(activityMapper.findBySceneTags("family"));
            activities.addAll(activityMapper.findBySceneTags("kids"));
            activities.addAll(activityMapper.findByCategory("outdoor"));
            activities.addAll(activityMapper.findByCategory("workshop"));
        } else if ("FRIENDS".equals(sceneType)) {
            activities.addAll(activityMapper.findBySceneTags("friends"));
            activities.addAll(activityMapper.findByCategory("escape_room"));
            activities.addAll(activityMapper.findByCategory("exhibition"));
            activities.addAll(activityMapper.findByCategory("walking"));
            activities.addAll(activityMapper.findByCategory("movie"));
        }

        if (activities.isEmpty()) {
            activities.addAll(activityMapper.findByCategory("movie"));
        }

        return activities.stream().distinct().toList();
    }

    public ActivityTicket checkAvailability(Long activityId, String timeSlot) {
        LocalDate tomorrow = LocalDate.now().plusDays(1);
        return activityMapper.findTicketAvailability(activityId, tomorrow, timeSlot);
    }

    @Transactional
    public String bookTicket(Long activityId, String timeSlot, int ticketCount) {
        LocalDate tomorrow = LocalDate.now().plusDays(1);

        ActivityTicket ticket = activityMapper.findTicketAvailability(activityId, tomorrow, timeSlot);
        if (ticket == null) {
            throw new NoTicketException(activityId, timeSlot,
                    "该活动在 " + timeSlot + " 时段暂无票务数据",
                    "建议选择其他时间段或类似活动");
        }

        if (ticket.getAvailableTickets() < ticketCount) {
            throw new NoTicketException(activityId, timeSlot,
                    "该时段仅剩 " + ticket.getAvailableTickets() + " 张票，无法满足 " + ticketCount + " 张需求",
                    "建议尝试相邻时段或选择其他活动");
        }

        int updated = activityMapper.bookTicket(activityId, tomorrow, timeSlot, ticketCount);
        if (updated == 0) {
            throw new NoTicketException(activityId, timeSlot,
                    "购票失败，票可能已被抢走",
                    "建议立即重试或选择备选活动");
        }

        return "TKT-" + System.currentTimeMillis() % 100000;
    }

    public Activity getById(Long id) {
        return activityMapper.findById(id);
    }

    public List<ActivityTicket> findTicketsForActivity(Long activityId, LocalDate date) {
        return activityMapper.findTicketsByActivityAndDate(activityId, date);
    }
}