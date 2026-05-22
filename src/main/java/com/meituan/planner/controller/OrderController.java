package com.meituan.planner.controller;

import com.meituan.planner.mapper.OrderMapper;
import com.meituan.planner.model.entity.PlanOrder;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/order")
public class OrderController {

    private final OrderMapper orderMapper;

    public OrderController(OrderMapper orderMapper) {
        this.orderMapper = orderMapper;
    }

    @GetMapping("/plan/{planId}")
    public ResponseEntity<List<PlanOrder>> getOrdersByPlan(@PathVariable Long planId) {
        List<PlanOrder> orders = orderMapper.findByPlanId(planId);
        System.out.println("用于测试github");
        return ResponseEntity.ok(orders);
    }

    @GetMapping("/{id}")
    public ResponseEntity<PlanOrder> getOrder(@PathVariable Long id) {
        PlanOrder order = orderMapper.findById(id);
        if (order == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(order);
    }
}