package com.yuno.aichat.llm;

import com.yuno.aichat.common.JsonUtil;
import com.yuno.aichat.common.StringUtil;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestTemplate;

import javax.annotation.PostConstruct;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class DeepSeekClient {
    private final DeepSeekProperties properties;
    private RestTemplate restTemplate;
    private RestTemplate longTimeoutTemplate;

    public DeepSeekClient(DeepSeekProperties properties) {
        this.properties = properties;
    }

    @PostConstruct
    public void init() {
        int timeout = properties.getTimeoutMs() == null ? 60000 : properties.getTimeoutMs();
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(timeout);
        factory.setReadTimeout(timeout);
        this.restTemplate = new RestTemplate(factory);

        // Long timeout for file generation and full-content summaries.
        int longTimeout = properties.getLongTimeoutMs() == null ? 600000 : properties.getLongTimeoutMs();
        SimpleClientHttpRequestFactory longFactory = new SimpleClientHttpRequestFactory();
        longFactory.setConnectTimeout(30000);
        longFactory.setReadTimeout(longTimeout);
        this.longTimeoutTemplate = new RestTemplate(longFactory);

        System.out.println("DeepSeek配置检查：baseUrl=" + properties.getBaseUrl()
                + ", chatPath=" + properties.getChatPath()
                + ", defaultModel=" + properties.getDefaultModel()
                + ", apiKeyConfigured=" + StringUtil.isNotBlank(properties.getApiKey()));
    }

    public LlmResult chat(String modelKey, List<LlmMessage> messages) {
        DeepSeekProperties.ModelConfig modelConfig = properties.findModel(modelKey);
        int maxTokens = modelConfig.getMaxTokens() == null ? 800 : modelConfig.getMaxTokens();
        return chatInternal(modelKey, messages, maxTokens, restTemplate);
    }

    /** File generation call — larger maxTokens, longer timeout */
    public LlmResult chatForFileGeneration(String modelKey, List<LlmMessage> messages, int maxTokens) {
        return chatInternal(modelKey, messages, maxTokens, longTimeoutTemplate);
    }

    private LlmResult chatInternal(String modelKey, List<LlmMessage> messages, int maxTokens,
                                    RestTemplate template) {
        LlmResult result = new LlmResult();
        result.setProviderKey("deepseek");
        String selectedModelKey = StringUtil.isBlank(modelKey) ? properties.getDefaultModel() : modelKey;
        DeepSeekProperties.ModelConfig modelConfig = properties.findModel(selectedModelKey);
        String modelName = StringUtil.isBlank(modelConfig.getModel()) ? "deepseek-v4-flash" : modelConfig.getModel();
        result.setModelKey(StringUtil.isBlank(selectedModelKey) ? modelName : selectedModelKey);
        result.setModelName(modelName);
        result.setRequestChars(countChars(messages));

        if (StringUtil.isBlank(properties.getApiKey())) {
            result.setStatus("fail");
            result.setErrorMessage("DeepSeek API Key 未配置");
            result.setReply("我这边还没配置好，等会儿再试。");
            result.setResponseChars(StringUtil.length(result.getReply()));
            return result;
        }

        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(properties.getApiKey());

            Map<String, Object> body = new HashMap<String, Object>();
            body.put("model", modelName);
            body.put("messages", toMessageMaps(messages));
            body.put("max_tokens", maxTokens);
            body.put("temperature", modelConfig.getTemperature() == null ? 0.75D : modelConfig.getTemperature());
            body.put("stream", false);

            ResponseEntity<Map> response = template.postForEntity(
                    requestUrl(), new HttpEntity<Map<String, Object>>(body, headers), Map.class);
            Map respBody = response.getBody();

            String reply = parseReply(respBody);
            result.setFinishReason(parseFinishReason(respBody));
            result.setCompletionTokens(parseCompletionTokens(respBody));

            if (StringUtil.isBlank(reply)) {
                result.setStatus("fail");
                result.setErrorMessage("DeepSeek 返回空内容，响应摘要=" + StringUtil.limit(JsonUtil.toJson(respBody), 300));
                result.setReply("我刚才没组织好语言，你再问我一遍。");
            } else {
                result.setStatus("success");
                result.setReply(reply);
            }
        } catch (HttpStatusCodeException e) {
            result.setStatus("fail");
            result.setErrorMessage("HTTP " + e.getStatusCode().value() + " " + StringUtil.limit(e.getResponseBodyAsString(), 300));
            System.err.println("DeepSeek HTTP调用失败：status=" + e.getStatusCode().value()
                    + ", response=" + StringUtil.limit(e.getResponseBodyAsString(), 500));
            result.setReply("我这边脑子短路了一下，等会儿再试。");
        } catch (Exception e) {
            result.setStatus("fail");
            result.setErrorMessage(StringUtil.limit(e.getMessage(), 300));
            System.err.println("DeepSeek调用异常：" + e.getMessage());
            e.printStackTrace();
            result.setReply("我这边脑子短路了一下，等会儿再试。");
        }
        result.setResponseChars(StringUtil.length(result.getReply()));
        return result;
    }

    private String requestUrl() {
        String baseUrl = StringUtil.trimToEmpty(properties.getBaseUrl());
        String chatPath = StringUtil.trimToEmpty(properties.getChatPath());
        if (baseUrl.endsWith("/") && chatPath.startsWith("/")) {
            return baseUrl.substring(0, baseUrl.length() - 1) + chatPath;
        }
        if (!baseUrl.endsWith("/") && !chatPath.startsWith("/")) {
            return baseUrl + "/" + chatPath;
        }
        return baseUrl + chatPath;
    }

    private List<Map<String, String>> toMessageMaps(List<LlmMessage> messages) {
        List<Map<String, String>> list = new ArrayList<Map<String, String>>();
        if (messages == null) return list;
        for (LlmMessage message : messages) {
            Map<String, String> item = new HashMap<String, String>();
            item.put("role", message.getRole());
            item.put("content", message.getContent());
            list.add(item);
        }
        return list;
    }

    private String parseReply(Map body) {
        Map message = firstMessage(body);
        if (message == null) return "";
        Object content = message.get("content");
        return content == null ? "" : String.valueOf(content).trim();
    }

    private String parseFinishReason(Map body) {
        Object choicesObj = body != null ? body.get("choices") : null;
        if (choicesObj instanceof List && !((List) choicesObj).isEmpty()) {
            Object first = ((List) choicesObj).get(0);
            if (first instanceof Map) {
                Object reason = ((Map) first).get("finish_reason");
                return reason == null ? null : String.valueOf(reason);
            }
        }
        return null;
    }

    private Integer parseCompletionTokens(Map body) {
        if (body == null) return null;
        Object usage = body.get("usage");
        if (usage instanceof Map) {
            Object tokens = ((Map) usage).get("completion_tokens");
            if (tokens instanceof Number) return ((Number) tokens).intValue();
        }
        return null;
    }

    private Map firstMessage(Map body) {
        if (body == null) return null;
        Object choicesObj = body.get("choices");
        if (!(choicesObj instanceof List) || ((List) choicesObj).isEmpty()) return null;
        Object first = ((List) choicesObj).get(0);
        if (!(first instanceof Map)) return null;
        Object message = ((Map) first).get("message");
        return message instanceof Map ? (Map) message : null;
    }

    private int countChars(List<LlmMessage> messages) {
        int total = 0;
        if (messages == null) return 0;
        for (LlmMessage message : messages) {
            total += StringUtil.length(message.getContent());
        }
        return total;
    }
}
