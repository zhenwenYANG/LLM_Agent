package com.llm.nlp.mapper.integrity;

import com.llm.nlp.dto.integrity.KnowledgeBaseDto;
import com.llm.nlp.entity.integrity.CsKnowledgeBase;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface CsKnowledgeBaseMapper {

    /**
     * 查询所有知识库，可根据名称模糊搜索
     * @param name 名称关键字
     * @return 知识库列表
     */
    List<KnowledgeBaseDto> selectAll(@Param("name") String name, @Param("userId") Long userId);

    /**
     * 批量更新排序
     */
    int updateSortBatch(@Param("list") java.util.List<com.llm.nlp.dto.integrity.KnowledgeBaseDto> list);

    int insert(CsKnowledgeBase knowledgeBase);

    int update(CsKnowledgeBase knowledgeBase);

    int deleteById(Long id);

    /**
     * 根据ID列表查询知识库
     */
    List<KnowledgeBaseDto> selectByIds(@Param("ids") List<Long> ids);

    /**
     * 统计模型在知识库中的引用数量（作为嵌入模型或重排模型）
     */
    int countByModelId(@Param("modelId") Long modelId);
} 