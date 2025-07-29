package com.llm.nlp.controller.integrity;

import com.llm.nlp.common.ApiResult;
import com.llm.nlp.service.integrity.CsAgentMcpConfigService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/integrity/agent/mcp")
public class CsAgentMcpConfigController {

    @Resource
    private CsAgentMcpConfigService service;

    /**
     * 绑定智能体与MCP
     */
    @PostMapping("/bind")
    public ApiResult<Boolean> bind(@RequestBody Map<String, Object> body) {
        Object agentIdObj = body.get("agentId");
        Object mcpIdObj = body.get("mcpId");
        if (agentIdObj == null || mcpIdObj == null) {
            return ApiResult.error("agentId 和 mcpId 均不能为空");
        }
        Long agentId = Long.valueOf(agentIdObj.toString());
        String mcpId = mcpIdObj.toString();
        service.bind(agentId, mcpId);
        return ApiResult.success(true, "绑定成功");
    }

    /**
     * 解绑智能体与MCP
     */
    @DeleteMapping("/unbind")
    public ApiResult<Boolean> unbind(@RequestBody Map<String, Object> body) {
        Object agentIdObj = body.get("agentId");
        Object mcpIdObj = body.get("mcpId");
        if (agentIdObj == null || mcpIdObj == null) {
            return ApiResult.error("agentId 和 mcpId 均不能为空");
        }
        Long agentId = Long.valueOf(agentIdObj.toString());
        String mcpId = mcpIdObj.toString();
        service.unbind(agentId, mcpId);
        return ApiResult.success(true, "解绑成功");
    }

    /**
     * 查询智能体绑定的MCP列表
     */
    @GetMapping("/{agentId}/list")
    public ApiResult<List<String>> list(@PathVariable Long agentId) {
        return ApiResult.success(service.getMcpIdsByAgentId(agentId));
    }
} 