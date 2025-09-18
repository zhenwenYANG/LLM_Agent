package com.llm.nlp.service.integrity.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.llm.nlp.entity.integrity.CsConfig;
import com.llm.nlp.entity.integrity.Provider;
import com.llm.nlp.service.integrity.CsConfigService;
import com.llm.nlp.service.integrity.GeneralModelService;
import com.llm.nlp.service.integrity.ProviderService;
import jakarta.annotation.Resource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestTemplate;

/**
 * 通用大模型服务实现。
 */
@Service
public class GeneralModelServiceImpl implements GeneralModelService {

    @Resource
    private CsConfigService csConfigService;

    @Resource
    private ProviderService providerService;

    private final RestTemplate restTemplate = new RestTemplate();

    private final ObjectMapper mapper = new ObjectMapper();

    @Override
    public String handleTask(String taskType, String text, String targetLang) {
        if (!StringUtils.hasText(taskType) || !StringUtils.hasText(text)) {
            throw new IllegalArgumentException("type 和 text 不能为空");
        }

        // 1. 读取全局配置，确定默认模型和服务商
        CsConfig csConfig = csConfigService.getConfig();
        if (csConfig == null || !StringUtils.hasText(csConfig.getConfig())) {
            throw new RuntimeException("未找到全局大模型配置(cs_config)");
        }
        String model;
        Long providerId;
        try {
            JsonNode root = mapper.readTree(csConfig.getConfig());
            model = root.path("defaultGeneralModel").asText(null);
            providerId = root.path("defaultGeneralProvider").isNumber() ? root.path("defaultGeneralProvider").asLong() : null;
        } catch (Exception e) {
            throw new RuntimeException("解析cs_config.config失败", e);
        }

        if (!StringUtils.hasText(model) || providerId == null) {
            throw new RuntimeException("默认模型或提供商未配置");
        }

        // 2. 特殊处理chat类型：若taskType为chat且targetLang为空，可继续

        // 3. 获取服务商信息
        Provider provider = providerService.getProviderById(providerId);
        if (provider == null) {
            throw new RuntimeException("未找到id=" + providerId + " 的服务商");
        }
        if (!StringUtils.hasText(provider.getApiHost()) || !StringUtils.hasText(provider.getApiKey())) {
            throw new RuntimeException("服务商 apiHost 或 apiKey 未配置");
        }

        String providerType = provider.getType();
        if (!StringUtils.hasText(providerType)) {
            providerType = "OpenAI"; // 默认为 OpenAI 兼容
        }

        switch (providerType.toLowerCase()) {
            case "openai":
            case "openai-response":
                return callOpenAiCompatible(model, provider, taskType, text, targetLang);
            case "azure openai":
                return callAzureOpenAi(model, provider, taskType, text, targetLang);
            case "gemini":
                return callGemini(model, provider, taskType, text, targetLang);
            case "anthropic":
                return callAnthropic(model, provider, taskType, text, targetLang);
            default:
                throw new RuntimeException("暂不支持的服务商类型: " + providerType);
        }
    }

    /* -------------------- OpenAI 兼容 -------------------- */
    private String callOpenAiCompatible(String model, Provider provider, String taskType, String text, String targetLang) {
        ObjectNode payload = mapper.createObjectNode();
        payload.put("model", model);
        ArrayNode messages = payload.putArray("messages");

        // system message
        ObjectNode sysMsg = mapper.createObjectNode();
        sysMsg.put("role", "system");
        if ("summary".equalsIgnoreCase(taskType)) {
            sysMsg.put("content", "你必须将输入文本压缩到原文30%长度。严禁直接复制原句。保持所有换行符和符号位置不变。用更简洁的词汇重新表达相同含义。");
        } else if ("translate".equalsIgnoreCase(taskType)) {
            String lang = StringUtils.hasText(targetLang) ? targetLang : "zh";
            sysMsg.put("content", "You are a helpful assistant good at translating texts. Translate everything the user sends into " + lang + " while keeping EXACTLY the same format as the input: preserve all line breaks, spacing, and bullet points ·/-/* in their original positions. Only return the translated text.");
        } else if ("chat".equalsIgnoreCase(taskType)) {
            sysMsg.put("content", "You are a helpful assistant");
        } else if ("evaluation".equalsIgnoreCase(taskType)) {
            sysMsg.put("content", "你是一个专业的对话质量评估专家。请根据提供的评估维度，对用户输入和模型回复的对话质量进行评估。你必须严格按照指定的评估维度进行打分，每个维度给出0-5分的评分，其中0分最差，5分最好。最终必须输出JSON格式的评分结果，格式为：[{\"dimensionId\": 维度ID, \"score\": 分数}, ...]。除了JSON结果外，不要输出任何其他内容。");
        } else {
            throw new IllegalArgumentException("不支持的type: " + taskType);
        }
        messages.add(sysMsg);

        // user message
        ObjectNode userMsg = mapper.createObjectNode();
        userMsg.put("role", "user");
        userMsg.put("content", text);
        messages.add(userMsg);

        payload.put("temperature", 0.7);
        // Explicitly set non-streaming mode
        payload.put("stream", false);
        // For DashScope(Qwen) compatible-mode, non-streaming calls must disable thinking
        String apiHostLower = provider.getApiHost() == null ? "" : provider.getApiHost().toLowerCase();
        if (apiHostLower.contains("dashscope")) {
            payload.put("enable_thinking", false);
        }

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("Authorization", "Bearer " + provider.getApiKey());

        String url = buildOpenAiUrl(provider.getApiHost());
        return postAndParseOpenAi(url, headers, payload);
    }

