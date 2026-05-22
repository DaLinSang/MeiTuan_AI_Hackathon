package com.meituan.planner.service;

import com.meituan.planner.model.enums.SceneType;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class NlpParserService {

    public Map<String, Object> parse(String userInput, String sceneType) {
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