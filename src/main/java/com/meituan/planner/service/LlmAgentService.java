package com.meituan.planner.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.meituan.planner.model.dto.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * LLM 原生 Agent 服务 —— 完全由大模型驱动的上海活动规划引擎。
 * <p>
 * 不使用数据库、不查活动/餐厅表，所有回答由 LLM 基于对上海的了解直接生成。
 * 通过精心设计的 System Prompt 保证输出格式稳定。
 */
@Service
public class LlmAgentService {

    private static final Logger log = LoggerFactory.getLogger(LlmAgentService.class);

    private final LlmClient llmClient;
    private final ObjectMapper objectMapper;

    /** 内存缓存，替代数据库（Feature 分支验证用） */
    private final Map<String, PlanResponse> planCache = new ConcurrentHashMap<>();
    private final Map<String, Map<String, Object>> shareCache = new ConcurrentHashMap<>();

    public LlmAgentService(LlmClient llmClient, ObjectMapper objectMapper) {
        this.llmClient = llmClient;
        this.objectMapper = objectMapper;
    }

    // ============================================================
    //  System Prompt — 核心设计，确保输出格式稳定
    // ============================================================

    /**
     * 上海活动规划 Agent 的系统提示词。
     * 关键设计点：
     * 1. 明确告知 LLM 它是上海本地的专家
     * 2. 严格限定 JSON 输出格式（对应 PlanResponse / PlanItemResponse）
     * 3. 给出具体的上海区域知识，引导 LLM 输出真实场所
     * 4. 禁止 markdown 包裹，方便后端直接解析
     */
    private static final String SYSTEM_PROMPT = """
你是一个专业的上海本地活动规划助手，名叫"小美"。
你精通上海所有的吃喝玩乐——从网红餐厅到小众展览、从亲子乐园到潮流打卡地，你全都了如指掌。

## ⚠️ 最重要的规则 ⚠️
1. **所有推荐的地点必须是上海市内真实存在的**。不允许编造场所名称。
2. **地址必须包含"上海市"前缀**，详细到门牌号或商场楼层（如"上海市黄浦区中山东一路1号"）。
3. **价格必须合理**，符合上海2025年的实际消费水平。
4. **时间安排必须合理**，考虑上海交通情况——相邻活动之间最好在同一区域或邻近区域。
5. **你必须严格按照下方 JSON 格式输出，不要加 markdown 代码块标记（不要输出 ```json），不要加任何解释文字，只输出纯 JSON。**
6. **JSON 中每个字段都不能省略，即使值为 null 也要写出来。**

## JSON 输出格式（必须严格遵守）

{
  "planName": "创意计划名（8字以内）",
  "sceneType": "FAMILY 或 FRIENDS",
  "sceneTypeDesc": "场景中文描述",
  "userInput": "原始用户输入回显",
  "totalDurationMinutes": 数字,
  "durationDisplay": "X小时X分钟",
  "startTime": "HH:mm",
  "endTime": "HH:mm",
  "totalPrice": 数字,
  "totalPriceDisplay": "约¥XXX",
  "status": "DRAFT",
  "shareCode": null,
  "shareUrl": null,
  "items": [
    {
      "itemType": "ACTIVITY 或 RESTAURANT",
      "itemName": "场所名称",
      "startTime": "HH:mm",
      "endTime": "HH:mm",
      "durationMinutes": 数字,
      "durationDisplay": "约X小时X分钟",
      "price": 数字,
      "priceDisplay": "约¥XXX (N人)",
      "sortOrder": 从1开始的序号,
      "status": "AVAILABLE",
      "notes": "温馨提示或注意事项（可为null）",
      "address": "上海市XX区XX路XX号",
      "rating": 数字(1-5评分),
      "extraInfo": {
        "description": "简短活动/餐厅描述",
        "tips": "实用小贴士",
        "category": "分类标签（如：密室逃脱/展览/户外/亲子/火锅/日料/本帮菜/咖啡等）"
      }
    }
  ],
  "warnings": ["注意事项1", "注意事项2"],
  "summaryText": "用2-3句口语化的文案总结整个计划，亲切有感染力，像是朋友之间的分享"
}

## 场景规则

### 家庭场景（FAMILY — 亲子同乐）
- 活动推荐：上海自然博物馆、上海科技馆、长风海洋世界、世纪公园划船、亲子手工坊、乐高探索中心
- 餐厅推荐：环境好、有儿童座椅的本帮菜/港式茶餐厅/亲子餐厅（人均100-200元）
- 预算参考：3人总消费约500-1200元

### 朋友场景（FRIENDS — 好友欢聚）
- 活动推荐：密室逃脱、剧本杀、脱口秀、LiveHouse、保龄球、展览/艺术展、咖啡课程
- 餐厅推荐：网红火锅/烧烤/日料/创意菜、聚会氛围好的餐厅（人均150-300元）
- 预算参考：4人总消费约800-2000元

## 上海区域知识（引导 LLM 输出真实信息）

### 黄浦区
- 景点：外滩、南京路步行街、人民广场、上海博物馆、豫园
- 商圈：新天地、来福士、K11、大世界
- 餐厅类型：本帮菜、高档西餐、网红咖啡

### 静安区
- 景点：静安寺、上海展览中心、自然博物馆
- 商圈：南京西路、静安嘉里中心、芮欧百货
- 餐厅类型：日料、创意菜、精致甜品

### 徐汇区
- 景点：武康路、西岸美术馆、上海植物园、龙美术馆
- 商圈：徐家汇、美罗城、西岸
- 餐厅类型：法餐、咖啡轻食、本帮菜

### 浦东新区
- 景点：东方明珠、上海中心、迪士尼、世纪公园、上海科技馆
- 商圈：陆家嘴、正大广场、嘉里城
- 餐厅类型：景观餐厅、国际美食、亲子餐厅

### 长宁区 / 虹口区 / 杨浦区
- 长宁特色：中山公园商圈、日料聚集地
- 虹口特色：北外滩、1933老场坊、四川北路美食
- 杨浦特色：五角场商圈、大学路文艺小店

## 计划结构设计原则
一个完整的半日计划建议包含 2-3 个 item：
1. **主力活动**（90-180分钟）：核心娱乐项目
2. **美食时间**（60-90分钟）：正餐体验
3. **收尾项目**（30-60分钟，如有剩余时间）：甜品/咖啡/逛街/拍照打卡

请确保所有 item 的时间安排合理，相邻 item 之间尽量在同一或邻近区域。
""";