    private String buildOpenAiUrl(String apiHost) {
        String host = apiHost;
        if (!host.startsWith("http")) {
            host = "https://" + host;
        }
        if (host.endsWith("/")) {
            host = host.substring(0, host.length() - 1);
        }
        return host + "/v1/chat/completions";
    }

    private String postAndParseOpenAi(String url, HttpHeaders headers, ObjectNode payload) {
        HttpEntity<String> entity = new HttpEntity<>(payload.toString(), headers);
        JsonNode resp;
        try {
            resp = restTemplate.postForObject(url, entity, JsonNode.class);
        } catch (Exception e) {
            throw new RuntimeException("调用大模型接口失败", e);
        }
        if (resp == null) {
            throw new RuntimeException("大模型接口返回为空");
        }
        JsonNode choices = resp.path("choices");
        if (!choices.isArray() || choices.isEmpty()) {
            throw new RuntimeException("无法解析大模型返回结果: " + resp.toString());
        }
        return choices.get(0).path("message").path("content").asText();
    }

    /* -------------------- Azure OpenAI -------------------- */
    private String callAzureOpenAi(String deploymentId, Provider provider, String taskType, String text, String targetLang) {
        // Azure 使用 deploymentId 作为 model
        ObjectNode payload = mapper.createObjectNode();
        payload.put("messages", (JsonNode) null); // placeholder, will set later with array
        ArrayNode messages = mapper.createArrayNode();
        payload.set("messages", messages);
        payload.put("temperature", 0.7);

        // system/user messages 与 OpenAI 兼容
        ObjectNode sysMsg = mapper.createObjectNode();
        sysMsg.put("role", "system");
        if ("summary".equalsIgnoreCase(taskType)) {
            sysMsg.put("content", "你必须将输入文本压缩到原文30%长度。严禁直接复制原句。保持所有换行符和符号位置不变。用更简洁的词汇重新表达相同含义。");
        } else if ("translate".equalsIgnoreCase(taskType)) {
            String lang = StringUtils.hasText(targetLang) ? targetLang : "zh";
            sysMsg.put("content", "You are a helpful assistant good at translating texts. Translate everything the user sends into " + lang + " while keeping EXACTLY the same format as the input: preserve all line breaks, spacing, and bullet points ·/-/* in their original positions. Only return the translated text.");
        } else if ("evaluation".equalsIgnoreCase(taskType)) {
            sysMsg.put("content", "你是一个专业的对话质量评估专家。请根据提供的评估维度，对用户输入和模型回复的对话质量进行评估。你必须严格按照指定的评估维度进行打分，每个维度给出0-5分的评分，其中0分最差，5分最好。最终必须输出JSON格式的评分结果，格式为：[{\"dimensionId\": 维度ID, \"score\": 分数}, ...]。除了JSON结果外，不要输出任何其他内容。");
        }
        messages.add(sysMsg);
        ObjectNode userMsg = mapper.createObjectNode();
        userMsg.put("role", "user");
        userMsg.put("content", text);
        messages.add(userMsg);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("api-key", provider.getApiKey());

        String apiVersion = "2023-07-01-preview"; // 可根据需要调整或从 provider.extraConfig 中读取
        String host = provider.getApiHost();
        if (!host.startsWith("http")) {
            host = "https://" + host;
        }
        if (host.endsWith("/")) {
            host = host.substring(0, host.length() - 1);
        }
        String url = host + "/openai/deployments/" + deploymentId + "/chat/completions?api-version=" + apiVersion;
        return postAndParseOpenAi(url, headers, payload);
    }

