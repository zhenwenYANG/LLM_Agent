package com.llm.nlp.controller.integrity;

import com.llm.nlp.common.ApiResult;
import com.llm.nlp.config.VoiceAssistantProperties;
import com.llm.nlp.dto.integrity.VoiceAssistantBindCodeResponse;
import com.llm.nlp.dto.integrity.VoiceAssistantDeviceBindRequest;
import com.llm.nlp.dto.integrity.VoiceAssistantDeviceBindResponse;
import com.llm.nlp.dto.integrity.VoiceAssistantDeviceListData;
import com.llm.nlp.dto.integrity.VoiceAssistantDeviceListResponse;
import com.llm.nlp.dto.integrity.VoiceAssistantDeviceUnbindResponse;
import com.llm.nlp.dto.integrity.VoiceAssistantVoiceCreateRequest;
import com.llm.nlp.dto.integrity.VoiceAssistantVoiceUpdateRequest;
import com.llm.nlp.dto.integrity.VoiceAssistantVoiceCreateResponse;
import com.llm.nlp.dto.integrity.VoiceAssistantVoicesResponse;
import com.llm.nlp.dto.integrity.VoiceAssistantLoginRequest;
import com.llm.nlp.service.integrity.VoiceAssistantService;
import com.llm.nlp.mapper.integrity.CsAgentVoiceDeviceMapper;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

/**
 * 语音助手平台接口
 */
@RestController
@RequestMapping("/api/integrity/voice-assistant")
public class VoiceAssistantController {

    @Resource
    private VoiceAssistantService voiceAssistantService;

    @Resource
    private VoiceAssistantProperties properties;

    @Resource
    private CsAgentVoiceDeviceMapper csAgentVoiceDeviceMapper;

    /**
     * 生成绑定码
     */
    @PostMapping("/bind-code/generate")
    public ApiResult<VoiceAssistantBindCodeResponse.Data> generateBindCode(@RequestBody java.util.Map<String, String> request) {
        try {
            String deviceMac = request.get("device_mac");
            if (deviceMac == null || deviceMac.isEmpty()) {
                return ApiResult.error("缺少device_mac参数");
            }
            
            // 先调用登录接口获取token
            VoiceAssistantLoginRequest loginRequest = new VoiceAssistantLoginRequest();
            loginRequest.setUsername(properties.getUsername());
            loginRequest.setPassword(properties.getPassword());
            
            var loginResponse = voiceAssistantService.login(loginRequest);
            if (loginResponse == null || loginResponse.getData() == null || loginResponse.getData().getToken() == null) {
                return ApiResult.error("登录失败，无法获取token");
            }
            
            String token = loginResponse.getData().getToken();
            
            // 先查询mac地址是否已经被使用过
            VoiceAssistantDeviceListResponse deviceListResponse = voiceAssistantService.getDeviceList(token, 1, 100, deviceMac);
            if (deviceListResponse.getData() != null && !deviceListResponse.getData().isEmpty()) {
                // 检查是否有匹配的mac地址
                boolean macExists = deviceListResponse.getData().stream()
                        .anyMatch(device -> deviceMac.equalsIgnoreCase(device.getMacAddress()));
                if (macExists) {
                    return ApiResult.error("该MAC地址已被使用，无法生成绑定码");
                }
            }
            
            // 使用token调用生成绑定码接口
            VoiceAssistantBindCodeResponse response = voiceAssistantService.generateBindCode(token, deviceMac);
            // 只返回data部分，不嵌套整个响应对象
            return ApiResult.success(response.getData(), "绑定码生成成功");
        } catch (Exception e) {
            return ApiResult.error("生成绑定码失败: " + e.getMessage());
        }
    }

