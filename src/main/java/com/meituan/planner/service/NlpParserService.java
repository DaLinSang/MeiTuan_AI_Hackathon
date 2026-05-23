package com.meituan.planner.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.meituan.planner.model.enums.SceneType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// @Service — Feature 分支已下线（LLM Agent 自行处理语义解析）
public class NlpParserService {

    private static final Logger log = LoggerFactory.getLogger(NlpParserService.class);

    private final LlmClient llmClient;
    private final ObjectMapper objectMapper;

    public NlpParserService(LlmClient llmClient, ObjectMapper objectMapper) {
        this.llmClient = llmClient;
        this.objectMapper = objectMapper;
    }

    /**
     * 解析用户自然语言输入，提取结构化信息。
     * 优先使用 LLM 做语义理解，失败时自动回退到正则匹配。
     */
    public Map<String, Object> parse(String userInput, String sceneType) {
        try {
            return parseWithLLM(userInput, sceneType);
        } catch (Exception e) {
            log.warn("LLM 解析失败，回退到正则模式: {}", e.getMessage());
            return parseByRegex(userInput, sceneType);
        }
    }

    // ==================== LLM 解析 ====================

    private static final String SYSTEM_PROMPT = """
            你是一个活动规划助手，负责从用户的自然语言输入中提取关键信息。
            请严格返回 JSON，不要包含任何其他内容（不要加 markdown 代码块标记）。

            返回格式：
            {
              "groupSize": <人数, 整数>,
              "durationMinutes": <时长, 整数, 单位分钟>,
              "locationHint": "<地点, 字符串>",
              "constraints": {
                "<约束名>": "<约束值>"
              },
              "keywords": ["<关键词1>", "<关键词2>"],
              "summary": "<一句话概括用户需求>"
            }

            约束提取规则（constraints）：
            - 提到孩子/亲子/带娃 → kidFriendly: "true", minAge: "3"
            - 提到减肥/减脂/控制体重 → diet: "lowCalorie"
            - 提到家庭/家人 → familyActivity: "true"
            - 提到朋友/兄弟/闺蜜/聚会 → socialActivity: "true", mixedGender: "true"
            - 提到便宜/实惠/省钱 → budget: "economy"
            - 提到刺激/极限/冒险 → adventureLevel: "high"

            时长推算规则（durationMinutes）：
            - 明确说"X小时" → X * 60
            - "半天"/"一下午" → 300
            - 无明确信息 → 300

            人数推算规则（groupSize）：
            - 家庭场景且无明确人数 → 3
            - 朋友场景且无明确人数 → 4
            - 明确说"X个人"/"X人" → X
            """;

    private Map<String, Object> parseWithLLM(String userInput, String sceneType) {
        String sceneDesc = SceneType.valueOf(sceneType).getDescription();
        String userMessage = String.format(
                "场景类型: %s (%s)\n用户输入: %s\n请提取关键信息并以 JSON 格式返回。",
                sceneType, sceneDesc, userInput
        );

        String llmResponse = llmClient.chat(SYSTEM_PROMPT, userMessage, 0.2, 1024);
        String json = extractJson(llmResponse);

        Map<String, Object> llmResult;
        try {
            llmResult = objectMapper.readValue(json,
                    new TypeReference<Map<String, Object>>() {});
        } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
            throw new RuntimeException("LLM 返回的 JSON 解析失败: " + e.getMessage(), e);
        }

        // 合并必要字段，确保返回值与原有接口兼容
        Map<String, Object> result = new HashMap<>();
        result.put("sceneType", sceneType);
        result.put("sceneTypeDesc", sceneDesc);

        // 从 LLM 结果中安全提取字段，类型不对时用默认值
        result.put("groupSize", safeGetInt(llmResult, "groupSize",
                "FAMILY".equals(sceneType) ? 3 : 4));
        result.put("durationMinutes", safeGetInt(llmResult, "durationMinutes", 300));
        result.put("locationHint", safeGetString(llmResult, "locationHint", "朝阳区"));

        @SuppressWarnings("unchecked")
        Map<String, String> constraints = (Map<String, String>) llmResult.getOrDefault("constraints", new HashMap<>());
        // 确保 constraints 中的值都是 String
        Map<String, String> safeConstraints = new HashMap<>();
        if (constraints != null) {
            constraints.forEach((k, v) -> safeConstraints.put(k, String.valueOf(v)));
        }
        result.put("constraints", safeConstraints);

        Object keywordsObj = llmResult.get("keywords");
        if (keywordsObj instanceof java.util.List) {
            @SuppressWarnings("unchecked")
            java.util.List<String> keywords = (java.util.List<String>) keywordsObj;
            result.put("keywords", keywords.toArray(new String[0]));
        } else {
            result.put("keywords", userInput.replaceAll("[,.，。！!？?]", " ").split("\\s+"));
        }

