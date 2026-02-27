package com.llm.nlp.service.integrity.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.llm.nlp.config.VoiceAssistantProperties;
import com.llm.nlp.dto.integrity.VoiceAssistantBindCodeResponse;
import com.llm.nlp.dto.integrity.VoiceAssistantDeviceBindRequest;
import com.llm.nlp.dto.integrity.VoiceAssistantDeviceBindResponse;
import com.llm.nlp.dto.integrity.VoiceAssistantDeviceListResponse;
import com.llm.nlp.dto.integrity.VoiceAssistantDeviceUnbindResponse;
import com.llm.nlp.dto.integrity.VoiceAssistantLoginRequest;
import com.llm.nlp.dto.integrity.VoiceAssistantLoginResponse;
import com.llm.nlp.dto.integrity.VoiceAssistantVoiceCreateRequest;
import com.llm.nlp.dto.integrity.VoiceAssistantVoiceCreateResponse;
import com.llm.nlp.dto.integrity.VoiceAssistantVoiceDeleteResponse;
import com.llm.nlp.dto.integrity.VoiceAssistantVoiceUpdateRequest;
import com.llm.nlp.dto.integrity.VoiceAssistantVoicesResponse;
import com.llm.nlp.dto.integrity.VoiceAssistantModelAddRequest;
import com.llm.nlp.dto.integrity.VoiceAssistantModelsResponse;
import com.llm.nlp.service.integrity.VoiceAssistantService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HashSet;
import java.util.Set;

/**
 * 语音助手平台服务实现
 */
@Slf4j
@Service
public class VoiceAssistantServiceImpl implements VoiceAssistantService {

    @Resource
    private VoiceAssistantProperties properties;

    private final HttpClient httpClient = HttpClient.newBuilder().build();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public VoiceAssistantLoginResponse login(VoiceAssistantLoginRequest request) {
        try {
            String url = properties.getBaseUrl() + properties.getLoginPath();
            String requestBody = objectMapper.writeValueAsString(request);

            HttpRequest httpRequest = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofMillis(properties.getTimeoutMs()))
                    .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                    .POST(HttpRequest.BodyPublishers.ofString(requestBody, StandardCharsets.UTF_8))
                    .build();

            HttpResponse<String> response = httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                log.error("语音助手登录失败: status={}, body={}", response.statusCode(), response.body());
                throw new RuntimeException("语音助手登录失败: status=" + response.statusCode());
            }

