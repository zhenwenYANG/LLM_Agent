package com.llm.nlp.mapper.integrity;

import com.llm.nlp.entity.integrity.AgentKnowledge;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface AgentKnowledgeMapper {

    /**
     * 根据智能体ID删除关联
     */
    int deleteByAgentId(Long agentId);

    /**
     * 批量插入关联关系
     */
    void batchInsert(@Param("list") List<AgentKnowledge> list);

    /**
     * 查询智能体已绑定的知识库ID列表
     */
    List<Long> selectKnowledgeIdsByAgentId(@Param("agentId") Long agentId);

    /**
     * 插入单条绑定关系
     */
    int insertOne(@Param("agentId") Long agentId, @Param("knowledgeId") Long knowledgeId);

    /**
     * 删除单条绑定关系
     */
    int deleteRelation(@Param("agentId") Long agentId, @Param("knowledgeId") Long knowledgeId);

    /**
     * 统计关系是否存在
     */
    Integer countRelation(@Param("agentId") Long agentId, @Param("knowledgeId") Long knowledgeId);
} 