        if (llmResult.get("summary") != null) {
            result.put("summary", llmResult.get("summary"));
        }

        log.info("LLM 解析成功: groupSize={}, durationMinutes={}, location={}",
                result.get("groupSize"), result.get("durationMinutes"), result.get("locationHint"));
        return result;
    }

    private int safeGetInt(Map<String, Object> map, String key, int defaultValue) {
        Object val = map.get(key);
        if (val instanceof Integer) {
            return (Integer) val;
        }
        if (val instanceof Number) {
            return ((Number) val).intValue();
        }
        return defaultValue;
    }

    private String safeGetString(Map<String, Object> map, String key, String defaultValue) {
        Object val = map.get(key);
        return val != null ? String.valueOf(val) : defaultValue;
    }

    /**
     * 从 LLM 响应中提取 JSON 字符串（兼容带 markdown 代码块标记的响应）
     */
    private String extractJson(String response) {
        if (response == null || response.isBlank()) {
            throw new RuntimeException("LLM 返回空响应");
        }
        String trimmed = response.trim();

        // 处理 ```json ... ``` 包裹的情况
        if (trimmed.startsWith("```")) {
            int start = trimmed.indexOf("\n");
            if (start == -1) {
                start = 3;
            } else {
                start = start + 1;
            }
            int end = trimmed.lastIndexOf("```");
            if (end > start) {
                trimmed = trimmed.substring(start, end).trim();
            } else {
                trimmed = trimmed.substring(start).trim();
            }
        }

        return trimmed;
    }

    // ==================== 正则兜底方案 ====================

    private Map<String, Object> parseByRegex(String userInput, String sceneType) {
        Map<String, Object> result = new HashMap<>();

        result.put("sceneType", sceneType);
        result.put("sceneTypeDesc", SceneType.valueOf(sceneType).getDescription());
        result.put("groupSize", extractGroupSize(userInput, sceneType));
        result.put("durationMinutes", extractDuration(userInput));
        result.put("locationHint", extractLocation(userInput));
        result.put("constraints", extractConstraints(userInput, sceneType));
        result.put("keywords", extractKeywords(userInput));

        return result;
    }

    private int extractGroupSize(String input, String sceneType) {
        if ("FAMILY".equals(sceneType)) {
            return 3;
        }

        Pattern pattern = Pattern.compile("(\\d+)个?人");
        Matcher matcher = pattern.matcher(input);
        if (matcher.find()) {
            return Integer.parseInt(matcher.group(1));
        }

        if (input.contains("朋友") || input.contains("兄弟") || input.contains("闺蜜")) {
            return 4;
        }

        return 4;
    }

    private int extractDuration(String input) {
        Pattern pattern = Pattern.compile("(\\d+)\\s*小时");
        Matcher matcher = pattern.matcher(input);
        if (matcher.find()) {
            return Integer.parseInt(matcher.group(1)) * 60;
        }

        pattern = Pattern.compile("(\\d+)\\s*分钟");
        matcher = pattern.matcher(input);
        if (matcher.find()) {
            return Integer.parseInt(matcher.group(1));
        }

        if (input.contains("半天") || input.contains("一下午") || input.contains("下午")) {
            return 300;
        }

        return 300;
    }

    private String extractLocation(String input) {
        String[] districts = {"朝阳区", "海淀区", "东城区", "西城区", "丰台区", "望京", "三里屯", "国贸"};

        for (String district : districts) {
            if (input.contains(district)) {
                return district;
            }
        }

        if (input.contains("附近") || input.contains("不远") || input.contains("离家近")) {
            return "朝阳区";
        }

        return "朝阳区";
    }

    private Map<String, String> extractConstraints(String input, String sceneType) {
        Map<String, String> constraints = new HashMap<>();

        if ("FAMILY".equals(sceneType)) {
            constraints.put("kidFriendly", "true");
            constraints.put("minAge", "3");
            if (input.contains("减肥") || input.contains("减脂")) {
                constraints.put("diet", "lowCalorie");
            }
            constraints.put("familyActivity", "true");
        } else if ("FRIENDS".equals(sceneType)) {
            constraints.put("groupSize", String.valueOf(extractGroupSize(input, sceneType)));
            constraints.put("mixedGender", "true");
            constraints.put("socialActivity", "true");
        }

        if (input.contains("便宜") || input.contains("实惠")) {
            constraints.put("budget", "economy");
        }

        return constraints;
    }

    private String[] extractKeywords(String input) {
        return input.replaceAll("[,.，。！!？?]", " ").split("\\s+");
    }
}