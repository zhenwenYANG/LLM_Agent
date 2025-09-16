package com.llm.nlp.mapper.integrity;

import com.llm.nlp.entity.integrity.AgentTemplate;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface AgentTemplateMapper {

    /**
     * 根据智能体ID删除关联
     */
    int deleteByAgentId(Long agentId);

    /**
     * 批量插入关联关系
     */
    void batchInsert(@Param("list") List<AgentTemplate> list);

    /**
     * 查询智能体已绑定的模板ID列表
     */
    List<Long> selectTemplateIdsByAgentId(@Param("agentId") Long agentId);

    /**
     * 插入单条绑定关系
     */
    int insertOne(@Param("agentId") Long agentId, @Param("templateId") Long templateId, @Param("createdBy") Integer createdBy);

    /**
     * 删除单条绑定关系
     */
    int deleteRelation(@Param("agentId") Long agentId, @Param("templateId") Long templateId);

    /**
     * 统计关系是否存在
     */
    Integer countRelation(@Param("agentId") Long agentId, @Param("templateId") Long templateId);
}
