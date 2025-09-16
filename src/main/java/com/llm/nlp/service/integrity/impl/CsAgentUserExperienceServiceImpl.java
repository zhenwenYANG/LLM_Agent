package com.llm.nlp.service.integrity.impl;

import com.llm.nlp.dto.integrity.AgentUserExperienceDto;
import com.llm.nlp.entity.integrity.CsAgentUserExperience;
import com.llm.nlp.mapper.integrity.CsAgentUserExperienceMapper;
import com.llm.nlp.mapper.integrity.CsAgentMapper;
import com.llm.nlp.service.integrity.CsAgentUserExperienceService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CsAgentUserExperienceServiceImpl implements CsAgentUserExperienceService {

    @Resource
    private CsAgentUserExperienceMapper userExperienceMapper;

    @Resource
    private CsAgentMapper csAgentMapper;

    @Override
    public AgentUserExperienceDto getByAgentId(Long agentId) {
        if (agentId == null) {
            return null;
        }
        return userExperienceMapper.selectDtoByAgentId(agentId);
    }

    @Override
    @Transactional
    public String saveOrUpdate(Long agentId, String quickCommands, Integer createdBy) {
        if (agentId == null) {
            return "智能体ID不能为空";
        }

        // 验证智能体是否存在
        if (csAgentMapper.selectById(agentId) == null) {
            return "智能体不存在";
        }

        try {
            // 检查是否已存在配置
            Integer count = userExperienceMapper.countByAgentId(agentId);
            
            if (count != null && count > 0) {
                // 更新现有配置
                int updated = userExperienceMapper.updateByAgentId(agentId, quickCommands, createdBy);
                return updated > 0 ? null : "更新失败";
            } else {
                // 创建新配置
                CsAgentUserExperience userExperience = new CsAgentUserExperience();
                userExperience.setAgentId(agentId);
                userExperience.setQuickCommands(quickCommands);
                userExperience.setCreatedBy(createdBy);
                
                int inserted = userExperienceMapper.insert(userExperience);
                return inserted > 0 ? null : "创建失败";
            }
        } catch (Exception e) {
            return "操作失败：" + e.getMessage();
        }
    }

    @Override
    @Transactional
    public String deleteByAgentId(Long agentId) {
        if (agentId == null) {
            return "智能体ID不能为空";
        }

        try {
            int deleted = userExperienceMapper.deleteByAgentId(agentId);
            return deleted > 0 ? null : "删除失败或配置不存在";
        } catch (Exception e) {
            return "删除失败：" + e.getMessage();
        }
    }
}