    /**
     * 查询设备列表
     */
    @GetMapping("/devices")
    public ApiResult<java.util.List<VoiceAssistantDeviceListResponse.Device>> getDeviceList(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "10") Integer limit,
            @RequestParam(required = false) String mac) {
        try {
            // 先调用登录接口获取token
            VoiceAssistantLoginRequest loginRequest = new VoiceAssistantLoginRequest();
            loginRequest.setUsername(properties.getUsername());
            loginRequest.setPassword(properties.getPassword());
            
            var loginResponse = voiceAssistantService.login(loginRequest);
            if (loginResponse == null || loginResponse.getData() == null || loginResponse.getData().getToken() == null) {
                return ApiResult.error("登录失败，无法获取token");
            }
            
            String token = loginResponse.getData().getToken();
            
            // 使用token调用查询设备列表接口
            VoiceAssistantDeviceListResponse response = voiceAssistantService.getDeviceList(token, page, limit, mac);
            // 只返回设备列表数组，不要pagination
            return ApiResult.success(response.getData(), "查询成功");
        } catch (Exception e) {
            return ApiResult.error("查询设备列表失败: " + e.getMessage());
        }
    }

    /**
     * 绑定设备
     */
    @PostMapping("/devices/bind")
    public ApiResult<VoiceAssistantDeviceBindResponse.Data> bindDevice(@RequestBody VoiceAssistantDeviceBindRequest request) {
        try {
            if (request.getBindCode() == null || request.getBindCode().isEmpty()) {
                return ApiResult.error("缺少bind_code参数");
            }
            
            // 先调用登录接口获取token
            VoiceAssistantLoginRequest loginRequest = new VoiceAssistantLoginRequest();
            loginRequest.setUsername(properties.getUsername());
            loginRequest.setPassword(properties.getPassword());
            
            var loginResponse = voiceAssistantService.login(loginRequest);
            if (loginResponse == null || loginResponse.getData() == null || loginResponse.getData().getToken() == null) {
                return ApiResult.error("登录失败，无法获取token");
            }
            
            String token = loginResponse.getData().getToken();
            
            // 使用token调用绑定设备接口
            VoiceAssistantDeviceBindResponse response = voiceAssistantService.bindDevice(token, request);
            // 只返回data部分，不嵌套整个响应对象
            return ApiResult.success(response.getData(), "设备绑定成功");
        } catch (Exception e) {
            return ApiResult.error("设备绑定失败: " + e.getMessage());
        }
    }

    /**
     * 解绑设备
     */
    @PostMapping("/devices/{deviceId}/unbind")
    public ApiResult<VoiceAssistantDeviceUnbindResponse.Data> unbindDevice(@PathVariable Long deviceId) {
        try {
            // 判断是否被智能体绑定
            int boundCount = csAgentVoiceDeviceMapper.countByDeviceId(String.valueOf(deviceId));
            if (boundCount > 0) {
                return ApiResult.error("该设备已被智能体绑定，请先解除智能体绑定后再解绑设备");
            }

            // 先调用登录接口获取token
            VoiceAssistantLoginRequest loginRequest = new VoiceAssistantLoginRequest();
            loginRequest.setUsername(properties.getUsername());
            loginRequest.setPassword(properties.getPassword());
            
            var loginResponse = voiceAssistantService.login(loginRequest);
            if (loginResponse == null || loginResponse.getData() == null || loginResponse.getData().getToken() == null) {
                return ApiResult.error("登录失败，无法获取token");
            }
            
            String token = loginResponse.getData().getToken();
            
            // 使用token调用解绑设备接口
            VoiceAssistantDeviceUnbindResponse response = voiceAssistantService.unbindDevice(token, deviceId);
            // 只返回data部分，不嵌套整个响应对象
            return ApiResult.success(response.getData(), "设备解绑成功");
        } catch (Exception e) {
            return ApiResult.error("设备解绑失败: " + e.getMessage());
        }
    }

    /**
     * 获取第三方音色列表（封装 http://36.134.37.53:8800/api/voices，需先登录获取token）
     */
    @GetMapping("/voices")
    public ApiResult<java.util.List<VoiceAssistantVoicesResponse.Voice>> getVoices() {
        try {
            // 先调用登录接口获取token
            VoiceAssistantLoginRequest loginRequest = new VoiceAssistantLoginRequest();
            loginRequest.setUsername(properties.getUsername());
            loginRequest.setPassword(properties.getPassword());

            var loginResponse = voiceAssistantService.login(loginRequest);
            if (loginResponse == null || loginResponse.getData() == null || loginResponse.getData().getToken() == null) {
                return ApiResult.error("登录失败，无法获取token");
            }

            String token = loginResponse.getData().getToken();

            // 使用token调用音色列表接口
            VoiceAssistantVoicesResponse response = voiceAssistantService.getVoices(token);
            var voiceList = response.getVoiceList();
            return ApiResult.success(voiceList != null ? voiceList : java.util.Collections.emptyList(), "查询成功");
        } catch (Exception e) {
            return ApiResult.error("获取音色列表失败: " + e.getMessage());
        }
    }

    /**
     * 新增音色（封装 http://36.134.37.53:8800/api/voices POST，需先登录获取token）
     * 前端只需传 voice_id、voice_name、voice_type、gender，其余默认
     */
    @PostMapping("/voices")
    public ApiResult<VoiceAssistantVoiceCreateResponse> createVoice(@RequestBody VoiceAssistantVoiceCreateRequest request) {
        try {
            if (request.getVoiceId() == null || request.getVoiceId().isEmpty()) {
                return ApiResult.error("缺少voice_id参数");
            }
            if (request.getVoiceName() == null || request.getVoiceName().isEmpty()) {
                return ApiResult.error("缺少voice_name参数");
            }
            if (request.getVoiceType() == null || request.getVoiceType().isEmpty()) {
                return ApiResult.error("缺少voice_type参数");
            }
            if (request.getGender() == null || request.getGender().isEmpty()) {
                return ApiResult.error("缺少gender参数");
            }

            VoiceAssistantLoginRequest loginRequest = new VoiceAssistantLoginRequest();
            loginRequest.setUsername(properties.getUsername());
            loginRequest.setPassword(properties.getPassword());

            var loginResponse = voiceAssistantService.login(loginRequest);
            if (loginResponse == null || loginResponse.getData() == null || loginResponse.getData().getToken() == null) {
                return ApiResult.error("登录失败，无法获取token");
            }

            String token = loginResponse.getData().getToken();

            VoiceAssistantVoiceCreateResponse response = voiceAssistantService.createVoice(token, request);
            return ApiResult.success(response, "音色新增成功");
        } catch (Exception e) {
            return ApiResult.error("音色新增失败: " + e.getMessage());
        }
    }

    /**
     * 修改音色（封装 PUT http://36.134.37.53:8800/api/voices/{id}，需先登录获取token）
     * 前端只传 voice_name、voice_type
     */
    @PutMapping("/voices/{voiceId}")
    public ApiResult<Void> updateVoice(@PathVariable Long voiceId, @RequestBody VoiceAssistantVoiceUpdateRequest request) {
        try {
            if (request.getVoiceName() == null || request.getVoiceName().isEmpty()) {
                return ApiResult.error("缺少voice_name参数");
            }
            if (request.getVoiceType() == null || request.getVoiceType().isEmpty()) {
                return ApiResult.error("缺少voice_type参数");
            }

            VoiceAssistantLoginRequest loginRequest = new VoiceAssistantLoginRequest();
            loginRequest.setUsername(properties.getUsername());
            loginRequest.setPassword(properties.getPassword());

            var loginResponse = voiceAssistantService.login(loginRequest);
            if (loginResponse == null || loginResponse.getData() == null || loginResponse.getData().getToken() == null) {
                return ApiResult.error("登录失败，无法获取token");
            }

            String token = loginResponse.getData().getToken();

            voiceAssistantService.updateVoice(token, voiceId, request);
            return ApiResult.success(null, "音色更新成功");
        } catch (Exception e) {
            return ApiResult.error("音色修改失败: " + e.getMessage());
        }
    }

    /**
     * 删除音色（封装 DELETE http://36.134.37.53:8800/api/voices/{id}，需先登录获取token）
     */
    @DeleteMapping("/voices/{voiceId}")
    public ApiResult<Void> deleteVoice(@PathVariable Long voiceId) {
        try {
            // 判断是否被智能体绑定
            int boundCount = csAgentVoiceDeviceMapper.countByVoiceId(String.valueOf(voiceId));
            if (boundCount > 0) {
                return ApiResult.error("该音色已被智能体绑定，请先解除智能体绑定后再删除音色");
            }

            VoiceAssistantLoginRequest loginRequest = new VoiceAssistantLoginRequest();
            loginRequest.setUsername(properties.getUsername());
            loginRequest.setPassword(properties.getPassword());

            var loginResponse = voiceAssistantService.login(loginRequest);
            if (loginResponse == null || loginResponse.getData() == null || loginResponse.getData().getToken() == null) {
                return ApiResult.error("登录失败，无法获取token");
            }

            String token = loginResponse.getData().getToken();

            voiceAssistantService.deleteVoice(token, voiceId);
            return ApiResult.success(null, "音色删除成功");
        } catch (Exception e) {
            return ApiResult.error("音色删除失败: " + e.getMessage());
        }
    }
}