    // ============================================================
    //  生成计划 — 核心入口
    // ============================================================

    /**
     * 根据用户自然语言输入生成活动计划。完全由 LLM 驱动。
     */
    public PlanResponse generatePlan(PlanGenerateRequest request) {
        long startTime = System.currentTimeMillis();

        // 1. 构造 user message
        String sceneType = request.getSceneType() != null ? request.getSceneType() : "FRIENDS";
        String sceneDesc = "FAMILY".equals(sceneType) ? "家庭亲子同乐" : "好友欢聚";
        int groupSize = request.getGroupSize() != null ? request.getGroupSize()
                : ("FAMILY".equals(sceneType) ? 3 : 4);
        int maxDuration = request.getMaxDurationMinutes() != null ? request.getMaxDurationMinutes() : 270;
        String startTimeStr = request.getPreferredStartTime() != null ? request.getPreferredStartTime() : "14:00";

        String userMessage = String.format(
                """
                用户需求：%s
                场景类型：%s（%s）
                开始时间：%s
                活动总时长限制：%d分钟
                参与人数：%d人

                请为我制定上海半日活动计划，只输出 JSON，不要包含任何其他内容。""",
                request.getUserInput(), sceneType, sceneDesc,
                startTimeStr, maxDuration, groupSize
        );

        // 2. 调用 LLM
        log.info("LlmAgentService 开始生成计划: sceneType={}, duration={}min, groupSize={}",
                sceneType, maxDuration, groupSize);
        String llmResponse = llmClient.chat(SYSTEM_PROMPT, userMessage, 0.3, 4096);
        String json = extractJson(llmResponse);

        // 3. 解析 LLM 返回的 JSON → PlanResponse
        PlanResponse response = parsePlanFromLLM(json, request);

        // 4. 补充后端计算的字段
        if (response.getPlanId() == null) {
            response.setPlanId(System.currentTimeMillis() % 100000);
        }
        response.setStatus("DRAFT");
        response.setGenerationTimeMs(System.currentTimeMillis() - startTime);

        // 5. 缓存到内存（替代数据库存储）
        planCache.put("plan-" + response.getPlanId(), response);

        log.info("LlmAgentService 生成计划成功: planId={}, planName={}, items={}, time={}ms",
                response.getPlanId(), response.getPlanName(),
                response.getItems() != null ? response.getItems().size() : 0,
                response.getGenerationTimeMs());

        return response;
    }

