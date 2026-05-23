package com.meituan.planner.service;

import com.meituan.planner.exception.NoSeatException;
import com.meituan.planner.exception.NoTicketException;
import com.meituan.planner.mapper.PlanMapper;
import com.meituan.planner.model.dto.PlanGenerateRequest;
import com.meituan.planner.model.dto.PlanItemResponse;
import com.meituan.planner.model.dto.PlanResponse;
import com.meituan.planner.model.entity.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

// @Service — Feature 分支已下线（不再依赖数据库计划引擎）
public class PlanEngineService {

    private static final Logger log = LoggerFactory.getLogger(PlanEngineService.class);

    private final NlpParserService nlpParserService;
    private final RestaurantService restaurantService;
    private final ActivityService activityService;
    private final PlanMapper planMapper;
    private final LlmClient llmClient;

    @Value("${plan.engine.buffer-minutes:20}")
    private int bufferMinutes;

    @Value("${plan.engine.max-retry:3}")
    private int maxRetry;

    public PlanEngineService(NlpParserService nlpParserService, RestaurantService restaurantService,
                             ActivityService activityService, PlanMapper planMapper,
                             LlmClient llmClient) {
        this.nlpParserService = nlpParserService;
        this.restaurantService = restaurantService;
        this.activityService = activityService;
        this.planMapper = planMapper;
        this.llmClient = llmClient;
    }

