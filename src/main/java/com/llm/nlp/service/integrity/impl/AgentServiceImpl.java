package com.llm.nlp.service.integrity.impl;

import com.llm.nlp.dto.integrity.AgentDto;
import com.llm.nlp.dto.integrity.KnowledgeBaseDto;
import com.llm.nlp.dto.integrity.TemplateDto;
import com.llm.nlp.entity.integrity.AgentGroup;
import com.llm.nlp.entity.integrity.CsAgent;
import com.llm.nlp.entity.integrity.CsAgentVoiceDevice;
import com.llm.nlp.mapper.integrity.*;
import com.llm.nlp.service.integrity.AgentService;
import jakarta.annotation.Resource;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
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

    @Resource
    private UserGroupMapper userGroupMapper;

    @Resource
    private AgentTemplateMapper agentTemplateMapper;

    @Resource
    private CsTemplateMapper csTemplateMapper;

    @Resource
    private CsAgentVoiceDeviceMapper csAgentVoiceDeviceMapper;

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
        // 如果前端没有传递isVisible，默认设置为显示(0)
        if (agent.getIsVisible() == null) {
            agent.setIsVisible(0);
        }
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
    public String bindAgentToGroups(Long agentId, List<Long> groupIds) {
        // 验证智能体是否存在
        if (agentId == null || csAgentMapper.selectById(agentId) == null) {
            return "智能体ID " + agentId + " 不存在";
        }

        // 验证分组是否都存在
        if (groupIds == null || groupIds.isEmpty()) {
            return "分组ID列表不能为空";
        }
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
            return "绑定关系时发生错误：" + e.getMessage();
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
        dto.setIsVisible(agent.getIsVisible());

        // 获取智能体绑定的分组信息
        List<Long> groupIds = agentGroupMapper.selectGroupIdsByAgentId(agent.getId());
        if (groupIds != null && !groupIds.isEmpty()) {
            List<AgentDto.GroupInfo> groups = groupMapper.selectByIds(groupIds)
                    .stream()
                    .map(group -> new AgentDto.GroupInfo(group.getId(), group.getGroupName()))
                    .collect(Collectors.toList());
            dto.setGroups(groups);
        }

        // 获取智能体绑定的模板信息
        List<TemplateDto> templates = getTemplatesByAgent(agent.getId());
        dto.setTemplates(templates);

        return dto;
    }

    @Override
    public List<AgentDto> getAgentsByUserId(Long userId) {
        if (userId == null) {
            return List.of();
        }

        // 1. 查询用户绑定的分组ID列表
        List<Long> groupIds = userGroupMapper.selectGroupIdsByUserId(userId);
        if (groupIds == null || groupIds.isEmpty()) {
            return List.of();
        }

        // 2. 查询分组详情
        List<com.llm.nlp.entity.integrity.Group> groups = groupMapper.selectByIds(groupIds);
        if (groups == null || groups.isEmpty()) {
            return List.of();
        }

        Set<Long> agentIds = new HashSet<>();

        // 3. 遍历分组，根据分组状态获取智能体ID
        for (com.llm.nlp.entity.integrity.Group group : groups) {
            if (group.getStatus() != null && group.getStatus() == 0) {
                // status=0 表示不限，获取所有智能体
                List<CsAgent> allAgents = csAgentMapper.selectAll(null);
                for (CsAgent agent : allAgents) {
                    agentIds.add(agent.getId());
                }
            } else {
                // status=1 表示按指定智能体绑定，查询该分组绑定的智能体ID
                List<Long> groupAgentIds = agentGroupMapper.selectAgentIdsByGroupId(group.getId());
                if (groupAgentIds != null) {
                    agentIds.addAll(groupAgentIds);
                }
            }
        }

        // 4. 去重后查询智能体详情
        if (agentIds.isEmpty()) {
            return List.of();
        }

        List<Long> agentIdList = new ArrayList<>(agentIds);
        List<CsAgent> agents = csAgentMapper.selectByIds(agentIdList);
        
        return agents.stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    @Override
    public List<TemplateDto> getTemplatesByAgent(Long agentId) {
        if (agentId == null) {
            return List.of();
        }
        List<Long> templateIds = agentTemplateMapper.selectTemplateIdsByAgentId(agentId);
        if (templateIds == null || templateIds.isEmpty()) {
            return List.of();
        }
        return csTemplateMapper.selectByIds(templateIds);
    }

    @Override
    @Transactional
    public String updateAgentTemplate(Long agentId, Long templateId, boolean bind, Integer createdBy) {
        if (agentId == null || templateId == null) {
            return "智能体ID和模板ID不能为空";
        }
        // 智能体存在校验
        if (csAgentMapper.selectById(agentId) == null) {
            return "智能体不存在";
        }
        // 模板存在校验
        if (csTemplateMapper.selectById(templateId) == null) {
            return "模板不存在";
        }
        if (bind) {
            // 绑定：若已存在，则不重复插入
            if (agentTemplateMapper.countRelation(agentId, templateId) > 0) {
                return "已绑定，无需重复操作";
            }
            int rows = agentTemplateMapper.insertOne(agentId, templateId, createdBy);
            return rows > 0 ? null : "绑定失败";
        } else {
            // 解绑
            int rows = agentTemplateMapper.deleteRelation(agentId, templateId);
            return rows > 0 ? null : "解绑失败或已不存在关系";
        }
    }

    @Override
    @Transactional
    public String bindAgentToTemplates(Long agentId, List<Long> templateIds, Integer createdBy) {
        // 验证智能体是否存在
        if (agentId == null || csAgentMapper.selectById(agentId) == null) {
            return "智能体ID " + agentId + " 不存在";
        }

        // 如果模板ID列表不为空，验证模板是否都存在
        if (templateIds != null && !templateIds.isEmpty()) {
            for (Long templateId : templateIds) {
                if (csTemplateMapper.selectById(templateId) == null) {
                    return "模板ID " + templateId + " 不存在";
                }
            }
        }

        try {
            // 删除该智能体的所有模板关联
            agentTemplateMapper.deleteByAgentId(agentId);

            // 如果模板ID列表不为空，则批量创建新的关联关系
            if (templateIds != null && !templateIds.isEmpty()) {
                List<com.llm.nlp.entity.integrity.AgentTemplate> agentTemplates = templateIds.stream()
                        .map(templateId -> {
                            com.llm.nlp.entity.integrity.AgentTemplate at = new com.llm.nlp.entity.integrity.AgentTemplate();
                            at.setAgentId(agentId);
                            at.setTemplateId(templateId);
                            at.setCreatedBy(createdBy);
                            return at;
                        })
                        .collect(Collectors.toList());
                agentTemplateMapper.batchInsert(agentTemplates);
            }

            return null;
        } catch (Exception e) {
            return "操作模板关系时发生错误：" + e.getMessage();
        }
    }

    @Override
    @Transactional
    public String bindAgentVoiceDevices(Long agentId, List<String> deviceIds, List<String> deviceNames, String voiceId, String voiceName) {
        if (agentId == null) {
            return "智能体ID不能为空";
        }
        if (csAgentMapper.selectById(agentId) == null) {
            return "智能体不存在";
        }

        List<String> ids = parseDeviceIds(deviceIds);
        String v = (voiceId != null && !voiceId.isBlank()) ? voiceId.trim() : null;
        String vn = (voiceName != null && !voiceName.isBlank()) ? voiceName.trim() : null;

        // deviceIds 为空且 voiceId 为空 -> 解绑全部
        if (ids.isEmpty() && v == null) {
            csAgentVoiceDeviceMapper.deleteByAgentId(agentId);
            return null;
        }

        // deviceIds 有值但 voiceId 为空 -> 仅解绑这些设备
        if (!ids.isEmpty() && v == null) {
            for (String d : ids) {
                csAgentVoiceDeviceMapper.deleteByAgentIdAndDeviceId(agentId, d);
            }
            return null;
        }

        // 绑定/更新设备（ids 有值且 v 有值）
        List<String> names = parseDeviceNames(deviceNames, ids.size());
        for (int i = 0; i < ids.size(); i++) {
            String d = ids.get(i);
            String dn = i < names.size() ? names.get(i) : null;

            CsAgentVoiceDevice deviceBinding = csAgentVoiceDeviceMapper.selectByDeviceId(d);
            if (deviceBinding != null && !deviceBinding.getAgentId().equals(agentId)) {
                return "设备 " + d + " 已被其他智能体绑定";
            }

            CsAgentVoiceDevice existing = csAgentVoiceDeviceMapper.selectByAgentIdAndDeviceId(agentId, d);
            if (existing != null) {
                existing.setDeviceName(dn);
                existing.setVoiceId(v);
                existing.setVoiceName(vn);
                csAgentVoiceDeviceMapper.update(existing);
            } else {
                CsAgentVoiceDevice entity = new CsAgentVoiceDevice();
                entity.setAgentId(agentId);
                entity.setDeviceId(d);
                entity.setDeviceName(dn);
                entity.setVoiceId(v);
                entity.setVoiceName(vn);
                csAgentVoiceDeviceMapper.insert(entity);
            }
        }
        return null;
    }

    private List<String> parseDeviceIds(Object deviceIds) {
        if (deviceIds == null) {
            return List.of();
        }
        if (deviceIds instanceof List<?> list) {
            return list.stream()
                    .filter(Objects::nonNull)
                    .map(o -> o.toString().trim())
                    .filter(s -> !s.isBlank())
                    .distinct()
                    .toList();
        }
        String s = deviceIds.toString().trim();
        return s.isBlank() ? List.of() : List.of(s);
    }

    private List<String> parseDeviceNames(List<String> deviceNames, int size) {
        if (deviceNames == null || deviceNames.isEmpty()) {
            return List.of();
        }
        return deviceNames.stream()
                .filter(Objects::nonNull)
                .map(s -> s.trim())
                .limit(size)
                .toList();
    }

    @Override
    public List<CsAgentVoiceDevice> getAgentVoiceDevices(Long agentId) {
        if (agentId == null) {
            return List.of();
        }
        List<CsAgentVoiceDevice> list = csAgentVoiceDeviceMapper.selectListByAgentId(agentId);
        return list != null ? list : List.of();
    }
} 