package com.meituan.planner.controller;

import com.meituan.planner.model.dto.*;
import com.meituan.planner.service.PlanEngineService;
import com.meituan.planner.service.OrderExecutionService;
import com.meituan.planner.mapper.PlanMapper;
import com.meituan.planner.model.entity.PlanShare;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/plan")
public class PlanController {

    private final PlanEngineService planEngineService;
    private final OrderExecutionService orderExecutionService;
    private final PlanMapper planMapper;

    public PlanController(PlanEngineService planEngineService, OrderExecutionService orderExecutionService,
                          PlanMapper planMapper) {
        this.planEngineService = planEngineService;
        this.orderExecutionService = orderExecutionService;
        this.planMapper = planMapper;
    }

    @PostMapping("/generate")
    public ResponseEntity<PlanResponse> generatePlan(@Valid @RequestBody PlanGenerateRequest request) {
        PlanResponse response = planEngineService.generatePlan(request);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{planId}")
    public ResponseEntity<PlanResponse> getPlan(@PathVariable Long planId) {
        PlanResponse response = planEngineService.getPlanById(planId);
        if (response == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(response);
    }

    @PostMapping("/execute")
    public ResponseEntity<ExecuteResponse> executePlan(@RequestBody ExecuteRequest request) {
        ExecuteResponse response = orderExecutionService.executePlan(request.getPlanId());
        return ResponseEntity.ok(response);
    }

    @PostMapping("/share")
    public ResponseEntity<Map<String, Object>> sharePlan(@RequestBody ShareRequest request) {
        String shareCode = UUID.randomUUID().toString().substring(0, 8);

        planMapper.updateShareCode(request.getPlanId(), shareCode);

        PlanShare share = new PlanShare();
        share.setPlanId(request.getPlanId());
        share.setShareCode(shareCode);
        share.setSharedBy(request.getSharedByName() != null ? request.getSharedByName() : "小明");
        share.setSharedTo(request.getSharedTo() != null ? request.getSharedTo() : "小张");
        share.setStatus("PENDING");
        planMapper.insertShare(share);

        Map<String, Object> result = new HashMap<>();
        result.put("shareCode", shareCode);
        result.put("shareUrl", "/share/" + shareCode);
        result.put("message", "搞定了，" + share.getSharedBy() + "已经把计划分享给" + share.getSharedTo() + "，等待确认！");
        return ResponseEntity.ok(result);
    }

    @GetMapping("/share/{shareCode}")
    public ResponseEntity<PlanResponse> getSharedPlan(@PathVariable String shareCode) {
        var plan = planMapper.findByShareCode(shareCode);
        if (plan == null) {
            return ResponseEntity.notFound().build();
        }
        PlanResponse response = planEngineService.getPlanById(plan.getId());
        return ResponseEntity.ok(response);
    }

    @PostMapping("/share/{shareCode}/confirm")
    public ResponseEntity<Map<String, Object>> confirmShare(@PathVariable String shareCode,
                                                             @RequestBody Map<String, String> body) {
        PlanShare share = planMapper.findShareByCode(shareCode);
        if (share == null) {
            return ResponseEntity.notFound().build();
        }
        String feedback = body.getOrDefault("feedback", "确认");
        planMapper.updateShareStatus(share.getId(), "CONFIRMED", feedback);

        Map<String, Object> result = new HashMap<>();
        result.put("status", "CONFIRMED");
        result.put("message", "已确认方案，准备出发！");
        return ResponseEntity.ok(result);
    }
}