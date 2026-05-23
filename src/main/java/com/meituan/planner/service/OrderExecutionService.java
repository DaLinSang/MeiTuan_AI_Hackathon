package com.meituan.planner.service;

import com.meituan.planner.exception.NoSeatException;
import com.meituan.planner.exception.NoTicketException;
import com.meituan.planner.mapper.OrderMapper;
import com.meituan.planner.mapper.PlanMapper;
import com.meituan.planner.model.dto.ExecuteResponse;
import com.meituan.planner.model.entity.Plan;
import com.meituan.planner.model.entity.PlanItem;
import com.meituan.planner.model.entity.PlanOrder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

// @Service — Feature 分支已下线（不再依赖数据库订单执行）
public class OrderExecutionService {

    private final PlanMapper planMapper;
    private final OrderMapper orderMapper;
    private final RestaurantService restaurantService;
    private final ActivityService activityService;

    public OrderExecutionService(PlanMapper planMapper, OrderMapper orderMapper,
                                  RestaurantService restaurantService, ActivityService activityService) {
        this.planMapper = planMapper;
        this.orderMapper = orderMapper;
        this.restaurantService = restaurantService;
        this.activityService = activityService;
    }

    @Transactional
    public ExecuteResponse executePlan(Long planId) {
        Plan plan = planMapper.findById(planId);
        if (plan == null) {
            throw new IllegalArgumentException("计划不存在: " + planId);
        }

        List<PlanItem> items = planMapper.findItemsByPlanId(planId);
        planMapper.updateStatus(planId, "EXECUTING");

        ExecuteResponse response = new ExecuteResponse();
        response.setPlanId(planId);
        List<ExecuteResponse.OrderResult> results = new ArrayList<>();
        int successCount = 0;
        int failCount = 0;

        List<CompletableFuture<ExecuteResponse.OrderResult>> futures = new ArrayList<>();

        for (PlanItem item : items) {
            CompletableFuture<ExecuteResponse.OrderResult> future = CompletableFuture.supplyAsync(() -> {
                try {
                    ExecuteResponse.OrderResult result = executeItem(item, planId);
                    result.setItemName(item.getItemName());
                    return result;
                } catch (Exception e) {
                    ExecuteResponse.OrderResult result = new ExecuteResponse.OrderResult();
                    result.setItemName(item.getItemName());
                    result.setSuccess(false);
                    result.setErrorMsg(e.getMessage());
                    return result;
                }
            });
            futures.add(future);
        }

        for (CompletableFuture<ExecuteResponse.OrderResult> future : futures) {
            try {
                ExecuteResponse.OrderResult result = future.get(3, TimeUnit.SECONDS);
                results.add(result);
                if (result.getSuccess()) {
                    successCount++;
                    planMapper.updatePlanItemStatus(
                            items.stream().filter(i -> i.getItemName().equals(result.getItemName()))
                                    .findFirst().map(PlanItem::getId).orElse(null),
                            "CONFIRMED"
                    );
                } else {
                    failCount++;
                }
            } catch (Exception e) {
                ExecuteResponse.OrderResult result = new ExecuteResponse.OrderResult();
                result.setSuccess(false);
                result.setErrorMsg("执行超时: " + e.getMessage());
                results.add(result);
                failCount++;
            }
        }

        boolean allSuccess = failCount == 0;
        planMapper.updateStatus(planId, allSuccess ? "CONFIRMED" : "PARTIAL_SUCCESS");

        response.setSuccess(allSuccess);
        response.setTotalOrders(items.size());
        response.setSuccessOrders(successCount);
        response.setFailedOrders(failCount);
        response.setOrderResults(results);
        response.setSummaryMessage(buildSummary(allSuccess, successCount, failCount));
        response.setShareMessage(buildShareMessage(plan, items));

        return response;
    }

    private ExecuteResponse.OrderResult executeItem(PlanItem item, Long planId) {
        ExecuteResponse.OrderResult result = new ExecuteResponse.OrderResult();
        result.setItemName(item.getItemName());

        int groupSize = 4;

        try {
            String confirmCode;
            if ("ACTIVITY".equals(item.getItemType())) {
                result.setOrderType("购票");
                confirmCode = activityService.bookTicket(item.getRefId(), buildTimeSlot(item), groupSize);
                result.setRetryHint(null);
            } else if ("RESTAURANT".equals(item.getItemType())) {
                result.setOrderType("订座");
                confirmCode = restaurantService.reserveSeat(item.getRefId(), buildTimeSlot(item), groupSize);
                result.setRetryHint(null);
            } else {
                result.setOrderType("其他");
                confirmCode = "CFM-" + UUID.randomUUID().toString().substring(0, 8);
            }

            result.setSuccess(true);
            result.setConfirmCode(confirmCode);

            PlanOrder order = new PlanOrder();
            order.setPlanId(planId);
            order.setPlanItemId(item.getId());
            order.setOrderType(result.getOrderType());
            order.setRefId(item.getRefId());
            order.setQuantity(groupSize);
            order.setTotalPrice(item.getPrice());
            order.setStatus("CONFIRMED");
            order.setConfirmCode(confirmCode);
            orderMapper.insertOrder(order);

        } catch (NoSeatException e) {
            result.setSuccess(false);
            result.setOrderType("订座");
            result.setErrorMsg(e.getMessage());
            result.setRetryHint(e.getSuggestion());
            saveFailedOrder(planId, item, "RESTAURANT", groupSize, e.getMessage());
        } catch (NoTicketException e) {
            result.setSuccess(false);
            result.setOrderType("购票");
            result.setErrorMsg(e.getMessage());
            result.setRetryHint(e.getSuggestion());
            saveFailedOrder(planId, item, "ACTIVITY", groupSize, e.getMessage());
        } catch (Exception e) {
            result.setSuccess(false);
            result.setErrorMsg(e.getMessage());
            result.setRetryHint("请稍后重试");
            saveFailedOrder(planId, item, item.getItemType(), groupSize, e.getMessage());
        }

        return result;
    }

    private void saveFailedOrder(Long planId, PlanItem item, String orderType, int quantity, String errorMsg) {
        PlanOrder order = new PlanOrder();
        order.setPlanId(planId);
        order.setPlanItemId(item.getId());
        order.setOrderType(orderType);
        order.setRefId(item.getRefId());
        order.setQuantity(quantity);
        order.setTotalPrice(item.getPrice());
        order.setStatus("FAILED");
        order.setErrorMsg(errorMsg);
        orderMapper.insertOrder(order);
    }

    private String buildTimeSlot(PlanItem item) {
        return item.getStartTime() + "-" + item.getEndTime();
    }

    private String buildSummary(boolean allSuccess, int successCount, int failCount) {
        if (allSuccess) {
            return "🎉 全部预订成功！一切就绪，准备出发！";
        }
        return "⚠️ " + successCount + " 项成功，" + failCount + " 项失败，请查看详情并重试失败项。";
    }

    private String buildShareMessage(Plan plan, List<PlanItem> items) {
        StringBuilder sb = new StringBuilder();
        sb.append("搞定了，").append(plan.getStartTime()).append("出发，");
        for (PlanItem item : items) {
            if ("ACTIVITY".equals(item.getItemType())) {
                sb.append("先去").append(item.getItemName()).append("，");
            } else if ("RESTAURANT".equals(item.getItemType())) {
                sb.append("然后去").append(item.getItemName()).append("吃饭，");
            }
        }
        sb.append("预计").append(plan.getEndTime()).append("结束！");
        return sb.toString();
    }
}