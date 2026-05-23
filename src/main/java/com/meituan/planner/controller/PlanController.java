package com.meituan.planner.controller;

import com.meituan.planner.model.dto.*;
import com.meituan.planner.service.LlmAgentService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.HashMap;
import java.util.Map;

/**
 * 活动规划 Controller — Feature 分支版本。
 * <p>
 * 本版本完全移除数据库依赖，所有智能由 LlmAgentService（大模型）驱动。
 * 旧版 DB 相关代码（PlanEngineService / OrderExecutionService / PlanMapper）已不再注入。
 */
@RestController
@RequestMapping("/api/plan")
public class PlanController {

    private final LlmAgentService llmAgentService;

    public PlanController(LlmAgentService llmAgentService) {
        this.llmAgentService = llmAgentService;
    }

    // ==================== 计划生成（核心接口） ====================

    @PostMapping("/generate")
    public ResponseEntity<PlanResponse> generatePlan(@Valid @RequestBody PlanGenerateRequest request) {
        PlanResponse response = llmAgentService.generatePlan(request);
        return ResponseEntity.ok(response);
    }

    // ==================== 计划查询 ====================

    @GetMapping("/{planId}")
    public ResponseEntity<PlanResponse> getPlan(@PathVariable Long planId) {
        PlanResponse response = llmAgentService.getPlanById(String.valueOf(planId));
        if (response == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(response);
    }

    // ==================== 模拟执行 ====================

    @PostMapping("/execute")
    public ResponseEntity<ExecuteResponse> executePlan(@RequestBody ExecuteRequest request) {
        ExecuteResponse response = llmAgentService.executePlan(String.valueOf(request.getPlanId()));
        return ResponseEntity.ok(response);
    }

    // ==================== 分享 ====================

    @PostMapping("/share")
    public ResponseEntity<Map<String, Object>> sharePlan(@RequestBody ShareRequest request) {
        Map<String, Object> result = llmAgentService.sharePlan(
                String.valueOf(request.getPlanId()),
                request.getSharedByName(),
                request.getSharedTo()
        );
        return ResponseEntity.ok(result);
    }

    @GetMapping("/share/{shareCode}")
    public ResponseEntity<PlanResponse> getSharedPlan(@PathVariable String shareCode) {
        PlanResponse plan = llmAgentService.getSharedPlan(shareCode);
        if (plan == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(plan);
    }

    @PostMapping("/share/{shareCode}/confirm")
    public ResponseEntity<Map<String, Object>> confirmShare(@PathVariable String shareCode,
                                                             @RequestBody Map<String, String> body) {
        Map<String, Object> result = llmAgentService.confirmShare(shareCode,
                body.getOrDefault("feedback", "确认"));
        if (result == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(result);
    }

    // ==================== 以下为旧版 DB 相关代码（已注释，保留参考） ====================

    /*
    // 旧版依赖（需要 DB + Mapper 支持，Feature 分支已下线）
    // private final PlanEngineService planEngineService;
    // private final OrderExecutionService orderExecutionService;
    // private final PlanMapper planMapper;

    // public PlanController(PlanEngineService planEngineService, OrderExecutionService orderExecutionService,
    //                       PlanMapper planMapper) {
    //     this.planEngineService = planEngineService;
    //     this.orderExecutionService = orderExecutionService;
    //     this.planMapper = planMapper;
    // }

    // @PostMapping("/generate")
    // public ResponseEntity<PlanResponse> generatePlan(@Valid @RequestBody PlanGenerateRequest request) {
    //     PlanResponse response = planEngineService.generatePlan(request);
    //     return ResponseEntity.ok(response);
    // }

    // @GetMapping("/{planId}")
    // public ResponseEntity<PlanResponse> getPlan(@PathVariable Long planId) {
    //     PlanResponse response = planEngineService.getPlanById(planId);
    //     if (response == null) {
    //         return ResponseEntity.notFound().build();
    //     }
    //     return ResponseEntity.ok(response);
    // }

    // @PostMapping("/execute")
    // public ResponseEntity<ExecuteResponse> executePlan(@RequestBody ExecuteRequest request) {
    //     ExecuteResponse response = orderExecutionService.executePlan(request.getPlanId());
    //     return ResponseEntity.ok(response);
    // }

    // @PostMapping("/share")
    // public ResponseEntity<Map<String, Object>> sharePlan(@RequestBody ShareRequest request) {
    //     String shareCode = UUID.randomUUID().toString().substring(0, 8);
    //     planMapper.updateShareCode(request.getPlanId(), shareCode);
    //     PlanShare share = new PlanShare();
    //     share.setPlanId(request.getPlanId());
    //     share.setShareCode(shareCode);
    //     share.setSharedBy(request.getSharedByName() != null ? request.getSharedByName() : "小明");
    //     share.setSharedTo(request.getSharedTo() != null ? request.getSharedTo() : "小张");
    //     share.setStatus("PENDING");
    //     planMapper.insertShare(share);
    //     Map<String, Object> result = new HashMap<>();
    //     result.put("shareCode", shareCode);
    //     result.put("shareUrl", "/share/" + shareCode);
    //     result.put("message", "搞定了，" + share.getSharedBy() + "已经把计划分享给" + share.getSharedTo() + "，等待确认！");
    //     return ResponseEntity.ok(result);
    // }

    // @GetMapping("/share/{shareCode}")
    // public ResponseEntity<PlanResponse> getSharedPlan(@PathVariable String shareCode) {
    //     var plan = planMapper.findByShareCode(shareCode);
    //     if (plan == null) {
    //         return ResponseEntity.notFound().build();
    //     }
    //     PlanResponse response = planEngineService.getPlanById(plan.getId());
    //     return ResponseEntity.ok(response);
    // }

    // @PostMapping("/share/{shareCode}/confirm")
    // public ResponseEntity<Map<String, Object>> confirmShare(@PathVariable String shareCode,
    //                                                          @RequestBody Map<String, String> body) {
    //     PlanShare share = planMapper.findShareByCode(shareCode);
    //     if (share == null) {
    //         return ResponseEntity.notFound().build();
    //     }
    //     String feedback = body.getOrDefault("feedback", "确认");
    //     planMapper.updateShareStatus(share.getId(), "CONFIRMED", feedback);
    //     Map<String, Object> result = new HashMap<>();
    //     result.put("status", "CONFIRMED");
    //     result.put("message", "已确认方案，准备出发！");
    //     return ResponseEntity.ok(result);
    // }
    */
}