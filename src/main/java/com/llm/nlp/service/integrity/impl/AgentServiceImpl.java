package com.llm.nlp.service.integrity.impl;

import com.llm.nlp.dto.integrity.AgentDto;
import com.llm.nlp.dto.integrity.KnowledgeBaseDto;
import com.llm.nlp.entity.integrity.AgentGroup;
import com.llm.nlp.entity.integrity.CsAgent;
import com.llm.nlp.mapper.integrity.*;
import com.llm.nlp.service.integrity.AgentService;
import jakarta.annotation.Resource;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class AgentServiceImpl implements AgentService {

    @Resource
    private CsAgentMapper csAgentMapper;

    @Resource
    private AgentGroupMapper agentGroupMapper;

    @Resource
    private GroupMapper groupMapper;

    @Resource
    private AgentKnowledgeMapper agentKnowledgeMapper;

    @Resource
    private CsKnowledgeBaseMapper knowledgeBaseMapper;

    @Override
    @Transactional
    public String addAgent(AgentDto agentDto) {
        if (agentDto == null || agentDto.getName() == null) {
            return "智能体名称不能为空";
        }

        // 检查名称是否已存在
        if (csAgentMapper.checkNameExists(agentDto.getName(), null) > 0) {
            return "智能体名称已存在";
        }

        CsAgent agent = new CsAgent();
        BeanUtils.copyProperties(agentDto, agent);
        agent.setCreateTime(LocalDateTime.now());
        agent.setUpdateTime(LocalDateTime.now());
        return csAgentMapper.insert(agent) > 0 ? null : "创建失败";
    }

    @Override
    @Transactional
    public String updateAgent(AgentDto agentDto) {
        if (agentDto == null || agentDto.getId() == null || agentDto.getName() == null) {
            return "智能体ID和名称不能为空";
        }

        // 检查是否存在
        CsAgent existingAgent = csAgentMapper.selectById(agentDto.getId());
        if (existingAgent == null) {
            return "智能体不存在";
        }

        // 检查名称是否已存在（排除自身）
        if (csAgentMapper.checkNameExists(agentDto.getName(), agentDto.getId()) > 0) {
            return "智能体名称已存在";
        }

        CsAgent agent = new CsAgent();
        BeanUtils.copyProperties(agentDto, agent);
        agent.setUpdateTime(LocalDateTime.now());
        return csAgentMapper.update(agent) > 0 ? null : "更新失败";
    }

    @Override
    @Transactional
    public String deleteAgent(Long id) {
        // 先删除绑定关系
        agentGroupMapper.deleteByAgentId(id);
        // 再删除智能体
        int affected = csAgentMapper.deleteById(id);
        if (affected == 0) {
            return "智能体不存在或删除失败";
        }
        return null;
    }

    @Override
    public List<AgentDto> getAllAgents(String name) {
        return csAgentMapper.selectAll(name)
                .stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public String bindAgentsAndGroups(Integer type, List<Long> agentIds, List<Long> groupIds) {
        if (type == 1) {  // 智能体绑定多个分组
            Long agentId = agentIds.get(0);
            // 验证智能体是否存在
            if (csAgentMapper.selectById(agentId) == null) {
                return "智能体ID " + agentId + " 不存在";
            }

            // 验证分组是否都存在
            for (Long groupId : groupIds) {
                if (groupMapper.selectById(groupId) == null) {
                    return "分组ID " + groupId + " 不存在";
                }
            }

            try {
                // 删除该智能体的所有分组关联
                agentGroupMapper.deleteByAgentId(agentId);

                // 批量创建新的关联关系
                List<AgentGroup> agentGroups = groupIds.stream()
                        .map(groupId -> {
                            AgentGroup ag = new AgentGroup();
                            ag.setAgentId(agentId);
                            ag.setGroupId(groupId);
                            return ag;
                        })
                        .collect(Collectors.toList());
                agentGroupMapper.batchInsert(agentGroups);

                return null;
            } catch (Exception e) {
                // log.error("绑定智能体和分组关系时发生错误", e); // Original code had this line commented out
                return "绑定关系时发生错误：" + e.getMessage();
            }
        } else {  // 分组绑定多个智能体
            Long groupId = groupIds.get(0);
            // 验证分组是否存在
            if (groupMapper.selectById(groupId) == null) {
                return "分组ID " + groupId + " 不存在";
            }

            // 验证智能体是否都存在
            for (Long agentId : agentIds) {
                if (csAgentMapper.selectById(agentId) == null) {
                    return "智能体ID " + agentId + " 不存在";
                }
            }

            try {
                // 删除该分组的所有智能体关联
                agentGroupMapper.deleteByGroupId(groupId);

                // 批量创建新的关联关系
                List<AgentGroup> agentGroups = agentIds.stream()
                        .map(agentId -> {
                            AgentGroup ag = new AgentGroup();
                            ag.setAgentId(agentId);
                            ag.setGroupId(groupId);
                            return ag;
                        })
                        .collect(Collectors.toList());
                agentGroupMapper.batchInsert(agentGroups);

                return null;
            } catch (Exception e) {
                // log.error("绑定智能体和分组关系时发生错误", e); // Original code had this line commented out
                return "绑定关系时发生错误：" + e.getMessage();
            }
        }
    }

    @Override
    @Transactional
    public String updateAgentKnowledge(Long agentId, Long knowledgeId, boolean bind) {
        if (agentId == null || knowledgeId == null) {
            return "智能体ID和知识库ID不能为空";
        }
        // 智能体存在校验
        if (csAgentMapper.selectById(agentId) == null) {
            return "智能体不存在";
        }
        // 知识库存在校验
        if (knowledgeBaseMapper.selectByIds(List.of(knowledgeId)).isEmpty()) {
            return "知识库不存在";
        }
        if (bind) {
            // 绑定：若已存在，则不重复插入
            if (agentKnowledgeMapper.countRelation(agentId, knowledgeId) > 0) {
                return "已绑定，无需重复操作";
            }
            int rows = agentKnowledgeMapper.insertOne(agentId, knowledgeId);
            return rows > 0 ? null : "绑定失败";
        } else {
            // 解绑
            int rows = agentKnowledgeMapper.deleteRelation(agentId, knowledgeId);
            return rows > 0 ? null : "解绑失败或已不存在关系";
        }
    }

    @Override
    public List<KnowledgeBaseDto> getKnowledgeBasesByAgent(Long agentId) {
        if (agentId == null) {
            return List.of();
        }
        List<Long> ids = agentKnowledgeMapper.selectKnowledgeIdsByAgentId(agentId);
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        return knowledgeBaseMapper.selectByIds(ids);
    }

    private AgentDto convertToDto(CsAgent agent) {
        if (agent == null) {
            return null;
        }
        AgentDto dto = new AgentDto();
        dto.setId(agent.getId());
        dto.setName(agent.getName());
        dto.setDescription(agent.getDescription());
        dto.setPrompt(agent.getPrompt());
        dto.setImageUrl(agent.getImageUrl());

        // 获取智能体绑定的分组信息
        List<Long> groupIds = agentGroupMapper.selectGroupIdsByAgentId(agent.getId());
        if (groupIds != null && !groupIds.isEmpty()) {
            List<AgentDto.GroupInfo> groups = groupMapper.selectByIds(groupIds)
                    .stream()
                    .map(group -> new AgentDto.GroupInfo(group.getId(), group.getGroupName()))
                    .collect(Collectors.toList());
            dto.setGroups(groups);
        }

        return dto;
    }
} 