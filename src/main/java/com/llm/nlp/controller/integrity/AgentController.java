package com.llm.nlp.controller.integrity;

import com.llm.nlp.common.ApiResult;
import com.llm.nlp.dto.integrity.AgentDto;
import com.llm.nlp.entity.integrity.CsAgentVoiceDevice;
import com.llm.nlp.dto.integrity.KnowledgeBaseDto;
import com.llm.nlp.dto.integrity.TemplateDto;
import com.llm.nlp.dto.integrity.AgentUserExperienceDto;
import com.llm.nlp.util.JwtUtil;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import com.llm.nlp.service.integrity.AgentService;
import com.llm.nlp.service.integrity.CsAgentUserExperienceService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/integrity/agent")
public class AgentController {
    
    @Resource
    private AgentService agentService;
    
    @Resource
    private JwtUtil jwtUtil;
    
    @Resource
    private CsAgentUserExperienceService userExperienceService;
    
    @PostMapping
    public ApiResult<Boolean> addAgent(@RequestBody AgentDto agentDto) {
        String errorMsg = agentService.addAgent(agentDto);
        return errorMsg == null ? ApiResult.success(true, "智能体创建成功") : ApiResult.error(errorMsg);
    }
    
    @PutMapping("/{id}")
    public ApiResult<Boolean> updateAgent(@PathVariable Long id, @RequestBody AgentDto agentDto) {
        agentDto.setId(id);
        String errorMsg = agentService.updateAgent(agentDto);
        return errorMsg == null ? ApiResult.success(true, "智能体更新成功") : ApiResult.error(errorMsg);
    }
    
    @DeleteMapping("/{id}")
    public ApiResult<Boolean> deleteAgent(@PathVariable Long id) {
        String errorMsg = agentService.deleteAgent(id);
        return errorMsg == null ? ApiResult.success(true, "智能体删除成功") : ApiResult.error(errorMsg);
    }
    
    @GetMapping("/list")
    public ApiResult<List<AgentDto>> getAllAgents(@RequestParam(required = false) String name) {
        return ApiResult.success(agentService.getAllAgents(name));
    }

    /**
     * 智能体绑定多个分组
     * body 参数： { "agentId":1, "groupIds":[2,3] }
     */
    @PostMapping("/bind")
    public ApiResult<Boolean> bindAgentToGroups(@RequestBody Map<String, Object> bindInfo) {
        Number agentIdNum = (Number) bindInfo.get("agentId");
        @SuppressWarnings("unchecked")
        List<Number> groupIdNums = (List<Number>) bindInfo.get("groupIds");

        if (agentIdNum == null) {
            return ApiResult.error("智能体ID不能为空");
        }
        if (groupIdNums == null || groupIdNums.isEmpty()) {
            return ApiResult.error("分组ID列表不能为空");
        }

        Long agentId = agentIdNum.longValue();
        List<Long> groupIds = groupIdNums.stream()
                .map(Number::longValue)
                .collect(Collectors.toList());

        String errorMsg = agentService.bindAgentToGroups(agentId, groupIds);
        return errorMsg == null ? ApiResult.success(true, "绑定成功") : ApiResult.error(errorMsg);
    }

    /**
     * 智能体绑定/解绑单个知识库
     * body 参数： { "agentId":1, "knowledgeId":2, "bind":true }
     */
    @PostMapping("/knowledge")
    public ApiResult<Boolean> operateKnowledge(@RequestBody Map<String, Object> body) {
        Number agentIdNum = (Number) body.get("agentId");
        Number knowledgeIdNum = (Number) body.get("knowledgeId");
        Boolean bindFlag = (Boolean) body.get("bind"); // true=绑定，false=解绑
        if (agentIdNum == null || knowledgeIdNum == null || bindFlag == null) {
            return ApiResult.error("请求参数错误");
        }
        Long agentId = agentIdNum.longValue();
        Long knowledgeId = knowledgeIdNum.longValue();
        String err = agentService.updateAgentKnowledge(agentId, knowledgeId, bindFlag);
        return err == null ? ApiResult.success(true, bindFlag ? "绑定成功" : "解绑成功") : ApiResult.error(err);
    }

    /**
     * 根据智能体查询知识库列表
     */
    @GetMapping("/{agentId}/knowledge-bases")
    public ApiResult<List<KnowledgeBaseDto>> listKnowledgesByAgent(@PathVariable Long agentId) {
        List<KnowledgeBaseDto> list = agentService.getKnowledgeBasesByAgent(agentId);
        return ApiResult.success(list);
    }

    /**
     * 智能体绑定/解绑单个模板
     * body 参数： { "agentId":1, "templateId":2, "bind":true }
     */
    @PostMapping("/template")
    public ApiResult<Boolean> operateTemplate(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        Number agentIdNum = (Number) body.get("agentId");
        Number templateIdNum = (Number) body.get("templateId");
        Boolean bindFlag = (Boolean) body.get("bind"); // true=绑定，false=解绑
        if (agentIdNum == null || templateIdNum == null || bindFlag == null) {
            return ApiResult.error("请求参数错误");
        }
        Long agentId = agentIdNum.longValue();
        Long templateId = templateIdNum.longValue();
        Integer createdBy = getUserIdFromToken(request);
        String err = agentService.updateAgentTemplate(agentId, templateId, bindFlag, createdBy);
        return err == null ? ApiResult.success(true, bindFlag ? "绑定成功" : "解绑成功") : ApiResult.error(err);
    }