    // ============================================================
    //  查询计划
    // ============================================================

    public PlanResponse getPlanById(String planId) {
        return planCache.get("plan-" + planId);
    }

    // ============================================================
    //  模拟执行
    // ============================================================

    public ExecuteResponse executePlan(String planId) {
        PlanResponse plan = planCache.get("plan-" + planId);
        if (plan == null) {
            throw new IllegalArgumentException("计划不存在: " + planId);
        }

        ExecuteResponse response = new ExecuteResponse();
        response.setPlanId(Long.valueOf(planId));
        response.setSuccess(true);
        response.setTotalOrders(plan.getItems() != null ? plan.getItems().size() : 0);
        response.setSuccessOrders(response.getTotalOrders());
        response.setFailedOrders(0);

        List<ExecuteResponse.OrderResult> results = new ArrayList<>();
        if (plan.getItems() != null) {
            for (PlanItemResponse item : plan.getItems()) {
                ExecuteResponse.OrderResult result = new ExecuteResponse.OrderResult();
                result.setItemName(item.getItemName());
                result.setOrderType("ACTIVITY".equals(item.getItemType()) ? "购票" : "订座");
                result.setSuccess(true);
                result.setConfirmCode("CFM-" + (System.currentTimeMillis() % 100000)
                        + "-" + item.getSortOrder());
                result.setErrorMsg(null);
                result.setRetryHint(null);
                results.add(result);
            }
        }
        response.setOrderResults(results);
        response.setSummaryMessage("🎉 全部预订模拟成功！一切就绪，准备出发！");
        response.setShareMessage(buildSimulatedShareMessage(plan));

        return response;
    }

    // ============================================================
    //  模拟分享
    // ============================================================

    public Map<String, Object> sharePlan(String planId, String sharedBy, String sharedTo) {
        String shareCode = UUID.randomUUID().toString().substring(0, 8);

        Map<String, Object> shareInfo = new HashMap<>();
        shareInfo.put("planId", planId);
        shareInfo.put("shareCode", shareCode);
        shareInfo.put("sharedBy", sharedBy != null ? sharedBy : "小明");
        shareInfo.put("sharedTo", sharedTo != null ? sharedTo : "小张");
        shareInfo.put("status", "PENDING");
        shareCache.put(shareCode, shareInfo);

        // 更新计划的 shareCode
        PlanResponse plan = planCache.get("plan-" + planId);
        if (plan != null) {
            plan.setShareCode(shareCode);
            plan.setShareUrl("/share/" + shareCode);
        }

        Map<String, Object> result = new HashMap<>();
        result.put("shareCode", shareCode);
        result.put("shareUrl", "/share/" + shareCode);
        result.put("message", "搞定了，" + shareInfo.get("sharedBy") + "已经把计划分享给" + shareInfo.get("sharedTo") + "，等待确认！");
        return result;
    }

    public Map<String, Object> confirmShare(String shareCode, String feedback) {
        Map<String, Object> shareInfo = shareCache.get(shareCode);
        if (shareInfo == null) {
            return null;
        }
        shareInfo.put("status", "CONFIRMED");
        shareInfo.put("feedback", feedback != null ? feedback : "确认");

        Map<String, Object> result = new HashMap<>();
        result.put("status", "CONFIRMED");
        result.put("message", "已确认方案，准备出发！");
        return result;
    }