    @Transactional
    public PlanResponse generatePlan(PlanGenerateRequest request) {
        long startTime = System.currentTimeMillis();

        Map<String, Object> parsed = nlpParserService.parse(request.getUserInput(), request.getSceneType());
        int groupSize = (int) parsed.get("groupSize");
        int maxDuration = request.getMaxDurationMinutes() != null ? request.getMaxDurationMinutes() : (int) parsed.get("durationMinutes");
        String sceneType = request.getSceneType();

        @SuppressWarnings("unchecked")
        Map<String, String> constraints = (Map<String, String>) parsed.get("constraints");

        Plan plan = new Plan();
        plan.setSceneType(sceneType);
        plan.setUserInput(request.getUserInput());
        plan.setPlanName(generatePlanName(sceneType, maxDuration));
        plan.setStatus("GENERATING");
        plan.setTotalDurationMinutes(maxDuration);
        plan.setStartTime(request.getPreferredStartTime());
        plan.setEndTime(calculateEndTime(request.getPreferredStartTime(), maxDuration));
        plan.setTotalPrice(BigDecimal.ZERO);
        planMapper.insertPlan(plan);

        PlanResponse response = new PlanResponse();
        List<PlanItemResponse> items = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        BigDecimal totalPrice = BigDecimal.ZERO;

        try {
            String currentTime = request.getPreferredStartTime() != null ? request.getPreferredStartTime() : "14:00";
            int remainingMinutes = maxDuration;

            // 第1步: 安排活动（玩）
            Map<String, Object> activityResult = allocateActivity(sceneType, constraints, groupSize, currentTime, remainingMinutes, warnings);
            if (activityResult.get("item") != null) {
                PlanItemResponse activityItem = (PlanItemResponse) activityResult.get("item");
                int usedMinutes = (int) activityResult.get("usedMinutes");
                currentTime = (String) activityResult.get("newTime");
                remainingMinutes = (int) activityResult.get("remainingMinutes");

                PlanItem pi = createPlanItem(plan.getId(), activityItem, "ACTIVITY");
                activityItem.setId(pi.getId());
                items.add(activityItem);
                totalPrice = totalPrice.add(activityItem.getPrice() != null ? activityItem.getPrice() : BigDecimal.ZERO);
            }

            // 第2步: 安排餐厅（吃）
            String restaurantTime = calculateRestaurantTime(currentTime);
            Map<String, Object> restaurantResult = allocateRestaurant(sceneType, constraints, groupSize, restaurantTime, warnings);
            if (restaurantResult.get("item") != null) {
                PlanItemResponse restaurantItem = (PlanItemResponse) restaurantResult.get("item");
                int usedMinutes = (int) restaurantResult.get("usedMinutes");
                currentTime = (String) restaurantResult.get("newTime");
                remainingMinutes = (int) restaurantResult.get("remainingMinutes");

                PlanItem pi = createPlanItem(plan.getId(), restaurantItem, "RESTAURANT");
                restaurantItem.setId(pi.getId());
                items.add(restaurantItem);
                totalPrice = totalPrice.add(restaurantItem.getPrice() != null ? restaurantItem.getPrice() : BigDecimal.ZERO);
            }

            // 第3步: 安排额外活动（逛）
            if (remainingMinutes >= 60) {
                Map<String, Object> extraResult = allocateExtraActivity(sceneType, constraints, groupSize, currentTime, remainingMinutes, warnings);
                if (extraResult.get("item") != null) {
                    PlanItemResponse extraItem = (PlanItemResponse) extraResult.get("item");

                    PlanItem pi = createPlanItem(plan.getId(), extraItem, "ACTIVITY");
                    extraItem.setId(pi.getId());
                    items.add(extraItem);
                    totalPrice = totalPrice.add(extraItem.getPrice() != null ? extraItem.getPrice() : BigDecimal.ZERO);
                }
            }

            // 更新计划
            plan.setStatus("DRAFT");
            plan.setTotalPrice(totalPrice);
            planMapper.updateStatus(plan.getId(), "DRAFT");
            planMapper.updateShareCode(plan.getId(), plan.getShareCode());

            response.setPlanId(plan.getId());
            response.setPlanName(plan.getPlanName());
            response.setSceneType(sceneType);
            response.setSceneTypeDesc(getSceneTypeDesc(sceneType));
            response.setUserInput(request.getUserInput());
            response.setTotalDurationMinutes(maxDuration);
            response.setDurationDisplay(formatDuration(maxDuration));
            response.setStartTime(request.getPreferredStartTime());
            response.setEndTime(plan.getEndTime());
            response.setTotalPrice(totalPrice);
            response.setTotalPriceDisplay("¥" + totalPrice.setScale(2, RoundingMode.HALF_UP));
            response.setStatus("DRAFT");
            response.setItems(items);
            response.setWarnings(warnings);
            response.setSummaryText(generateSummary(items, sceneType, request.getPreferredStartTime(), plan.getEndTime()));
            response.setGenerationTimeMs(System.currentTimeMillis() - startTime);

        } catch (Exception e) {
            planMapper.updateStatus(plan.getId(), "FAILED");
            throw e;
        }

        return response;
    }