    /**
     * 智能体批量绑定模板
     * body 参数： { "agentId":1, "templateIds":[2,3] }
     * 注意：templateIds 可以为空或null，表示解除所有模板绑定
     */
    @PostMapping("/templates/bind")
    public ApiResult<Boolean> bindAgentToTemplates(@RequestBody Map<String, Object> bindInfo, HttpServletRequest request) {
        Number agentIdNum = (Number) bindInfo.get("agentId");
        @SuppressWarnings("unchecked")
        List<Number> templateIdNums = (List<Number>) bindInfo.get("templateIds");

        if (agentIdNum == null) {
            return ApiResult.error("智能体ID不能为空");
        }

        Long agentId = agentIdNum.longValue();
        List<Long> templateIds = null;
        
        // 处理模板ID列表，允许为空
        if (templateIdNums != null && !templateIdNums.isEmpty()) {
            templateIds = templateIdNums.stream()
                    .map(Number::longValue)
                    .collect(Collectors.toList());
        }

        Integer createdBy = getUserIdFromToken(request);
        String errorMsg = agentService.bindAgentToTemplates(agentId, templateIds, createdBy);
        
        String successMsg = (templateIds == null || templateIds.isEmpty()) ? "解除绑定成功" : "绑定成功";
        return errorMsg == null ? ApiResult.success(true, successMsg) : ApiResult.error(errorMsg);
    }

    /**
     * 根据智能体查询模板列表
     */
    @GetMapping("/{agentId}/templates")
    public ApiResult<List<TemplateDto>> listTemplatesByAgent(@PathVariable Long agentId) {
        List<TemplateDto> list = agentService.getTemplatesByAgent(agentId);
        return ApiResult.success(list);
    }

    /**
     * 获取智能体进阶版配置
     */
    @GetMapping("/{agentId}/pro")
    public ApiResult<AgentUserExperienceDto> getUserExperience(@PathVariable Long agentId) {
        AgentUserExperienceDto config = userExperienceService.getByAgentId(agentId);
        return ApiResult.success(config);
    }

    /**
     * 根据智能体ID查询绑定的语音设备和音色
     */
    @GetMapping("/{agentId}/voice-device")
    public ApiResult<CsAgentVoiceDevice> getAgentVoiceDevice(@PathVariable Long agentId) {
        CsAgentVoiceDevice binding = agentService.getAgentVoiceDevice(agentId);
        return ApiResult.success(binding);
    }

    /**
     * 智能体绑定/解绑语音设备和音色
     * body 参数： { "agentId":1, "deviceId":"xxx", "deviceName":"设备名称", "voiceId":"yyy", "voiceName":"音色名称" }
     * deviceId、voiceId 可单独或同时传递；二者都为空/null 时表示解绑
     */
    @PostMapping("/voice-device")
    public ApiResult<Boolean> bindAgentVoiceDevice(@RequestBody Map<String, Object> body) {
        Number agentIdNum = (Number) body.get("agentId");
        if (agentIdNum == null) {
            return ApiResult.error("智能体ID不能为空");
        }
        Long agentId = agentIdNum.longValue();
        String deviceId = body.get("deviceId") != null ? body.get("deviceId").toString() : null;
        String deviceName = body.get("deviceName") != null ? body.get("deviceName").toString() : null;
        String voiceId = body.get("voiceId") != null ? body.get("voiceId").toString() : null;
        String voiceName = body.get("voiceName") != null ? body.get("voiceName").toString() : null;

        String errorMsg = agentService.bindAgentVoiceDevice(agentId, deviceId, deviceName, voiceId, voiceName);
        if (errorMsg != null) {
            return ApiResult.error(errorMsg);
        }
        boolean unbind = (deviceId == null || deviceId.isBlank()) && (voiceId == null || voiceId.isBlank());
        return ApiResult.success(true, unbind ? "解绑成功" : "绑定成功");
    }

    /**
     * 保存或更新智能体进阶版配置
     * body 参数： { "agentId":1, "quickCommands":"[{\"name\":\"问候\",\"command\":\"你好\"}]" }
     */
    @PostMapping("/pro")
    public ApiResult<Boolean> saveOrUpdateUserExperience(@RequestBody Map<String, Object> body, HttpServletRequest request) {
        Number agentIdNum = (Number) body.get("agentId");
        String quickCommands = (String) body.get("quickCommands");
        
        if (agentIdNum == null) {
            return ApiResult.error("智能体ID不能为空");
        }
        
        Long agentId = agentIdNum.longValue();
        Integer createdBy = getUserIdFromToken(request);
        String errorMsg = userExperienceService.saveOrUpdate(agentId, quickCommands, createdBy);
        
        return errorMsg == null ? ApiResult.success(true, "保存成功") : ApiResult.error(errorMsg);
    }

    private Integer getUserIdFromToken(HttpServletRequest request) {
        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            Claims claims = jwtUtil.getClaimsFromToken(token);
            Object uid = claims.get("userId");
            if (uid != null) {
                return Integer.parseInt(uid.toString());
            }
        }
        return null;
    }

}