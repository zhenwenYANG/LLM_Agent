package com.llm.nlp.mapper.integrity;

import com.llm.nlp.entity.integrity.AgentGroup;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import java.util.List;

@Mapper
public interface AgentGroupMapper {
    int deleteByAgentId(Long agentId);
    
    int deleteByGroupId(Long groupId);

    /**
     * 批量插入智能体和分组的关联关系
     * @param agentGroups 关联关系列表
     */
    void batchInsert(@Param("list") List<AgentGroup> agentGroups);

    /**
     * 查询智能体绑定的所有分组ID
     * @param agentId 智能体ID
     * @return 分组ID列表
     */
    List<Long> selectGroupIdsByAgentId(@Param("agentId") Long agentId);

    /**
     * 查询分组下所有智能体ID
     */
    List<Long> selectAgentIdsByGroupId(@Param("groupId") Long groupId);
} 