    private Map<String, Object> allocateActivity(String sceneType, Map<String, String> constraints,
                                                  int groupSize, String startTime, int remainingMinutes,
                                                  List<String> warnings) {
        Map<String, Object> result = new HashMap<>();
        List<Activity> activities = activityService.findActivitiesForScene(sceneType);

        if (activities.isEmpty()) {
            warnings.add("未找到合适的活动，已跳过活动安排");
            result.put("item", null);
            return result;
        }

        int allocMinutes = Math.min(remainingMinutes / 2, 180);
        List<Activity> suitable = activities.stream()
                .filter(a -> a.getDurationMinutes() <= allocMinutes + 30)
                .sorted((a, b) -> b.getRating().compareTo(a.getRating()))
                .toList();

        if (suitable.isEmpty()) {
            warnings.add("活动时长超出可用时间，已选择最近的活动");
            suitable = activities;
        }

        for (int retry = 0; retry < maxRetry; retry++) {
            Activity selected = suitable.get(retry % suitable.size());
            String timeSlot = buildTimeSlot(startTime, selected.getDurationMinutes());
            ActivityTicket ticket = activityService.checkAvailability(selected.getId(), timeSlot);

            if (ticket != null && ticket.getAvailableTickets() >= groupSize) {
                PlanItemResponse item = buildActivityItem(selected, startTime, ticket, groupSize);
                int usedMinutes = selected.getDurationMinutes() + bufferMinutes;
                String newTime = addMinutes(startTime, usedMinutes);

                result.put("item", item);
                result.put("usedMinutes", usedMinutes);
                result.put("remainingMinutes", remainingMinutes - usedMinutes);
                result.put("newTime", newTime);
                return result;
            }

            String nextTimeSlot = findNextAvailableTimeSlot(selected.getId(), groupSize);
            if (nextTimeSlot != null) {
                PlanItemResponse item = buildActivityItem(selected, nextTimeSlot.split("-")[0], null, groupSize);
                int usedMinutes = selected.getDurationMinutes() + bufferMinutes;
                String newTime = addMinutes(nextTimeSlot.split("-")[0], usedMinutes);

                result.put("item", item);
                result.put("usedMinutes", usedMinutes);
                result.put("remainingMinutes", remainingMinutes - usedMinutes);
                result.put("newTime", newTime);
                return result;
            }

            warnings.add(selected.getName() + " 档期不足，尝试备选活动...");
        }

        Activity fallback = suitable.get(0);
        PlanItemResponse fallbackItem = buildActivityItem(fallback, startTime, null, groupSize);
        fallbackItem.setNotes("⚠️ 该活动票务紧张，建议尽快确认");
        warnings.add("已自动选择备选活动: " + fallback.getName());

        int usedMinutes = fallback.getDurationMinutes() + bufferMinutes;
        result.put("item", fallbackItem);
        result.put("usedMinutes", usedMinutes);
        result.put("remainingMinutes", remainingMinutes - usedMinutes);
        result.put("newTime", addMinutes(startTime, usedMinutes));
        return result;
    }

    private Map<String, Object> allocateRestaurant(String sceneType, Map<String, String> constraints,
                                                    int groupSize, String startTime, List<String> warnings) {
        Map<String, Object> result = new HashMap<>();
        String diet = constraints != null ? constraints.get("diet") : null;
        List<Restaurant> restaurants = restaurantService.findRestaurantsForScene(sceneType, diet);

        if (restaurants.isEmpty()) {
            warnings.add("未找到合适的餐厅，已跳过餐厅安排");
            result.put("item", null);
            return result;
        }

        for (int retry = 0; retry < maxRetry; retry++) {
            Restaurant selected = restaurants.get(retry % restaurants.size());
            int eatDuration = 75;
            String timeSlot = buildTimeSlot(startTime, eatDuration);

            try {
                RestaurantSeat seat = restaurantService.checkAvailability(selected.getId(), timeSlot);
                if (seat != null && seat.getAvailableSeats() >= groupSize) {
                    PlanItemResponse item = buildRestaurantItem(selected, startTime, seat, groupSize, retry);
                    int usedMinutes = eatDuration + bufferMinutes;
                    String newTime = addMinutes(startTime, usedMinutes);

                    result.put("item", item);
                    result.put("usedMinutes", usedMinutes);
                    result.put("remainingMinutes", Integer.MAX_VALUE);
                    result.put("newTime", newTime);
                    return result;
                }
                warnings.add(selected.getName() + " 座位紧张（仅剩" + (seat != null ? seat.getAvailableSeats() : 0) + "座），尝试备选...");
            } catch (NoSeatException e) {
                warnings.add(e.getMessage() + "，尝试备选餐厅...");
            }
        }

        Restaurant fallback = restaurants.get(0);
        PlanItemResponse fallbackItem = buildRestaurantItem(fallback, startTime, null, groupSize, 0);
        fallbackItem.setNotes("⚠️ 该餐厅可能需要排队，建议提前到达");
        warnings.add("已自动选择备选餐厅: " + fallback.getName());

        int usedMinutes = 75 + bufferMinutes;
        result.put("item", fallbackItem);
        result.put("usedMinutes", usedMinutes);
        result.put("remainingMinutes", Integer.MAX_VALUE);
        result.put("newTime", addMinutes(startTime, usedMinutes));
        return result;
    }

