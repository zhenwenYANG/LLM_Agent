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
     * 绑定智能体和分组的关系
     * @param bindInfo 绑定信息，包含：
     *                 type: 绑定类型（1：智能体绑定多个分组，2：分组绑定多个智能体）
     *                 agentIds: 智能体ID列表
     *                 groupIds: 分组ID列表
     * @return 绑定结果
     */
    @PostMapping("/bind")
    public ApiResult<Boolean> bindAgentsAndGroups(@RequestBody Map<String, Object> bindInfo) {
        Integer type = (Integer) bindInfo.get("type");
        if (type == null || (type != 1 && type != 2)) {
            return ApiResult.error("绑定类型必须为1（智能体绑定分组）或2（分组绑定智能体）");
        }

        // 新增字段 status (0: 不限制, 1: 有限制)，仅在 type = 2 时生效
        Integer status = (Integer) bindInfo.get("status");

        @SuppressWarnings("unchecked")
        List<Number> agentIds = (List<Number>) bindInfo.get("agentIds");
        @SuppressWarnings("unchecked")
        List<Number> groupIds = (List<Number>) bindInfo.get("groupIds");

        // 转换为Long类型
        List<Long> agentIdList = agentIds == null ? null : agentIds.stream()
            .map(Number::longValue)
            .collect(Collectors.toList());
        List<Long> groupIdList = groupIds == null ? null : groupIds.stream()
            .map(Number::longValue)
            .collect(Collectors.toList());

        if (type == 2 && status != null && status == 0) {
            // 当 status = 0 且 type = 2 时，查询所有智能体ID 进行绑定
            List<Long> allAgentIds = agentService.getAllAgents(null).stream()
                    .map(AgentDto::getId)
                    .collect(Collectors.toList());
            if (allAgentIds.isEmpty()) {
                return ApiResult.error("暂无可用智能体可绑定");
            }
            agentIdList = allAgentIds;
        }

        if (type == 1) {  // 智能体绑定多个分组
            if (agentIdList == null || agentIdList.size() != 1) {
                return ApiResult.error("智能体绑定分组时，必须指定一个智能体ID");
            }
            if (groupIdList == null || groupIdList.isEmpty()) {
                return ApiResult.error("智能体绑定分组时，分组ID列表不能为空");
            }
        } else {  // 分组绑定多个智能体
            if (groupIdList == null || groupIdList.size() != 1) {
                return ApiResult.error("分组绑定智能体时，必须指定一个分组ID");
            }
            // 只有当 status != 0 时才校验 agentIdList 非空
            if ((status == null || status == 1) && (agentIdList == null || agentIdList.isEmpty())) {
                return ApiResult.error("分组绑定智能体时，智能体ID列表不能为空");
            }
        }

        String errorMsg = agentService.bindAgentsAndGroups(type, agentIdList, groupIdList);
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