            VoiceAssistantLoginResponse loginResponse = objectMapper.readValue(response.body(), VoiceAssistantLoginResponse.class);
            log.info("语音助手登录成功: username={}, token={}", request.getUsername(), 
                    loginResponse.getData() != null ? loginResponse.getData().getToken() : "null");
            return loginResponse;
        } catch (Exception e) {
            log.error("语音助手登录异常: {}", e.getMessage(), e);
            throw new RuntimeException("语音助手登录异常: " + e.getMessage(), e);
        }
    }

    @Override
    public VoiceAssistantBindCodeResponse generateBindCode(String token, String deviceMac) {
        try {
            String url = properties.getBaseUrl() + properties.getGenerateBindCodePath();
            
            // 构建请求体，包含device_mac
            com.fasterxml.jackson.databind.node.ObjectNode requestBody = objectMapper.createObjectNode();
            requestBody.put("device_mac", deviceMac);
            String requestBodyJson = objectMapper.writeValueAsString(requestBody);

            HttpRequest httpRequest = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofMillis(properties.getTimeoutMs()))
                    .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                    .POST(HttpRequest.BodyPublishers.ofString(requestBodyJson, StandardCharsets.UTF_8))
                    .build();

            HttpResponse<String> response = httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                log.error("生成绑定码失败: status={}, body={}", response.statusCode(), response.body());
                throw new RuntimeException("生成绑定码失败: status=" + response.statusCode());
            }

            VoiceAssistantBindCodeResponse bindCodeResponse = objectMapper.readValue(response.body(), VoiceAssistantBindCodeResponse.class);
            log.info("生成绑定码成功: bindCode={}", 
                    bindCodeResponse.getData() != null ? bindCodeResponse.getData().getBindCode() : "null");
            return bindCodeResponse;
        } catch (Exception e) {
            log.error("生成绑定码异常: {}", e.getMessage(), e);
            throw new RuntimeException("生成绑定码异常: " + e.getMessage(), e);
        }
    }

    @Override
    public VoiceAssistantDeviceListResponse getDeviceList(String token, Integer page, Integer limit, String search) {
        try {
            // 构建查询参数
            StringBuilder urlBuilder = new StringBuilder(properties.getBaseUrl() + properties.getDeviceListPath());
            urlBuilder.append("?");
            if (page != null) {
                urlBuilder.append("page=").append(page).append("&");
            }
            if (limit != null) {
                urlBuilder.append("limit=").append(limit).append("&");
            }
            if (search != null && !search.isEmpty()) {
                urlBuilder.append("search=").append(java.net.URLEncoder.encode(search, StandardCharsets.UTF_8));
            }
            String url = urlBuilder.toString();
            // 移除末尾的&或?
            if (url.endsWith("&") || url.endsWith("?")) {
                url = url.substring(0, url.length() - 1);
            }

            HttpRequest httpRequest = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofMillis(properties.getTimeoutMs()))
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                log.error("查询设备列表失败: status={}, body={}", response.statusCode(), response.body());
                throw new RuntimeException("查询设备列表失败: status=" + response.statusCode());
            }

            VoiceAssistantDeviceListResponse deviceListResponse = objectMapper.readValue(response.body(), VoiceAssistantDeviceListResponse.class);
            log.info("查询设备列表成功: 设备数量={}", 
                    deviceListResponse.getData() != null ? deviceListResponse.getData().size() : 0);
            return deviceListResponse;
        } catch (Exception e) {
            log.error("查询设备列表异常: {}", e.getMessage(), e);
            throw new RuntimeException("查询设备列表异常: " + e.getMessage(), e);
        }
    }

    @Override
    public VoiceAssistantDeviceBindResponse bindDevice(String token, VoiceAssistantDeviceBindRequest request) {
        try {
            String url = properties.getBindBaseUrl() + properties.getBindPath();
            
            // 构建请求体，使用snake_case字段名
            com.fasterxml.jackson.databind.node.ObjectNode requestBody = objectMapper.createObjectNode();
            requestBody.put("bind_code", request.getBindCode());
            if (request.getDeviceName() != null && !request.getDeviceName().isEmpty()) {
                requestBody.put("device_name", request.getDeviceName());
            }
            String requestBodyJson = objectMapper.writeValueAsString(requestBody);
            
            log.info("设备绑定请求: url={}, body={}", url, requestBodyJson);

            HttpRequest httpRequest = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofMillis(properties.getTimeoutMs()))
                    .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                    .POST(HttpRequest.BodyPublishers.ofString(requestBodyJson, StandardCharsets.UTF_8))
                    .build();

            HttpResponse<String> response = httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                log.error("设备绑定失败: url={}, status={}, requestBody={}, responseBody={}", 
                        url, response.statusCode(), requestBodyJson, response.body());
                throw new RuntimeException("设备绑定失败: status=" + response.statusCode() + ", response=" + response.body());
            }

            VoiceAssistantDeviceBindResponse bindResponse = objectMapper.readValue(response.body(), VoiceAssistantDeviceBindResponse.class);
            log.info("设备绑定成功: deviceId={}, macAddress={}", 
                    bindResponse.getData() != null ? bindResponse.getData().getDeviceId() : "null",
                    bindResponse.getData() != null ? bindResponse.getData().getMacAddress() : "null");
            return bindResponse;
        } catch (Exception e) {
            log.error("设备绑定异常: {}", e.getMessage(), e);
            throw new RuntimeException("设备绑定异常: " + e.getMessage(), e);
        }
    }

    @Override
    public VoiceAssistantDeviceUnbindResponse unbindDevice(String token, Long deviceId) {
        try {
            // 构建解绑URL，直接拼接路径
            String baseUrl = properties.getBindBaseUrl();
            if (baseUrl == null || baseUrl.isEmpty()) {
                throw new RuntimeException("bindBaseUrl配置为空");
            }
            // 确保baseUrl不以斜杠结尾
            if (baseUrl.endsWith("/")) {
                baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
            }
            // 直接构建路径：/api/devices/{deviceId}/unbind
            String url = baseUrl + "/api/devices/" + deviceId + "/unbind";
            
            log.info("设备解绑请求: url={}, deviceId={}, bindBaseUrl={}", url, deviceId, properties.getBindBaseUrl());

            // 使用POST请求，发送空的请求体
            HttpRequest httpRequest = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofMillis(properties.getTimeoutMs()))
                    .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                    .POST(HttpRequest.BodyPublishers.ofString("{}", StandardCharsets.UTF_8))
                    .build();

            HttpResponse<String> response = httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                log.error("设备解绑失败: url={}, status={}, responseBody={}", 
                        url, response.statusCode(), response.body());
                throw new RuntimeException("设备解绑失败: status=" + response.statusCode() + ", response=" + response.body());
            }

            VoiceAssistantDeviceUnbindResponse unbindResponse = objectMapper.readValue(response.body(), VoiceAssistantDeviceUnbindResponse.class);
            log.info("设备解绑成功: deviceId={}, deviceName={}", 
                    deviceId, unbindResponse.getData() != null ? unbindResponse.getData().getDeviceName() : "null");
            return unbindResponse;
        } catch (Exception e) {
            log.error("设备解绑异常: {}", e.getMessage(), e);
            throw new RuntimeException("设备解绑异常: " + e.getMessage(), e);
        }
    }

    @Override
    public VoiceAssistantVoicesResponse getVoices(String token) {
        try {
            String baseUrl = properties.getBindBaseUrl();
            if (baseUrl == null || baseUrl.isEmpty()) {
                throw new RuntimeException("bindBaseUrl配置为空");
            }
            if (baseUrl.endsWith("/")) {
                baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
            }
            String url = baseUrl + properties.getVoicesPath();

            log.info("获取音色列表请求: url={}", url);

            HttpRequest httpRequest = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofMillis(properties.getTimeoutMs()))
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                log.error("获取音色列表失败: url={}, status={}, responseBody={}",
                        url, response.statusCode(), response.body());
                throw new RuntimeException("获取音色列表失败: status=" + response.statusCode() + ", response=" + response.body());
            }

            VoiceAssistantVoicesResponse result = objectMapper.readValue(response.body(), VoiceAssistantVoicesResponse.class);
            log.info("获取音色列表成功: 音色数量={}", result.getVoiceList() != null ? result.getVoiceList().size() : 0);
            return result;
        } catch (Exception e) {
            log.error("获取音色列表异常: {}", e.getMessage(), e);
            throw new RuntimeException("获取音色列表异常: " + e.getMessage(), e);
        }
    }

    @Override
    public VoiceAssistantVoiceCreateResponse createVoice(String token, VoiceAssistantVoiceCreateRequest request) {
        try {
            String baseUrl = properties.getBindBaseUrl();
            if (baseUrl == null || baseUrl.isEmpty()) {
                throw new RuntimeException("bindBaseUrl配置为空");
            }
            if (baseUrl.endsWith("/")) {
                baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
            }
            String url = baseUrl + properties.getVoicesPath();

            // 构建第三方接口请求体：前端4参数 + 默认值
            var requestBody = objectMapper.createObjectNode();
            requestBody.put("voice_id", request.getVoiceId());
            requestBody.put("voice_name", request.getVoiceName());
            requestBody.put("voice_type", request.getVoiceType());
            requestBody.put("gender", request.getGender());
            requestBody.put("provider", "doubao");
            requestBody.put("language", "zh-CN");
            requestBody.put("is_enabled", true);
            requestBody.put("is_premium", false);

            String requestBodyJson = objectMapper.writeValueAsString(requestBody);
            log.info("音色新增请求: url={}, body={}", url, requestBodyJson);

            HttpRequest httpRequest = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofMillis(properties.getTimeoutMs()))
                    .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                    .POST(HttpRequest.BodyPublishers.ofString(requestBodyJson, StandardCharsets.UTF_8))
                    .build();

            HttpResponse<String> response = httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                String errorMsg = parseThirdPartyErrorMessage(response.body());
                log.error("音色新增失败: url={}, status={}, message={}", url, response.statusCode(), errorMsg);
                throw new RuntimeException(errorMsg);
            }

            VoiceAssistantVoiceCreateResponse createResponse = objectMapper.readValue(response.body(), VoiceAssistantVoiceCreateResponse.class);
            log.info("音色新增成功: voiceId={}, voiceName={}", request.getVoiceId(), request.getVoiceName());
            return createResponse;
        } catch (Exception e) {
            log.error("音色新增异常: {}", e.getMessage(), e);
            throw new RuntimeException("音色新增异常: " + e.getMessage(), e);
        }
    }

    @Override
    public VoiceAssistantVoiceDeleteResponse deleteVoice(String token, Long voiceId) {
        try {
            String baseUrl = properties.getBindBaseUrl();
            if (baseUrl == null || baseUrl.isEmpty()) {
                throw new RuntimeException("bindBaseUrl配置为空");
            }
            if (baseUrl.endsWith("/")) {
                baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
            }
            String url = baseUrl + properties.getVoicesPath() + "/" + voiceId;

            log.info("音色删除请求: url={}, voiceId={}", url, voiceId);

            HttpRequest httpRequest = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofMillis(properties.getTimeoutMs()))
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                    .DELETE()
                    .build();

            HttpResponse<String> response = httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                String errorMsg = parseThirdPartyErrorMessage(response.body());
                log.error("音色删除失败: url={}, status={}, message={}", url, response.statusCode(), errorMsg);
                throw new RuntimeException(errorMsg);
            }

            String body = response.body();
            VoiceAssistantVoiceDeleteResponse result = new VoiceAssistantVoiceDeleteResponse();
            result.setSuccess(true);
            if (body != null && !body.trim().isEmpty()) {
                try {
                    result = objectMapper.readValue(body, VoiceAssistantVoiceDeleteResponse.class);
                } catch (Exception ignored) {
                    // 忽略解析，使用默认成功
                }
            }
            log.info("音色删除成功: voiceId={}", voiceId);
            return result;
        } catch (Exception e) {
            log.error("音色删除异常: {}", e.getMessage(), e);
            throw new RuntimeException("音色删除异常: " + e.getMessage(), e);
        }
    }

    @Override
    public void updateVoice(String token, Long voiceId, VoiceAssistantVoiceUpdateRequest request) {
        try {
            String baseUrl = properties.getBindBaseUrl();
            if (baseUrl == null || baseUrl.isEmpty()) {
                throw new RuntimeException("bindBaseUrl配置为空");
            }
            if (baseUrl.endsWith("/")) {
                baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
            }
            String url = baseUrl + properties.getVoicesPath() + "/" + voiceId;

            var requestBody = objectMapper.createObjectNode();
            requestBody.put("voice_name", request.getVoiceName());
            requestBody.put("voice_type", request.getVoiceType());
            requestBody.put("provider", "doubao");
            requestBody.put("gender", "male");
            requestBody.put("language", "zh-CN");
            requestBody.put("is_enabled", true);
            requestBody.put("is_premium", false);

            String requestBodyJson = objectMapper.writeValueAsString(requestBody);
            log.info("音色修改请求: url={}, voiceId={}, body={}", url, voiceId, requestBodyJson);

            HttpRequest httpRequest = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofMillis(properties.getTimeoutMs()))
                    .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                    .PUT(HttpRequest.BodyPublishers.ofString(requestBodyJson, StandardCharsets.UTF_8))
                    .build();

            HttpResponse<String> response = httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                String errorMsg = parseThirdPartyErrorMessage(response.body());
                log.error("音色修改失败: url={}, status={}, message={}", url, response.statusCode(), errorMsg);
                throw new RuntimeException(errorMsg);
            }

            log.info("音色修改成功: voiceId={}, voiceName={}", voiceId, request.getVoiceName());
        } catch (Exception e) {
            log.error("音色修改异常: {}", e.getMessage(), e);
            throw new RuntimeException("音色修改异常: " + e.getMessage(), e);
        }
    }

    @Override
    public VoiceAssistantModelsResponse getModels(String token) {
        try {
            String baseUrl = properties.getBindBaseUrl();
            if (baseUrl == null || baseUrl.isEmpty()) {
                throw new RuntimeException("bindBaseUrl配置为空");
            }
            if (baseUrl.endsWith("/")) {
                baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
            }
            String url = baseUrl + "/api/models";

            HttpRequest httpRequest = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofMillis(properties.getTimeoutMs()))
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                log.error("获取模型配置失败: url={}, status={}, responseBody={}", url, response.statusCode(), response.body());
                throw new RuntimeException("获取模型配置失败: status=" + response.statusCode());
            }

            return objectMapper.readValue(response.body(), VoiceAssistantModelsResponse.class);
        } catch (Exception e) {
            log.error("获取模型配置异常: {}", e.getMessage(), e);
            throw new RuntimeException("获取模型配置异常: " + e.getMessage(), e);
        }
    }

    @Override
    public void addLlmModel(String token, VoiceAssistantModelAddRequest request) {
        try {
            String baseUrl = properties.getBindBaseUrl();
            if (baseUrl == null || baseUrl.isEmpty()) {
                throw new RuntimeException("bindBaseUrl配置为空");
            }
            if (baseUrl.endsWith("/")) {
                baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
            }
            String url = baseUrl + "/api/models";

            String requestBodyJson = objectMapper.writeValueAsString(request);
            log.info("新增LLM模型请求: url={}, modelId={}", url, request.getId());

            HttpRequest httpRequest = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofMillis(properties.getTimeoutMs()))
                    .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                    .POST(HttpRequest.BodyPublishers.ofString(requestBodyJson, StandardCharsets.UTF_8))
                    .build();

            HttpResponse<String> response = httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                String errorMsg = parseThirdPartyErrorMessage(response.body());
                log.error("新增LLM模型失败: url={}, status={}, message={}", url, response.statusCode(), errorMsg);
                throw new RuntimeException(errorMsg);
            }

            log.info("新增LLM模型成功: modelId={}, modelName={}", request.getId(), request.getDisplayName());
        } catch (Exception e) {
            log.error("新增LLM模型异常: {}", e.getMessage(), e);
            throw new RuntimeException("新增LLM模型异常: " + e.getMessage(), e);
        }
    }

    @Override
    public Set<String> getAgentNamesFromThirdParty(String token) {
        Set<String> names = new HashSet<>();
        try {
            String baseUrl = properties.getBindBaseUrl();
            if (baseUrl == null || baseUrl.isEmpty()) {
                return names;
            }
            if (baseUrl.endsWith("/")) {
                baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
            }
            String url = baseUrl + "/api/agents";

            HttpRequest httpRequest = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofMillis(properties.getTimeoutMs()))
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

            if (response.statusCode() >= 200 && response.statusCode() < 300 && response.body() != null) {
                var root = objectMapper.readTree(response.body());
                var list = root.isArray() ? root : (root.has("data") ? root.get("data") : (root.has("agents") ? root.get("agents") : null));
                if (list != null && list.isArray()) {
                    for (var item : list) {
                        if (item.has("name") && !item.get("name").isNull()) {
                            String name = item.get("name").asText();
                            if (name != null && !name.isBlank()) {
                                names.add(name.trim());
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            log.warn("获取第三方智能体列表失败: {}", e.getMessage());
        }
        return names;
    }

    @Override
    public void pushAgent(String token, java.util.Map<String, Object> requestBody) {
        try {
            String baseUrl = properties.getBindBaseUrl();
            if (baseUrl == null || baseUrl.isEmpty()) {
                throw new RuntimeException("bindBaseUrl配置为空");
            }
            if (baseUrl.endsWith("/")) {
                baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
            }
            String url = baseUrl + "/api/agents";

            String requestBodyJson = objectMapper.writeValueAsString(requestBody);
            log.info("推送智能体到第三方: url={}, name={}", url, requestBody.get("name"));

            HttpRequest httpRequest = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofMillis(properties.getTimeoutMs()))
                    .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                    .POST(HttpRequest.BodyPublishers.ofString(requestBodyJson, StandardCharsets.UTF_8))
                    .build();

            HttpResponse<String> response = httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                String errorMsg = parseThirdPartyErrorMessage(response.body());
                log.error("推送智能体失败: url={}, status={}, message={}", url, response.statusCode(), errorMsg);
                throw new RuntimeException(errorMsg);
            }

            log.info("推送智能体成功: name={}", requestBody.get("name"));
        } catch (Exception e) {
            log.error("推送智能体异常: {}", e.getMessage(), e);
            throw new RuntimeException("推送智能体异常: " + e.getMessage(), e);
        }
    }

    /** 解析第三方接口错误响应中的 message 字段 */
    private String parseThirdPartyErrorMessage(String responseBody) {
        if (responseBody == null || responseBody.isEmpty()) {
            return "未知错误";
        }
        try {
            var node = objectMapper.readTree(responseBody);
            if (node.has("message") && !node.get("message").isNull()) {
                String msg = node.get("message").asText();
                return msg != null && !msg.isEmpty() ? msg : responseBody;
            }
        } catch (Exception ignored) {
            // 解析失败则返回原始内容
        }
        return responseBody;
    }
}