    private Map<String, Object> allocateExtraActivity(String sceneType, Map<String, String> constraints,
                                                       int groupSize, String startTime, int remainingMinutes,
                                                       List<String> warnings) {
        Map<String, Object> result = new HashMap<>();
        List<Activity> activities = activityService.findActivitiesForScene(sceneType);

        List<Activity> shortActivities = activities.stream()
                .filter(a -> a.getDurationMinutes() <= remainingMinutes - bufferMinutes)
                .sorted((a, b) -> b.getRating().compareTo(a.getRating()))
                .toList();

        if (shortActivities.isEmpty()) {
            warnings.add("剩余时间不足，跳过额外活动安排");
            result.put("item", null);
            return result;
        }

        Activity selected = shortActivities.get(0);
        PlanItemResponse item = buildActivityItem(selected, startTime, null, groupSize);
        item.setNotes("自由活动 — " + selected.getDescription());

        result.put("item", item);
        return result;
    }

    private PlanItemResponse buildActivityItem(Activity activity, String startTime, ActivityTicket ticket, int groupSize) {
        PlanItemResponse item = new PlanItemResponse();
        item.setItemType("ACTIVITY");
        item.setItemTypeIcon("🎯");
        item.setRefId(activity.getId());
        item.setItemName(activity.getName());
        item.setStartTime(startTime);
        item.setEndTime(addMinutes(startTime, activity.getDurationMinutes()));
        item.setDurationMinutes(activity.getDurationMinutes());
        item.setDurationDisplay(formatDuration(activity.getDurationMinutes()));
        item.setPrice(activity.getPrice() != null ? activity.getPrice().multiply(BigDecimal.valueOf(groupSize)) : BigDecimal.ZERO);
        item.setPriceDisplay("¥" + (item.getPrice() != null ? item.getPrice().setScale(0, RoundingMode.HALF_UP) : BigDecimal.ZERO) + " (" + groupSize + "人)");
        item.setSortOrder(1);
        item.setStatus("AVAILABLE");
        item.setAddress(activity.getAddress());
        item.setRating(activity.getRating());
        item.setImageUrl(activity.getImageUrl());

        Map<String, Object> extra = new HashMap<>();
        extra.put("category", activity.getCategory());
        extra.put("description", activity.getDescription());
        extra.put("minAge", activity.getMinAge());
        if (ticket != null) {
            extra.put("availableTickets", ticket.getAvailableTickets());
        }
        item.setExtraInfo(extra);
        return item;
    }

    private PlanItemResponse buildRestaurantItem(Restaurant restaurant, String startTime, RestaurantSeat seat, int groupSize, int retry) {
        PlanItemResponse item = new PlanItemResponse();
        item.setItemType("RESTAURANT");
        item.setItemTypeIcon("🍽️");
        item.setRefId(restaurant.getId());
        item.setItemName(restaurant.getName());
        item.setStartTime(startTime);
        item.setEndTime(addMinutes(startTime, 75));
        item.setDurationMinutes(75);
        item.setDurationDisplay("约1小时15分钟");
        item.setPrice(restaurant.getAvgPrice() != null ? restaurant.getAvgPrice().multiply(BigDecimal.valueOf(groupSize)) : BigDecimal.ZERO);
        item.setPriceDisplay("约¥" + (item.getPrice() != null ? item.getPrice().setScale(0, RoundingMode.HALF_UP) : BigDecimal.ZERO) + " (" + groupSize + "人)");
        item.setSortOrder(2);
        item.setStatus("AVAILABLE");
        item.setAddress(restaurant.getAddress());
        item.setRating(restaurant.getRating());
        item.setImageUrl(restaurant.getImageUrl());
        item.setNotes(retry > 0 ? "备选餐厅" : null);

        Map<String, Object> extra = new HashMap<>();
        extra.put("cuisine", restaurant.getCuisine());
        extra.put("category", restaurant.getCategory());
        extra.put("hasQueue", restaurant.getHasQueue());
        extra.put("queueWaitMinutes", restaurant.getQueueWaitMinutes());
        if (seat != null) {
            extra.put("availableSeats", seat.getAvailableSeats());
        }
        item.setExtraInfo(extra);
        return item;
    }

