package com.llm.nlp.mapper.integrity;

import com.llm.nlp.entity.integrity.CsKnowledgeGroup;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 分组与知识库关系 Mapper
 */
@Mapper
public interface CsKnowledgeGroupMapper {

    /**
     * 插入分组知识库关系
     */
    int insert(CsKnowledgeGroup knowledgeGroup);

    /**
     * 批量插入分组知识库关系
     */
    int batchInsert(@Param("list") List<CsKnowledgeGroup> list);

    /**
     * 根据分组ID删除关系
     */
    int deleteByGroupId(@Param("groupId") Long groupId);

    /**
     * 根据知识库ID删除关系
     */
    int deleteByKnowledgeId(@Param("knowledgeId") Long knowledgeId);

    /**
     * 根据分组ID和知识库ID删除关系
     */
    int deleteByGroupIdAndKnowledgeId(@Param("groupId") Long groupId, @Param("knowledgeId") Long knowledgeId);

    /**
     * 根据分组ID查询知识库ID列表
     */
    List<Long> selectKnowledgeIdsByGroupId(@Param("groupId") Long groupId);

    /**
     * 根据知识库ID查询分组ID列表
     */
    List<Long> selectGroupIdsByKnowledgeId(@Param("knowledgeId") Long knowledgeId);

    /**
     * 查询所有关系
     */
    List<CsKnowledgeGroup> selectAll();
}
