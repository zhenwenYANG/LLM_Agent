package com.llm.nlp.controller.integrity;

import com.llm.nlp.common.ApiResult;
import com.llm.nlp.dto.integrity.AgentDto;
import com.llm.nlp.dto.integrity.KnowledgeBaseDto;
import com.llm.nlp.service.integrity.AgentService;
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

}