    private PlanItem createPlanItem(Long planId, PlanItemResponse response, String itemType) {
        PlanItem item = new PlanItem();
        item.setPlanId(planId);
        item.setItemType(itemType);
        item.setRefId(response.getRefId());
        item.setItemName(response.getItemName());
        item.setStartTime(response.getStartTime());
        item.setEndTime(response.getEndTime());
        item.setDurationMinutes(response.getDurationMinutes());
        item.setPrice(response.getPrice());
        item.setSortOrder(response.getSortOrder());
        item.setStatus("PENDING");
        item.setNotes(response.getNotes());
        planMapper.insertPlanItem(item);
        return item;
    }

    private String findNextAvailableTimeSlot(Long activityId, int neededTickets) {
        LocalDate tomorrow = LocalDate.now().plusDays(1);
        List<ActivityTicket> tickets = activityService.findTicketsForActivity(activityId, tomorrow);
        for (ActivityTicket t : tickets) {
            if (t.getAvailableTickets() >= neededTickets) {
                return t.getTimeSlot();
            }
        }
        return null;
    }

    private String buildTimeSlot(String start, int durationMinutes) {
        String end = addMinutes(start, durationMinutes);
        return start + "-" + end;
    }

    private String addMinutes(String time, int minutes) {
        LocalTime lt = LocalTime.parse(time, DateTimeFormatter.ofPattern("HH:mm"));
        lt = lt.plusMinutes(minutes);
        return lt.format(DateTimeFormatter.ofPattern("HH:mm"));
    }

    private String calculateEndTime(String startTime, int totalMinutes) {
        return addMinutes(startTime, totalMinutes);
    }

    private String calculateRestaurantTime(String afterActivity) {
        LocalTime lt = LocalTime.parse(afterActivity, DateTimeFormatter.ofPattern("HH:mm"));
        if (lt.isBefore(LocalTime.of(17, 0))) {
            return "17:00";
        }
        return afterActivity;
    }

    private String generatePlanName(String sceneType, int durationMinutes) {
        try {
            String scene = "FAMILY".equals(sceneType) ? "亲子" : "好友";
            String prompt = String.format(
                    "为%s半日计划生成一个简短有趣的名字（8个字以内），时长%s。只返回名字，不要加引号。",
                    scene, formatDuration(durationMinutes));
            String aiName = llmClient.chat("你是一个创意文案助手。", prompt, 0.8, 64);
            if (aiName != null && !aiName.isBlank()) {
                return aiName.trim().replaceAll("^[\"']|[\"']$", "");
            }
        } catch (Exception e) {
            log.debug("LLM 生成计划名失败，使用默认名称: {}", e.getMessage());
        }
        String scene = "FAMILY".equals(sceneType) ? "亲子欢乐" : "好友欢聚";
        return scene + "半日计划（" + formatDuration(durationMinutes) + "）";
    }

    private String formatDuration(int minutes) {
        int hours = minutes / 60;
        int mins = minutes % 60;
        if (mins == 0) return hours + "小时";
        if (hours == 0) return mins + "分钟";
        return hours + "小时" + mins + "分钟";
    }

    private String getSceneTypeDesc(String sceneType) {
        return "FAMILY".equals(sceneType) ? "家庭场景 · 亲子同乐" : "朋友场景 · 好友欢聚";
    }

