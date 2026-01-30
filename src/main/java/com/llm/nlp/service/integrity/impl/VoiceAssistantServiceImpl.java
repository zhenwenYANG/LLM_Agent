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
}

