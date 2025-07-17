package com.llm.nlp.controller.integrity;

import com.llm.nlp.common.ApiResult;
import com.llm.nlp.dto.integrity.AgentDto;
import com.llm.nlp.service.integrity.AgentService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/integrity/agent")
public class AgentController {
    
    @Resource
    private AgentService agentService;
    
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
} 