    private String generateSummary(List<PlanItemResponse> items, String sceneType, String startTime, String endTime) {
        try {
            String scene = "FAMILY".equals(sceneType) ? "家庭亲子" : "朋友聚会";
            StringBuilder itemDesc = new StringBuilder();
            for (PlanItemResponse item : items) {
                if ("ACTIVITY".equals(item.getItemType())) {
                    itemDesc.append(String.format("- %s %s-%s %s\n",
                            item.getItemName(), item.getStartTime(), item.getEndTime(),
                            item.getNotes() != null ? "(" + item.getNotes() + ")" : ""));
                } else if ("RESTAURANT".equals(item.getItemType())) {
                    itemDesc.append(String.format("- %s %s-%s 就餐\n",
                            item.getItemName(), item.getStartTime(), item.getEndTime()));
                }
            }
            String prompt = String.format(
                    "场景: %s\n开始时间: %s\n结束时间: %s\n行程:\n%s\n请用2-3句自然口语生成一个总结，要求亲切、有感染力。只返回总结文本。",
                    scene, startTime, endTime, itemDesc.toString());
            String aiSummary = llmClient.chat("你是一个贴心小助手。", prompt, 0.7, 256);
            if (aiSummary != null && !aiSummary.isBlank()) {
                return aiSummary.trim();
            }
        } catch (Exception e) {
            log.debug("LLM 生成总结失败，使用默认总结: {}", e.getMessage());
        }

        // fallback
        StringBuilder sb = new StringBuilder();
        sb.append("搞定了，").append(startTime).append("出发，");
        for (PlanItemResponse item : items) {
            if ("ACTIVITY".equals(item.getItemType())) {
                sb.append("先去").append(item.getItemName()).append("玩").append(formatDuration(item.getDurationMinutes())).append("，");
            } else if ("RESTAURANT".equals(item.getItemType())) {
                sb.append("然后去").append(item.getItemName()).append("吃饭，");
            }
        }
        sb.append("预计").append(endTime).append("结束。");
        if ("FAMILY".equals(sceneType)) {
            sb.append("祝一家人玩得开心！");
        } else {
            sb.append("祝大家玩得尽兴！");
        }
        return sb.toString();
    }

    public PlanResponse getPlanById(Long planId) {
        Plan plan = planMapper.findById(planId);
        if (plan == null) return null;

        List<PlanItem> items = planMapper.findItemsByPlanId(planId);
        PlanResponse response = new PlanResponse();
        response.setPlanId(plan.getId());
        response.setPlanName(plan.getPlanName());
        response.setSceneType(plan.getSceneType());
        response.setUserInput(plan.getUserInput());
        response.setTotalDurationMinutes(plan.getTotalDurationMinutes());
        response.setStartTime(plan.getStartTime());
        response.setEndTime(plan.getEndTime());
        response.setTotalPrice(plan.getTotalPrice());
        response.setStatus(plan.getStatus());
        response.setShareCode(plan.getShareCode());
        if (plan.getShareCode() != null) {
            response.setShareUrl("/share/" + plan.getShareCode());
        }

        List<PlanItemResponse> itemResponses = new ArrayList<>();
        for (PlanItem item : items) {
            PlanItemResponse pir = new PlanItemResponse();
            pir.setId(item.getId());
            pir.setItemType(item.getItemType());
            pir.setItemTypeIcon("ACTIVITY".equals(item.getItemType()) ? "🎯" : "🍽️");
            pir.setRefId(item.getRefId());
            pir.setItemName(item.getItemName());
            pir.setStartTime(item.getStartTime());
            pir.setEndTime(item.getEndTime());
            pir.setDurationMinutes(item.getDurationMinutes());
            pir.setPrice(item.getPrice());
            pir.setSortOrder(item.getSortOrder());
            pir.setStatus(item.getStatus());
            pir.setNotes(item.getNotes());
            itemResponses.add(pir);
        }
        response.setItems(itemResponses);
        return response;
    }
}