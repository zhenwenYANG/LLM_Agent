package com.llm.nlp.service.integrity.impl;

import com.llm.nlp.dto.integrity.AgentDto;
import com.llm.nlp.entity.integrity.CsAgent;
import com.llm.nlp.mapper.integrity.CsAgentMapper;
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
        if (id == null) {
            return "智能体ID不能为空";
        }
        
        // 检查是否存在
        CsAgent existingAgent = csAgentMapper.selectById(id);
        if (existingAgent == null) {
            return "智能体不存在";
        }
        
        return csAgentMapper.deleteById(id) > 0 ? null : "删除失败";
    }
    
    @Override
    public List<AgentDto> getAllAgents(String name) {
        return csAgentMapper.selectAll(name)
                .stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }
    
    private AgentDto convertToDto(CsAgent agent) {
        AgentDto dto = new AgentDto();
        BeanUtils.copyProperties(agent, dto);
        return dto;
    }
} 