    /* -------------------- Gemini -------------------- */
    private String callGemini(String model, Provider provider, String taskType, String text, String targetLang) {
        ObjectNode payload = mapper.createObjectNode();
        ArrayNode contents = mapper.createArrayNode();
        ObjectNode contentObj = mapper.createObjectNode();
        ArrayNode parts = mapper.createArrayNode();
        ObjectNode part = mapper.createObjectNode();
        part.put("text", buildGeminiPrompt(taskType, text, targetLang));
        parts.add(part);
        contentObj.set("parts", parts);
        contents.add(contentObj);
        payload.set("contents", contents);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        String host = provider.getApiHost();
        if (!host.startsWith("http")) {
            host = "https://" + host;
        }
        if (host.endsWith("/")) {
            host = host.substring(0, host.length() - 1);
        }
        String url = host + "/v1beta/models/" + model + ":generateContent?key=" + provider.getApiKey();

        HttpEntity<String> entity = new HttpEntity<>(payload.toString(), headers);
        JsonNode resp;
        try {
            resp = restTemplate.postForObject(url, entity, JsonNode.class);
        } catch (Exception e) {
            throw new RuntimeException("调用Gemini接口失败", e);
        }
        if (resp == null) {
            throw new RuntimeException("Gemini接口返回为空");
        }
        JsonNode candidates = resp.path("candidates");
        if (!candidates.isArray() || candidates.isEmpty()) {
            throw new RuntimeException("无法解析Gemini返回: " + resp.toString());
        }
        return candidates.get(0).path("content").path("parts").get(0).path("text").asText();
    }

    private String buildGeminiPrompt(String taskType, String text, String targetLang) {
        if ("summary".equalsIgnoreCase(taskType)) {
            return "压缩以下文字至原长度30%。保持所有换行和符号位置。禁止复制原句，必须改写。\n" + text;
        } else if ("translate".equalsIgnoreCase(taskType)) {
            String lang = StringUtils.hasText(targetLang) ? targetLang : "zh";
            return "Translate the following text into " + lang + " while keeping EXACTLY the same format: preserve all line breaks, spacing, and bullet points ·/-/* in their original positions.\n" + text;
        } else if ("evaluation".equalsIgnoreCase(taskType)) {
            return "你是一个专业的对话质量评估专家。请根据提供的评估维度，对用户输入和模型回复的对话质量进行评估。你必须严格按照指定的评估维度进行打分，每个维度给出0-5分的评分，其中0分最差，5分最好。最终必须输出JSON格式的评分结果，格式为：[{\"dimensionId\": 维度ID, \"score\": 分数}, ...]。除了JSON结果外，不要输出任何其他内容。\n" + text;
        }
        throw new IllegalArgumentException("不支持的type: " + taskType);
    }

    /* -------------------- Anthropic -------------------- */
    private String callAnthropic(String model, Provider provider, String taskType, String text, String targetLang) {
        ObjectNode payload = mapper.createObjectNode();
        payload.put("model", model);
        payload.put("max_tokens", 1024);
        ArrayNode messages = mapper.createArrayNode();
        ObjectNode userMessage = mapper.createObjectNode();
        userMessage.put("role", "user");
        if ("summary".equalsIgnoreCase(taskType)) {
            userMessage.put("content", "压缩以下文字至原长度30%。保持所有换行和符号位置。禁止复制原句，必须改写。\n" + text);
        } else if ("translate".equalsIgnoreCase(taskType)) {
            String lang = StringUtils.hasText(targetLang) ? targetLang : "zh";
            userMessage.put("content", "Translate the following text into " + lang + " while keeping EXACTLY the same format: preserve all line breaks, spacing, and bullet points ·/-/* in their original positions.\n" + text);
        } else if ("evaluation".equalsIgnoreCase(taskType)) {
            userMessage.put("content", "你是一个专业的对话质量评估专家。请根据提供的评估维度，对用户输入和模型回复的对话质量进行评估。你必须严格按照指定的评估维度进行打分，每个维度给出0-5分的评分，其中0分最差，5分最好。最终必须输出JSON格式的评分结果，格式为：[{\"dimensionId\": 维度ID, \"score\": 分数}, ...]。除了JSON结果外，不要输出任何其他内容。\n" + text);
        }
        messages.add(userMessage);
        payload.set("messages", messages);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("x-api-key", provider.getApiKey());
        headers.set("anthropic-version", "2023-06-01");

        String host = provider.getApiHost();
        if (!host.startsWith("http")) {
            host = "https://" + host;
        }
        if (host.endsWith("/")) {
            host = host.substring(0, host.length() - 1);
        }
        String url = host + "/v1/messages";

        HttpEntity<String> entity = new HttpEntity<>(payload.toString(), headers);
        JsonNode resp;
        try {
            resp = restTemplate.postForObject(url, entity, JsonNode.class);
        } catch (Exception e) {
            throw new RuntimeException("调用Anthropic接口失败", e);
        }
        if (resp == null) {
            throw new RuntimeException("Anthropic接口返回为空");
        }
        JsonNode contentArr = resp.path("content");
        if (!contentArr.isArray() || contentArr.isEmpty()) {
            throw new RuntimeException("无法解析Anthropic返回: " + resp.toString());
        }
        return contentArr.get(0).path("text").asText();
    }

}