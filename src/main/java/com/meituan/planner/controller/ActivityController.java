package com.meituan.planner.controller;

import com.meituan.planner.model.entity.Activity;
import com.meituan.planner.model.entity.ActivityTicket;
import com.meituan.planner.service.ActivityService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// @RestController — Feature 分支已下线（不再查询数据库活动）
@RequestMapping("/api/activity")
public class ActivityController {

    private final ActivityService activityService;

    public ActivityController(ActivityService activityService) {
        this.activityService = activityService;
    }

    @GetMapping("/list")
    public ResponseEntity<List<Activity>> listActivities(@RequestParam(defaultValue = "family") String scene) {
        List<Activity> activities = activityService.findActivitiesForScene(scene.toUpperCase());
        return ResponseEntity.ok(activities);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Activity> getActivity(@PathVariable Long id) {
        Activity activity = activityService.getById(id);
        if (activity == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(activity);
    }

    @GetMapping("/{id}/availability")
    public ResponseEntity<Map<String, Object>> checkAvailability(@PathVariable Long id,
                                                                  @RequestParam String timeSlot) {
        ActivityTicket ticket = activityService.checkAvailability(id, timeSlot);
        Map<String, Object> result = new HashMap<>();
        if (ticket != null) {
            result.put("available", ticket.getAvailableTickets() > 0);
            result.put("availableTickets", ticket.getAvailableTickets());
            result.put("totalTickets", ticket.getTotalTickets());
            result.put("timeSlot", ticket.getTimeSlot());
        } else {
            result.put("available", false);
            result.put("message", "该时段无票务数据");
        }
        return ResponseEntity.ok(result);
    }

    @GetMapping("/{id}/tickets")
    public ResponseEntity<List<ActivityTicket>> getTickets(@PathVariable Long id) {
        LocalDate tomorrow = LocalDate.now().plusDays(1);
        List<ActivityTicket> tickets = activityService.findTicketsForActivity(id, tomorrow);
        return ResponseEntity.ok(tickets);
    }

    @PostMapping("/{id}/book")
    public ResponseEntity<Map<String, Object>> bookTicket(@PathVariable Long id,
                                                           @RequestParam String timeSlot,
                                                           @RequestParam(defaultValue = "3") int count) {
        String confirmCode = activityService.bookTicket(id, timeSlot, count);
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("confirmCode", confirmCode);
        result.put("message", "活动购票成功！");
        return ResponseEntity.ok(result);
    }
}