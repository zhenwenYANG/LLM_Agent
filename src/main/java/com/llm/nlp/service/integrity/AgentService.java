package com.llm.nlp.service.integrity;

import com.llm.nlp.dto.integrity.AgentDto;
import java.util.List;

public interface AgentService {
    String addAgent(AgentDto agentDto);
    
    String updateAgent(AgentDto agentDto);
    
    String deleteAgent(Long id);
    
    List<AgentDto> getAllAgents(String name);
} 