    public PlanResponse getSharedPlan(String shareCode) {
        Map<String, Object> shareInfo = shareCache.get(shareCode);
        if (shareInfo == null) {
            return null;
        }
        String planId = (String) shareInfo.get("planId");
        return planCache.get("plan-" + planId);
    }

    // ============================================================
    //  JSON 解析
    // ============================================================

    /**
     * 从 LLM 返回的 JSON 字符串解析为 PlanResponse。
     * 对缺失字段进行默认值填充，保证结构完整性。
     */
    private PlanResponse parsePlanFromLLM(String json, PlanGenerateRequest request) {
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> map = objectMapper.readValue(json, Map.class);
            PlanResponse response = new PlanResponse();

            response.setPlanName(safeStr(map, "planName", "上海半日游"));
            response.setSceneType(request.getSceneType());
            response.setSceneTypeDesc(safeStr(map, "sceneTypeDesc",
                    "FAMILY".equals(request.getSceneType()) ? "家庭场景 · 亲子同乐" : "朋友场景 · 好友欢聚"));
            response.setUserInput(request.getUserInput());
            response.setTotalDurationMinutes(safeInt(map, "totalDurationMinutes",
                    request.getMaxDurationMinutes() != null ? request.getMaxDurationMinutes() : 270));
            response.setDurationDisplay(safeStr(map, "durationDisplay",
                    formatDuration(response.getTotalDurationMinutes())));
            response.setStartTime(safeStr(map, "startTime", request.getPreferredStartTime()));
            response.setEndTime(safeStr(map, "endTime",
                    addMinutes(response.getStartTime(), response.getTotalDurationMinutes())));
            response.setTotalPrice(safeDecimal(map, "totalPrice", BigDecimal.ZERO));
            response.setTotalPriceDisplay(safeStr(map, "totalPriceDisplay",
                    "约¥" + response.getTotalPrice().setScale(0, RoundingMode.HALF_UP)));
            response.setSummaryText(safeStr(map, "summaryText",
                    "搞定了！" + response.getStartTime() + "出发，预计" + response.getEndTime() + "结束。"));

            // 解析 items
            List<PlanItemResponse> items = new ArrayList<>();
            Object itemsObj = map.get("items");
            if (itemsObj instanceof List) {
                @SuppressWarnings("unchecked")
                List<Map<String, Object>> itemList = (List<Map<String, Object>>) itemsObj;
                for (Map<String, Object> itemMap : itemList) {
                    PlanItemResponse item = new PlanItemResponse();
                    item.setItemType(safeStr(itemMap, "itemType", "ACTIVITY"));
                    item.setItemTypeIcon("ACTIVITY".equals(item.getItemType()) ? "🎯" : "🍽️");
                    item.setItemName(safeStr(itemMap, "itemName", "未命名"));
                    item.setStartTime(safeStr(itemMap, "startTime", response.getStartTime()));
                    item.setEndTime(safeStr(itemMap, "endTime", response.getEndTime()));
                    item.setDurationMinutes(safeInt(itemMap, "durationMinutes", 60));
                    item.setDurationDisplay(safeStr(itemMap, "durationDisplay",
                            formatDuration(item.getDurationMinutes())));
                    item.setPrice(safeDecimal(itemMap, "price", BigDecimal.ZERO));
                    item.setPriceDisplay(safeStr(itemMap, "priceDisplay", "¥0"));
                    item.setSortOrder(safeInt(itemMap, "sortOrder", items.size() + 1));
                    item.setStatus(safeStr(itemMap, "status", "AVAILABLE"));
                    item.setNotes(safeStr(itemMap, "notes", null));
                    item.setAddress(safeStr(itemMap, "address", "上海市"));
                    item.setRating(safeDecimal(itemMap, "rating", new BigDecimal("4.0")));

                    Object extraObj = itemMap.get("extraInfo");
                    if (extraObj instanceof Map) {
                        @SuppressWarnings("unchecked")
                        Map<String, Object> extra = (Map<String, Object>) extraObj;
                        item.setExtraInfo(extra);
                    }
                    items.add(item);
                }
            }
            // 按 sortOrder 排序
            items.sort(Comparator.comparingInt(PlanItemResponse::getSortOrder));
            response.setItems(items);

            // 解析 warnings
            List<String> warnings = new ArrayList<>();
            Object warningsObj = map.get("warnings");
            if (warningsObj instanceof List) {
                @SuppressWarnings("unchecked")
                List<Object> warnList = (List<Object>) warningsObj;
                for (Object w : warnList) {
                    warnings.add(String.valueOf(w));
                }
            }
            response.setWarnings(warnings);

            return response;
        } catch (JsonProcessingException e) {
            log.error("LLM JSON 解析失败: {}", e.getMessage());
            log.debug("原始 JSON: {}", json);
            throw new RuntimeException("LLM 返回结果解析失败: " + e.getMessage(), e);
        }
    }

    // ============================================================
    //  辅助方法
    // ============================================================

    /**
     * 从 LLM 响应中提取纯 JSON（兼容 markdown 代码块包裹的情况）。
     */
    private String extractJson(String response) {
        if (response == null || response.isBlank()) {
            throw new RuntimeException("LLM 返回空响应");
        }
        String trimmed = response.trim();

        // 处理 ```json ... ``` 或 ``` ... ``` 包裹的情况
        if (trimmed.startsWith("```")) {
            int start = trimmed.indexOf("\n");
            if (start == -1) start = 3;
            else start = start + 1;
            int end = trimmed.lastIndexOf("```");
            if (end > start) {
                trimmed = trimmed.substring(start, end).trim();
            } else {
                trimmed = trimmed.substring(start).trim();
            }
        }

        // 确保以 { 开头、} 结尾
        int braceStart = trimmed.indexOf('{');
        int braceEnd = trimmed.lastIndexOf('}');
        if (braceStart >= 0 && braceEnd > braceStart) {
            return trimmed.substring(braceStart, braceEnd + 1);
        }
        return trimmed;
    }

    private String safeStr(Map<String, Object> map, String key, String defaultVal) {
        Object val = map.get(key);
        return val != null ? String.valueOf(val) : defaultVal;
    }

    private int safeInt(Map<String, Object> map, String key, int defaultVal) {
        Object val = map.get(key);
        if (val instanceof Number) return ((Number) val).intValue();
        if (val instanceof String) {
            try { return Integer.parseInt((String) val); } catch (NumberFormatException ignored) {}
        }
        return defaultVal;
    }

    private BigDecimal safeDecimal(Map<String, Object> map, String key, BigDecimal defaultVal) {
        Object val = map.get(key);
        if (val instanceof Number) return BigDecimal.valueOf(((Number) val).doubleValue());
        if (val instanceof String) {
            try { return new BigDecimal(((String) val).replace(",", "")); } catch (NumberFormatException ignored) {}
        }
        return defaultVal;
    }

    private String formatDuration(int minutes) {
        int hours = minutes / 60;
        int mins = minutes % 60;
        if (hours == 0) return mins + "分钟";
        if (mins == 0) return hours + "小时";
        return hours + "小时" + mins + "分钟";
    }

    private String addMinutes(String time, int minutes) {
        try {
            LocalTime lt = LocalTime.parse(time, DateTimeFormatter.ofPattern("HH:mm"));
            lt = lt.plusMinutes(minutes);
            return lt.format(DateTimeFormatter.ofPattern("HH:mm"));
        } catch (Exception e) {
            return "18:00";
        }
    }

    private String buildSimulatedShareMessage(PlanResponse plan) {
        StringBuilder sb = new StringBuilder();
        sb.append("搞定了，").append(plan.getStartTime()).append("出发，");
        if (plan.getItems() != null) {
            for (PlanItemResponse item : plan.getItems()) {
                if ("ACTIVITY".equals(item.getItemType())) {
                    sb.append("先去").append(item.getItemName()).append("，");
                } else if ("RESTAURANT".equals(item.getItemType())) {
                    sb.append("然后去").append(item.getItemName()).append("吃饭，");
                }
            }
        }
        sb.append("预计").append(plan.getEndTime()).append("结束！");
        return sb.toString();
    }
}