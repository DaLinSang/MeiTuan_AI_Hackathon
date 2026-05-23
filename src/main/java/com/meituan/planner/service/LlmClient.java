package com.meituan.planner.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.meituan.planner.config.LlmConfig;
import com.meituan.planner.model.dto.LlmChatRequest;
import com.meituan.planner.model.dto.LlmChatResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.Collections;
import java.util.List;

@Service
public class LlmClient {

    private static final Logger log = LoggerFactory.getLogger(LlmClient.class);

    private final LlmConfig config;
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    public LlmClient(LlmConfig config, RestTemplate restTemplate, ObjectMapper objectMapper) {
        this.config = config;
        this.restTemplate = restTemplate;
        this.objectMapper = objectMapper;
    }

    /**
     * 调用 LLM Chat API（OpenAI 兼容格式）
     *
     * @param systemPrompt 系统提示词
     * @param userMessage  用户消息
     * @return LLM 返回的文本内容
     */
    public String chat(String systemPrompt, String userMessage) {
        LlmChatRequest request = new LlmChatRequest();
        request.setModel(config.getModel());
        request.setMessages(List.of(
                new LlmChatRequest.Message("system", systemPrompt),
                new LlmChatRequest.Message("user", userMessage)
        ));
        request.setTemperature(0.3);
        request.setMaxTokens(2048);
        request.setStream(false);

        return callWithRetry(request);
    }

    /**
     * 调用 LLM Chat API，支持自定义参数
     */
    public String chat(String systemPrompt, String userMessage, double temperature, int maxTokens) {
        LlmChatRequest request = new LlmChatRequest();
        request.setModel(config.getModel());
        request.setMessages(List.of(
                new LlmChatRequest.Message("system", systemPrompt),
                new LlmChatRequest.Message("user", userMessage)
        ));
        request.setTemperature(temperature);
        request.setMaxTokens(maxTokens);
        request.setStream(false);

        return callWithRetry(request);
    }

    /**
     * 带重试的 API 调用
     */
    private String callWithRetry(LlmChatRequest request) {
        int maxRetry = config.getMaxRetry();
        Exception lastException = null;

        for (int attempt = 0; attempt <= maxRetry; attempt++) {
            try {
                return doCall(request);
            } catch (RestClientException e) {
                lastException = e;
                log.warn("LLM API 调用失败 (attempt {}/{}): {}", attempt + 1, maxRetry + 1, e.getMessage());

                if (isRateLimitError(e) && attempt < maxRetry) {
                    long waitMs = (long) Math.pow(2, attempt) * 1000;
                    log.info("速率限制，等待 {} ms 后重试...", waitMs);
                    try {
                        Thread.sleep(waitMs);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
            }
        }

        throw new RuntimeException("LLM API 调用失败，已重试 " + maxRetry + " 次: " +
                (lastException != null ? lastException.getMessage() : "unknown"), lastException);
    }

    /**
     * 实际执行 API 调用
     */
    private String doCall(LlmChatRequest request) {
        String url = config.getBaseUrl() + config.getApiPath();

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("Authorization", "Bearer " + config.getApiKey());
        headers.setAccept(Collections.singletonList(MediaType.APPLICATION_JSON));

        HttpEntity<LlmChatRequest> entity = new HttpEntity<>(request, headers);

        if (log.isDebugEnabled()) {
            try {
                log.debug("LLM API 请求: {}", objectMapper.writeValueAsString(request));
            } catch (JsonProcessingException e) {
                log.debug("序列化请求失败: {}", e.getMessage());
            }
        }

        long start = System.currentTimeMillis();
        ResponseEntity<LlmChatResponse> response = restTemplate.exchange(
                url, HttpMethod.POST, entity, LlmChatResponse.class);
        long elapsed = System.currentTimeMillis() - start;

        LlmChatResponse body = response.getBody();
        if (body == null || body.getChoices() == null || body.getChoices().isEmpty()) {
            throw new RuntimeException("LLM API 返回空响应");
        }

        String content = body.getChoices().get(0).getMessage().getContent();

        if (body.getUsage() != null) {
            log.info("LLM API 调用成功, 耗时: {}ms, tokens: prompt={}, completion={}, total={}",
                    elapsed,
                    body.getUsage().getPromptTokens(),
                    body.getUsage().getCompletionTokens(),
                    body.getUsage().getTotalTokens());
        } else {
            log.info("LLM API 调用成功, 耗时: {}ms", elapsed);
        }

        return content;
    }

    private boolean isRateLimitError(Exception e) {
        String msg = e.getMessage();
        return msg != null && (msg.contains("429") || msg.contains("Rate Limit") || msg.contains("Too Many Requests"));
    }
}