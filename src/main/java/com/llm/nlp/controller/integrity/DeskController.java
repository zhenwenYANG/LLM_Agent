package com.llm.nlp.controller.integrity;

import com.llm.nlp.common.ApiResult;
import com.llm.nlp.dto.integrity.AgentDto;
import com.llm.nlp.service.integrity.AgentService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/integrity/desk")
public class DeskController {
    
    @Resource
    private AgentService agentService;
    
    /**
     * 根据用户ID查询智能体列表
     * 逻辑：用户绑定分组 -> 分组绑定智能体
     * 注意：分组绑定不限时，需要查出所有智能体列表
     */
    @GetMapping("/agents")
    public ApiResult<List<AgentDto>> getAgentsByUser(@RequestParam Long userId) {
        if (userId == null) {
            return ApiResult.error("用户ID不能为空");
        }
        
        List<AgentDto> agents = agentService.getAgentsByUserId(userId);
        return ApiResult.success(agents, "查询成功");
    }
} 